package act14_optimizacion_codigo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cervantes Mora Juan Pablo
 * Muñoz Madriz Nadya Janneth
 * Ramirez Torres Jesus Adrian
 */
public final class GeneradorCodigoIntermedio {
    private final List<Instruccion3AC> codigo = new ArrayList<>();
    private final Set<String> metodosEnExpansion = new HashSet<>();
    private int temporal;
    private int etiqueta;
    private Map<String, Ast.Metodo> metodos;

    public List<Instruccion3AC> generar(Ast.Programa programa,
            AnalizadorSemantico.Resultado semantica) {
        if (programa == null || semantica == null) {
            throw new IllegalArgumentException("Se requiere AST y análisis semántico.");
        }
        if (!semantica.diagnosticos.isEmpty()) {
            throw new IllegalArgumentException("No se genera 3AC si existen errores semánticos.");
        }
        codigo.clear();
        metodosEnExpansion.clear();
        temporal = 0;
        etiqueta = 0;
        metodos = semantica.metodos;
        Ast.Metodo principal = metodos.get("main");
        if (principal == null) {
            throw new IllegalArgumentException("No existe el método main.");
        }
        for (Ast.Sentencia sentencia : principal.cuerpo.sentencias) {
            emitirSentencia(sentencia);
        }
        return new ArrayList<>(codigo);
    }

    private void emitirSentencia(Ast.Sentencia sentencia) {
        if (sentencia == null) return;
        if (sentencia instanceof Ast.Bloque) {
            for (Ast.Sentencia interior : ((Ast.Bloque) sentencia).sentencias) {
                emitirSentencia(interior);
            }
        } else if (sentencia instanceof Ast.Declaracion) {
            Ast.Declaracion declaracion = (Ast.Declaracion) sentencia;
            String valor = declaracion.inicializador == null
                    ? (declaracion.tipo == Ast.Tipo.BOOLEAN ? "0" : "0")
                    : emitirExpresion(declaracion.inicializador, new HashMap<>());
            asignar(declaracion.nombre, valor);
        } else if (sentencia instanceof Ast.Asignacion) {
            Ast.Asignacion asignacion = (Ast.Asignacion) sentencia;
            asignar(asignacion.nombre,
                    emitirExpresion(asignacion.valor, new HashMap<>()));
        } else if (sentencia instanceof Ast.Imprimir) {
            Ast.Expresion expresion = ((Ast.Imprimir) sentencia).expresion;
            if (expresion instanceof Ast.Literal
                    && ((Ast.Literal) expresion).tipo == Ast.Tipo.STRING) {
                String texto = String.valueOf(((Ast.Literal) expresion).valor);
                codigo.add(new Instruccion3AC("println \"" + texto + "\"",
                        "IMPRIMIR_TEXTO", null, texto, null, null));
            } else {
                String valor = emitirExpresion(expresion, new HashMap<>());
                codigo.add(new Instruccion3AC("println " + valor,
                        "IMPRIMIR", null, valor, null, null));
            }
        } else if (sentencia instanceof Ast.Condicional) {
            emitirCondicional((Ast.Condicional) sentencia);
        } else if (sentencia instanceof Ast.Mientras) {
            emitirMientras((Ast.Mientras) sentencia);
        } else if (sentencia instanceof Ast.ExpresionSentencia) {
            emitirExpresion(((Ast.ExpresionSentencia) sentencia).expresion, new HashMap<>());
        }
    }

    private void emitirCondicional(Ast.Condicional condicional) {
        String entonces = nuevaEtiqueta();
        String fin = nuevaEtiqueta();
        String sino = condicional.sino == null ? fin : nuevaEtiqueta();
        emitirCondicion(condicional.condicion, entonces, sino, new HashMap<>());
        agregarEtiqueta(entonces);
        emitirSentencia(condicional.entonces);
        if (condicional.sino != null) {
            agregarGoto(fin);
            agregarEtiqueta(sino);
            emitirSentencia(condicional.sino);
        }
        agregarEtiqueta(fin);
    }

    private void emitirMientras(Ast.Mientras mientras) {
        String condicion = nuevaEtiqueta();
        String cuerpo = nuevaEtiqueta();
        String fin = nuevaEtiqueta();
        agregarEtiqueta(condicion);
        emitirCondicion(mientras.condicion, cuerpo, fin, new HashMap<>());
        agregarEtiqueta(cuerpo);
        emitirSentencia(mientras.cuerpo);
        agregarGoto(condicion);
        agregarEtiqueta(fin);
    }

    private String emitirExpresion(Ast.Expresion expresion, Map<String, String> sustituciones) {
        if (expresion instanceof Ast.Literal) {
            Ast.Literal literal = (Ast.Literal) expresion;
            if (literal.valor instanceof Boolean) {
                return Boolean.TRUE.equals(literal.valor) ? "1" : "0";
            }
            return String.valueOf(literal.valor);
        }
        if (expresion instanceof Ast.Variable) {
            String nombre = ((Ast.Variable) expresion).nombre;
            return sustituciones.containsKey(nombre) ? sustituciones.get(nombre) : nombre;
        }
        if (expresion instanceof Ast.Unaria) {
            Ast.Unaria unaria = (Ast.Unaria) expresion;
            if ("!".equals(unaria.operador)) {
                return materializarBooleano(expresion, sustituciones);
            }
            String operando = emitirExpresion(unaria.expresion, sustituciones);
            String resultado = nuevoTemporal();
            codigo.add(new Instruccion3AC(resultado + " = 0 - " + operando,
                    "OPERACION", resultado, "0", "-", operando));
            return resultado;
        }
        if (expresion instanceof Ast.Binaria) {
            Ast.Binaria binaria = (Ast.Binaria) expresion;
            if (!esAritmetico(binaria.operador)) {
                return materializarBooleano(expresion, sustituciones);
            }
            String izquierda = emitirExpresion(binaria.izquierda, sustituciones);
            String derecha = emitirExpresion(binaria.derecha, sustituciones);
            String resultado = nuevoTemporal();
            codigo.add(new Instruccion3AC(resultado + " = " + izquierda + " "
                    + binaria.operador + " " + derecha,
                    "OPERACION", resultado, izquierda, binaria.operador, derecha));
            return resultado;
        }
        if (expresion instanceof Ast.Llamada) {
            return expandirLlamada((Ast.Llamada) expresion, sustituciones);
        }
        throw new IllegalArgumentException("Expresión no soportada por el generador 3AC.");
    }

