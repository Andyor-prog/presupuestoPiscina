package act14_optimizacion_codigo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Cervantes Mora Juan Pablo
 * Muñoz Madriz Nadya Janneth
 * Ramirez Torres Jesus Adrian
 */
public final class AnalizadorSemantico {
    static final class Resultado {
        final TablaSimbolos tabla;
        final List<Diagnostico> diagnosticos;
        final Map<String, Ast.Metodo> metodos;

        Resultado(TablaSimbolos tabla, List<Diagnostico> diagnosticos,
                Map<String, Ast.Metodo> metodos) {
            this.tabla = tabla;
            this.diagnosticos = diagnosticos;
            this.metodos = metodos;
        }
    }

    private final List<Diagnostico> diagnosticos = new ArrayList<>();
    private final TablaSimbolos tabla = new TablaSimbolos();
    private final Map<String, Ast.Metodo> metodos = new LinkedHashMap<>();
    private final Deque<Ambito> ambitos = new ArrayDeque<>();
    private Set<String> nombresDeclarados;
    private Ast.Metodo metodoActual;
    private String claseActual;

    public Resultado analizar(Ast.Programa programa) {
        if (programa == null) {
            throw new IllegalArgumentException("El programa sintáctico no puede ser null.");
        }
        diagnosticos.clear();
        metodos.clear();
        claseActual = programa.clase.nombre;
        tabla.agregar("global", claseActual, "clase", Ast.Tipo.CLASS, "unidad de compilación");

        for (Ast.Metodo metodo : programa.clase.metodos) {
            if (metodos.putIfAbsent(metodo.nombre, metodo) != null) {
                error(metodo.linea, "Método duplicado: '" + metodo.nombre + "'.");
            } else {
                tabla.agregar(claseActual, metodo.nombre, "método", metodo.tipoRetorno,
                        firma(metodo));
            }
        }

        Ast.Metodo principal = metodos.get("main");
        if (principal == null) {
            error(1, "La clase debe declarar un método main.");
        } else if (principal.tipoRetorno != Ast.Tipo.VOID
                || !principal.esStatic
                || !(principal.parametros.isEmpty()
                    || (principal.parametros.size() == 1
                        && principal.parametros.get(0).tipo == Ast.Tipo.STRING_ARRAY))) {
            error(principal.linea, "main debe ser static void main() o static void main(String[] args).");
        }

        for (Ast.Metodo metodo : programa.clase.metodos) {
            analizarMetodo(metodo);
        }
        return new Resultado(tabla, new ArrayList<>(diagnosticos),
                new LinkedHashMap<>(metodos));
    }

    private void analizarMetodo(Ast.Metodo metodo) {
        metodoActual = metodo;
        nombresDeclarados = new HashSet<>();
        ambitos.clear();
        abrirAmbito(claseActual + "." + metodo.nombre);
        if (!metodo.esStatic) {
            error(metodo.linea, "Los métodos del subconjunto deben declararse static.");
        }

        for (Ast.Parametro parametro : metodo.parametros) {
            if (parametro.tipo == Ast.Tipo.VOID || parametro.tipo == Ast.Tipo.ERROR) {
                error(parametro.linea, "Tipo no válido para el parámetro '" + parametro.nombre + "'.");
                continue;
            }
            declarar(parametro.nombre, parametro.tipo, false, parametro.linea, true, "parámetro");
        }

        for (Ast.Sentencia sentencia : metodo.cuerpo.sentencias) {
            analizarSentencia(sentencia);
        }

        if (metodo.tipoRetorno != Ast.Tipo.VOID && !siempreRetorna(metodo.cuerpo)) {
            error(metodo.linea, "El método '" + metodo.nombre + "' puede terminar sin devolver un valor.");
        }
        if (!"main".equals(metodo.nombre)) {
            boolean retornoExpresionPuro = metodo.cuerpo.sentencias.size() == 1
                    && metodo.cuerpo.sentencias.get(0) instanceof Ast.Retornar
                    && ((Ast.Retornar) metodo.cuerpo.sentencias.get(0)).expresion != null;
            if (!retornoExpresionPuro) {
                error(metodo.linea,
                        "Los métodos auxiliares deben tener una sola sentencia 'return expresión;' para su expansión en 3AC.");
            }
        }
        ambitos.clear();
    }

