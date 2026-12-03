package act14_optimizacion_codigo;

import java.util.ArrayList;
import java.util.List;

/**
 * Cervantes Mora Juan Pablo
 * Muñoz Madriz Nadya Janneth
 * Ramirez Torres Jesus Adrian
 */
final class Ast {
    enum Tipo {
        INT, BOOLEAN, STRING, VOID, STRING_ARRAY, CLASS, ERROR
    }

    static final class Programa {
        final Clase clase;

        Programa(Clase clase) {
            this.clase = clase;
        }
    }

    static final class Clase {
        final String nombre;
        final List<Metodo> metodos;

        Clase(String nombre, List<Metodo> metodos) {
            this.nombre = nombre;
            this.metodos = metodos;
        }
    }

    static final class Parametro {
        final Tipo tipo;
        final String nombre;
        final int linea;

        Parametro(Tipo tipo, String nombre, int linea) {
            this.tipo = tipo;
            this.nombre = nombre;
            this.linea = linea;
        }
    }

    static final class Metodo {
        final Tipo tipoRetorno;
        final String nombre;
        final List<Parametro> parametros;
        final Bloque cuerpo;
        final boolean esStatic;
        final int linea;

        Metodo(Tipo tipoRetorno, String nombre, List<Parametro> parametros,
                Bloque cuerpo, boolean esStatic, int linea) {
            this.tipoRetorno = tipoRetorno;
            this.nombre = nombre;
            this.parametros = parametros;
            this.cuerpo = cuerpo;
            this.esStatic = esStatic;
            this.linea = linea;
        }
    }

    abstract static class Sentencia {
        final int linea;

        Sentencia(int linea) {
            this.linea = linea;
        }
    }

    static final class Bloque extends Sentencia {
        final List<Sentencia> sentencias;

        Bloque(int linea, List<Sentencia> sentencias) {
            super(linea);
            this.sentencias = sentencias;
        }
    }

    static final class Declaracion extends Sentencia {
        final Tipo tipo;
        final String nombre;
        final boolean esConstante;
        final Expresion inicializador;

        Declaracion(int linea, Tipo tipo, String nombre, boolean esConstante,
                Expresion inicializador) {
            super(linea);
            this.tipo = tipo;
            this.nombre = nombre;
            this.esConstante = esConstante;
            this.inicializador = inicializador;
        }
    }

    static final class Asignacion extends Sentencia {
        final String nombre;
        final Expresion valor;

        Asignacion(int linea, String nombre, Expresion valor) {
            super(linea);
            this.nombre = nombre;
            this.valor = valor;
        }
    }

    static final class Condicional extends Sentencia {
        final Expresion condicion;
        final Sentencia entonces;
        final Sentencia sino;

        Condicional(int linea, Expresion condicion, Sentencia entonces, Sentencia sino) {
            super(linea);
            this.condicion = condicion;
            this.entonces = entonces;
            this.sino = sino;
        }
    }

    static final class Mientras extends Sentencia {
        final Expresion condicion;
        final Sentencia cuerpo;

        Mientras(int linea, Expresion condicion, Sentencia cuerpo) {
            super(linea);
            this.condicion = condicion;
            this.cuerpo = cuerpo;
        }
    }

    static final class Imprimir extends Sentencia {
        final Expresion expresion;

        Imprimir(int linea, Expresion expresion) {
            super(linea);
            this.expresion = expresion;
        }
    }

    static final class Retornar extends Sentencia {
        final Expresion expresion;

        Retornar(int linea, Expresion expresion) {
            super(linea);
            this.expresion = expresion;
        }
    }

    static final class ExpresionSentencia extends Sentencia {
        final Expresion expresion;

        ExpresionSentencia(int linea, Expresion expresion) {
            super(linea);
            this.expresion = expresion;
        }
    }

    abstract static class Expresion {
        final int linea;

        Expresion(int linea) {
            this.linea = linea;
        }
    }

    static final class Literal extends Expresion {
        final Object valor;
        final Tipo tipo;

        Literal(int linea, Object valor, Tipo tipo) {
            super(linea);
            this.valor = valor;
            this.tipo = tipo;
        }
    }

    static final class Variable extends Expresion {
        final String nombre;

        Variable(int linea, String nombre) {
            super(linea);
            this.nombre = nombre;
        }
    }

    static final class Binaria extends Expresion {
        final Expresion izquierda;
        final String operador;
        final Expresion derecha;

        Binaria(int linea, Expresion izquierda, String operador, Expresion derecha) {
            super(linea);
            this.izquierda = izquierda;
            this.operador = operador;
            this.derecha = derecha;
        }
    }

    static final class Unaria extends Expresion {
        final String operador;
        final Expresion expresion;

        Unaria(int linea, String operador, Expresion expresion) {
            super(linea);
            this.operador = operador;
            this.expresion = expresion;
        }
    }

    static final class Llamada extends Expresion {
        final String nombre;
        final List<Expresion> argumentos;

        Llamada(int linea, String nombre, List<Expresion> argumentos) {
            super(linea);
            this.nombre = nombre;
            this.argumentos = argumentos;
        }
    }

    static List<Expresion> copiaExpresiones(List<Expresion> expresiones) {
        return new ArrayList<>(expresiones);
    }
}