    private String expandirLlamada(Ast.Llamada llamada, Map<String, String> sustituciones) {
        Ast.Metodo metodo = metodos.get(llamada.nombre);
        if (metodo == null || metodo.cuerpo.sentencias.size() != 1
                || !(metodo.cuerpo.sentencias.get(0) instanceof Ast.Retornar)) {
            throw new IllegalArgumentException(
                    "El método '" + llamada.nombre + "' no es expandible a 3AC.");
        }
        if (!metodosEnExpansion.add(metodo.nombre)) {
            throw new IllegalArgumentException("No se permiten llamadas recursivas en el subconjunto 3AC.");
        }
        Map<String, String> parametros = new HashMap<>();
        for (int i = 0; i < metodo.parametros.size(); i++) {
            String valor = emitirExpresion(llamada.argumentos.get(i), sustituciones);
            parametros.put(metodo.parametros.get(i).nombre, valor);
        }
        Ast.Expresion retorno = ((Ast.Retornar) metodo.cuerpo.sentencias.get(0)).expresion;
        String resultado = emitirExpresion(retorno, parametros);
        metodosEnExpansion.remove(metodo.nombre);
        return resultado;
    }

    private String materializarBooleano(Ast.Expresion expresion,
            Map<String, String> sustituciones) {
        String resultado = nuevoTemporal();
        String verdadero = nuevaEtiqueta();
        String falso = nuevaEtiqueta();
        String fin = nuevaEtiqueta();
        emitirCondicion(expresion, verdadero, falso, sustituciones);
        agregarEtiqueta(verdadero);
        asignar(resultado, "1");
        agregarGoto(fin);
        agregarEtiqueta(falso);
        asignar(resultado, "0");
        agregarEtiqueta(fin);
        return resultado;
    }

    private void emitirCondicion(Ast.Expresion expresion, String verdadero,
            String falso, Map<String, String> sustituciones) {
        if (expresion instanceof Ast.Unaria
                && "!".equals(((Ast.Unaria) expresion).operador)) {
            emitirCondicion(((Ast.Unaria) expresion).expresion, falso, verdadero, sustituciones);
            return;
        }
        if (expresion instanceof Ast.Binaria) {
            Ast.Binaria binaria = (Ast.Binaria) expresion;
            if ("&&".equals(binaria.operador)) {
                String siguiente = nuevaEtiqueta();
                emitirCondicion(binaria.izquierda, siguiente, falso, sustituciones);
                agregarEtiqueta(siguiente);
                emitirCondicion(binaria.derecha, verdadero, falso, sustituciones);
                return;
            }
            if ("||".equals(binaria.operador)) {
                String siguiente = nuevaEtiqueta();
                emitirCondicion(binaria.izquierda, verdadero, siguiente, sustituciones);
                agregarEtiqueta(siguiente);
                emitirCondicion(binaria.derecha, verdadero, falso, sustituciones);
                return;
            }
            if (esRelacional(binaria.operador)) {
                String izquierda = emitirExpresion(binaria.izquierda, sustituciones);
                String derecha = emitirExpresion(binaria.derecha, sustituciones);
                codigo.add(new Instruccion3AC("if " + izquierda + " " + binaria.operador
                        + " " + derecha + " goto " + verdadero,
                        "CONDICIONAL", null, izquierda, binaria.operador, derecha));
                agregarGoto(falso);
                return;
            }
        }
        String valor = emitirExpresion(expresion, sustituciones);
        codigo.add(new Instruccion3AC("if " + valor + " != 0 goto " + verdadero,
                "CONDICIONAL", null, valor, "!=", "0"));
        agregarGoto(falso);
    }

    private void asignar(String destino, String valor) {
        codigo.add(new Instruccion3AC(destino + " = " + valor,
                "ASIGNACION", destino, valor, null, null));
    }

    private void agregarEtiqueta(String nombre) {
        codigo.add(new Instruccion3AC(nombre + ":", "ETIQUETA", nombre, null, null, null));
    }

    private void agregarGoto(String nombre) {
        codigo.add(new Instruccion3AC("goto " + nombre, "GOTO", nombre, null, null, null));
    }

    private String nuevoTemporal() {
        return "__t" + (++temporal);
    }

    private String nuevaEtiqueta() {
        return "L" + (++etiqueta);
    }

    private boolean esAritmetico(String operador) {
        return "+".equals(operador) || "-".equals(operador) || "*".equals(operador)
                || "/".equals(operador) || "%".equals(operador);
    }

    private boolean esRelacional(String operador) {
        return "==".equals(operador) || "!=".equals(operador) || "<".equals(operador)
                || "<=".equals(operador) || ">".equals(operador) || ">=".equals(operador);
    }
}