    private void analizarSentencia(Ast.Sentencia sentencia) {
        if (sentencia == null) return;
        if (sentencia instanceof Ast.Bloque) {
            Ast.Bloque bloque = (Ast.Bloque) sentencia;
            abrirAmbito("bloque@" + bloque.linea);
            for (Ast.Sentencia interior : bloque.sentencias) {
                analizarSentencia(interior);
            }
            cerrarAmbito();
        } else if (sentencia instanceof Ast.Declaracion) {
            Ast.Declaracion declaracion = (Ast.Declaracion) sentencia;
            if (declaracion.inicializador != null) {
                Ast.Tipo inicializador = tipoDe(declaracion.inicializador);
                exigirTipo(declaracion.tipo, inicializador, declaracion.linea,
                        "El inicializador de '" + declaracion.nombre + "'");
            } else if (declaracion.esConstante) {
                error(declaracion.linea, "La constante '" + declaracion.nombre + "' requiere un valor inicial.");
            }
            declarar(declaracion.nombre, declaracion.tipo, declaracion.esConstante,
                    declaracion.linea, declaracion.inicializador != null,
                    declaracion.esConstante ? "constante" : "variable");
        } else if (sentencia instanceof Ast.Asignacion) {
            Ast.Asignacion asignacion = (Ast.Asignacion) sentencia;
            VariableSimbolo variable = buscar(asignacion.nombre);
            Ast.Tipo valor = tipoDe(asignacion.valor);
            if (variable == null) {
                error(asignacion.linea, "Variable no declarada: '" + asignacion.nombre + "'.");
            } else {
                if (variable.esConstante) {
                    error(asignacion.linea, "No se puede modificar la constante '" + asignacion.nombre + "'.");
                }
                exigirTipo(variable.tipo, valor, asignacion.linea,
                        "La asignación a '" + asignacion.nombre + "'");
                variable.inicializada = true;
            }
        } else if (sentencia instanceof Ast.Condicional) {
            Ast.Condicional condicional = (Ast.Condicional) sentencia;
            exigirTipo(Ast.Tipo.BOOLEAN, tipoDe(condicional.condicion),
                    condicional.linea, "La condición de if");
            Map<VariableSimbolo, Boolean> antes = estadoInicializacion();
            analizarSentencia(condicional.entonces);
            Map<VariableSimbolo, Boolean> estadoEntonces = estadoInicializacion();
            restaurarInicializacion(antes);
            analizarSentencia(condicional.sino);
            Map<VariableSimbolo, Boolean> estadoSino = condicional.sino == null
                    ? antes : estadoInicializacion();
            restaurarInicializacion(antes);
            for (VariableSimbolo variable : antes.keySet()) {
                variable.inicializada = Boolean.TRUE.equals(estadoEntonces.get(variable))
                        && Boolean.TRUE.equals(estadoSino.get(variable));
            }
        } else if (sentencia instanceof Ast.Mientras) {
            Ast.Mientras mientras = (Ast.Mientras) sentencia;
            exigirTipo(Ast.Tipo.BOOLEAN, tipoDe(mientras.condicion),
                    mientras.linea, "La condición de while");
            Map<VariableSimbolo, Boolean> antes = estadoInicializacion();
            analizarSentencia(mientras.cuerpo);
            restaurarInicializacion(antes);
        } else if (sentencia instanceof Ast.Imprimir) {
            Ast.Tipo tipo = tipoDe(((Ast.Imprimir) sentencia).expresion);
            if (tipo != Ast.Tipo.INT && tipo != Ast.Tipo.BOOLEAN
                    && tipo != Ast.Tipo.STRING && tipo != Ast.Tipo.ERROR) {
                error(sentencia.linea, "println solo admite valores int, boolean o String.");
            }
        } else if (sentencia instanceof Ast.Retornar) {
            Ast.Retornar retorno = (Ast.Retornar) sentencia;
            if (metodoActual.tipoRetorno == Ast.Tipo.VOID) {
                if (retorno.expresion != null) {
                    error(retorno.linea, "Un método void no puede devolver un valor.");
                    tipoDe(retorno.expresion);
                }
            } else if (retorno.expresion == null) {
                error(retorno.linea, "El método debe devolver un valor de tipo "
                        + metodoActual.tipoRetorno.name().toLowerCase() + ".");
            } else {
                exigirTipo(metodoActual.tipoRetorno, tipoDe(retorno.expresion),
                        retorno.linea, "El valor de retorno");
            }
        } else if (sentencia instanceof Ast.ExpresionSentencia) {
            Ast.Expresion expresion = ((Ast.ExpresionSentencia) sentencia).expresion;
            if (expresion instanceof Ast.Llamada) {
                tipoDe(expresion);
            }
        }
    }

    private Ast.Tipo tipoDe(Ast.Expresion expresion) {
        if (expresion instanceof Ast.Literal) {
            return ((Ast.Literal) expresion).tipo;
        }
        if (expresion instanceof Ast.Variable) {
            Ast.Variable referencia = (Ast.Variable) expresion;
            VariableSimbolo variable = buscar(referencia.nombre);
            if (variable == null) {
                error(referencia.linea, "Variable no declarada: '" + referencia.nombre + "'.");
                return Ast.Tipo.ERROR;
            }
            if (!variable.inicializada) {
                error(referencia.linea, "La variable '" + referencia.nombre
                        + "' se usa antes de recibir un valor.");
            }
            return variable.tipo;
        }
        if (expresion instanceof Ast.Unaria) {
            Ast.Unaria unaria = (Ast.Unaria) expresion;
            Ast.Tipo operando = tipoDe(unaria.expresion);
            Ast.Tipo esperado = "!".equals(unaria.operador) ? Ast.Tipo.BOOLEAN : Ast.Tipo.INT;
            exigirTipo(esperado, operando, unaria.linea,
                    "El operador unario '" + unaria.operador + "'");
            return operando == Ast.Tipo.ERROR ? Ast.Tipo.ERROR : esperado;
        }
        if (expresion instanceof Ast.Binaria) {
            Ast.Binaria binaria = (Ast.Binaria) expresion;
            Ast.Tipo izquierda = tipoDe(binaria.izquierda);
            Ast.Tipo derecha = tipoDe(binaria.derecha);
            switch (binaria.operador) {
                case "+": case "-": case "*": case "/": case "%":
                    exigirTipo(Ast.Tipo.INT, izquierda, binaria.linea,
                            "El operando izquierdo de '" + binaria.operador + "'");
                    exigirTipo(Ast.Tipo.INT, derecha, binaria.linea,
                            "El operando derecho de '" + binaria.operador + "'");
                    return izquierda == Ast.Tipo.ERROR || derecha == Ast.Tipo.ERROR
                            ? Ast.Tipo.ERROR : Ast.Tipo.INT;
                case "<": case "<=": case ">": case ">=":
                    exigirTipo(Ast.Tipo.INT, izquierda, binaria.linea, "El operando relacional izquierdo");
                    exigirTipo(Ast.Tipo.INT, derecha, binaria.linea, "El operando relacional derecho");
                    return izquierda == Ast.Tipo.ERROR || derecha == Ast.Tipo.ERROR
                            ? Ast.Tipo.ERROR : Ast.Tipo.BOOLEAN;
                case "==": case "!=":
                    if (izquierda != Ast.Tipo.ERROR && derecha != Ast.Tipo.ERROR
                            && izquierda != derecha) {
                        error(binaria.linea, "Los operandos de '" + binaria.operador
                                + "' deben tener el mismo tipo.");
                    }
                    return izquierda == Ast.Tipo.ERROR || derecha == Ast.Tipo.ERROR
                            ? Ast.Tipo.ERROR : Ast.Tipo.BOOLEAN;
                case "&&": case "||":
                    exigirTipo(Ast.Tipo.BOOLEAN, izquierda, binaria.linea,
                            "El operando lógico izquierdo de '" + binaria.operador + "'");
                    exigirTipo(Ast.Tipo.BOOLEAN, derecha, binaria.linea,
                            "El operando lógico derecho de '" + binaria.operador + "'");
                    return izquierda == Ast.Tipo.ERROR || derecha == Ast.Tipo.ERROR
                            ? Ast.Tipo.ERROR : Ast.Tipo.BOOLEAN;
                default:
                    error(binaria.linea, "Operador no soportado: '" + binaria.operador + "'.");
                    return Ast.Tipo.ERROR;
            }
        }
        if (expresion instanceof Ast.Llamada) {
            Ast.Llamada llamada = (Ast.Llamada) expresion;
            Ast.Metodo metodo = metodos.get(llamada.nombre);
            List<Ast.Tipo> tiposArgumentos = new ArrayList<>();
            for (Ast.Expresion argumento : llamada.argumentos) {
                tiposArgumentos.add(tipoDe(argumento));
            }
            if (metodo == null) {
                error(llamada.linea, "Método no declarado: '" + llamada.nombre + "'.");
                return Ast.Tipo.ERROR;
            }
            if (metodo.parametros.size() != llamada.argumentos.size()) {
                error(llamada.linea, "El método '" + llamada.nombre + "' espera "
                        + metodo.parametros.size() + " argumento(s), pero recibió "
                        + llamada.argumentos.size() + ".");
            }
            int cantidad = Math.min(metodo.parametros.size(), tiposArgumentos.size());
            for (int i = 0; i < cantidad; i++) {
                exigirTipo(metodo.parametros.get(i).tipo, tiposArgumentos.get(i),
                        llamada.linea, "El argumento " + (i + 1) + " de '" + llamada.nombre + "'");
            }
            if (metodo.tipoRetorno == Ast.Tipo.VOID) {
                error(llamada.linea, "El método void '" + llamada.nombre
                        + "' no puede usarse como expresión.");
                return Ast.Tipo.ERROR;
            }
            return metodo.tipoRetorno;
        }
        return Ast.Tipo.ERROR;
    }

    private void declarar(String nombre, Ast.Tipo tipo, boolean constante, int linea,
            boolean inicializada, String categoria) {
        if (!nombresDeclarados.add(nombre)) {
            error(linea, "Identificador duplicado en el método '" + nombre + "'.");
            return;
        }
        Ambito ambito = ambitos.peek();
        VariableSimbolo simbolo = new VariableSimbolo(tipo, constante);
        simbolo.inicializada = inicializada;
        ambito.variables.put(nombre, simbolo);
        tabla.agregar(ambito.nombre, nombre, categoria, tipo,
                constante ? "solo lectura" : "mutable");
    }

    private VariableSimbolo buscar(String nombre) {
        for (Ambito ambito : ambitos) {
            VariableSimbolo simbolo = ambito.variables.get(nombre);
            if (simbolo != null) return simbolo;
        }
        return null;
    }

    private void abrirAmbito(String nombre) {
        ambitos.push(new Ambito(nombre));
    }

    private void cerrarAmbito() {
        ambitos.pop();
    }

    private Map<VariableSimbolo, Boolean> estadoInicializacion() {
        Map<VariableSimbolo, Boolean> estado = new IdentityHashMap<>();
        for (Ambito ambito : ambitos) {
            for (VariableSimbolo variable : ambito.variables.values()) {
                estado.put(variable, variable.inicializada);
            }
        }
        return estado;
    }

    private void restaurarInicializacion(Map<VariableSimbolo, Boolean> estado) {
        for (Map.Entry<VariableSimbolo, Boolean> entrada : estado.entrySet()) {
            entrada.getKey().inicializada = entrada.getValue();
        }
    }

    private void exigirTipo(Ast.Tipo esperado, Ast.Tipo obtenido, int linea, String contexto) {
        if (obtenido != Ast.Tipo.ERROR && esperado != obtenido) {
            error(linea, contexto + " requiere " + esperado.name().toLowerCase()
                    + ", pero se obtuvo " + obtenido.name().toLowerCase() + ".");
        }
    }

    private boolean siempreRetorna(Ast.Sentencia sentencia) {
        if (sentencia instanceof Ast.Retornar) return true;
        if (sentencia instanceof Ast.Bloque) {
            for (Ast.Sentencia interior : ((Ast.Bloque) sentencia).sentencias) {
                if (siempreRetorna(interior)) return true;
            }
        }
        if (sentencia instanceof Ast.Condicional) {
            Ast.Condicional condicional = (Ast.Condicional) sentencia;
            return condicional.sino != null && siempreRetorna(condicional.entonces)
                    && siempreRetorna(condicional.sino);
        }
        return false;
    }

    private String firma(Ast.Metodo metodo) {
        StringBuilder firma = new StringBuilder("(");
        for (int i = 0; i < metodo.parametros.size(); i++) {
            if (i > 0) firma.append(", ");
            firma.append(metodo.parametros.get(i).tipo.name().toLowerCase());
        }
        return firma.append(") -> ").append(metodo.tipoRetorno.name().toLowerCase()).toString();
    }

    private void error(int linea, String mensaje) {
        diagnosticos.add(new Diagnostico("SEMÁNTICO", linea, 0, mensaje));
    }

    private static final class Ambito {
        private final String nombre;
        private final Map<String, VariableSimbolo> variables = new HashMap<>();

        private Ambito(String nombre) {
            this.nombre = nombre;
        }
    }

    private static final class VariableSimbolo {
        private final Ast.Tipo tipo;
        private final boolean esConstante;
        private boolean inicializada;

        private VariableSimbolo(Ast.Tipo tipo, boolean esConstante) {
            this.tipo = tipo;
            this.esConstante = esConstante;
        }
    }
}
