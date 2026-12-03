package act14_optimizacion_codigo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cervantes Mora Juan Pablo
 * Muñoz Madriz Nadya Janneth
 * Ramirez Torres Jesus Adrian
 */
public final class AnalizadorLexico {
    enum TipoToken {
        CLASS, PUBLIC, STATIC, INT, BOOLEAN, VOID, STRING, FINAL,
        IF, ELSE, WHILE, RETURN, TRUE, FALSE, SYSTEM, OUT, PRINTLN,
        IDENTIFICADOR, NUMERO, CADENA,
        MAS, MENOS, POR, DIVIDIR, MODULO,
        ASIGNAR, IGUAL, DIFERENTE, MENOR, MENOR_IGUAL, MAYOR, MAYOR_IGUAL,
        Y, O, NO,
        PARENTESIS_IZQ, PARENTESIS_DER, LLAVE_IZQ, LLAVE_DER,
        CORCHETE_IZQ, CORCHETE_DER, PUNTO, COMA, PUNTO_COMA,
        FIN
    }

    static final class Token {
        final TipoToken tipo;
        final String lexema;
        final int linea;
        final int columna;

        Token(TipoToken tipo, String lexema, int linea, int columna) {
            this.tipo = tipo;
            this.lexema = lexema;
            this.linea = linea;
            this.columna = columna;
        }

        @Override
        public String toString() {
            return tipo + "('" + lexema + "')@" + linea + ":" + columna;
        }
    }

    static final class Resultado {
        final List<Token> tokens;
        final List<Diagnostico> diagnosticos;

        Resultado(List<Token> tokens, List<Diagnostico> diagnosticos) {
            this.tokens = tokens;
            this.diagnosticos = diagnosticos;
        }
    }

    private static final Map<String, TipoToken> PALABRAS = new HashMap<>();

    static {
        PALABRAS.put("class", TipoToken.CLASS);
        PALABRAS.put("public", TipoToken.PUBLIC);
        PALABRAS.put("static", TipoToken.STATIC);
        PALABRAS.put("int", TipoToken.INT);
        PALABRAS.put("boolean", TipoToken.BOOLEAN);
        PALABRAS.put("void", TipoToken.VOID);
        PALABRAS.put("String", TipoToken.STRING);
        PALABRAS.put("final", TipoToken.FINAL);
        PALABRAS.put("if", TipoToken.IF);
        PALABRAS.put("else", TipoToken.ELSE);
        PALABRAS.put("while", TipoToken.WHILE);
        PALABRAS.put("return", TipoToken.RETURN);
        PALABRAS.put("true", TipoToken.TRUE);
        PALABRAS.put("false", TipoToken.FALSE);
        PALABRAS.put("System", TipoToken.SYSTEM);
        PALABRAS.put("out", TipoToken.OUT);
        PALABRAS.put("println", TipoToken.PRINTLN);
    }

    public Resultado analizar(String fuente) {
        if (fuente == null) {
            throw new IllegalArgumentException("El código fuente no puede ser null.");
        }
        Scanner scanner = new Scanner(fuente);
        return scanner.analizar();
    }

    private static final class Scanner {
        private final String fuente;
        private final List<Token> tokens = new ArrayList<>();
        private final List<Diagnostico> diagnosticos = new ArrayList<>();
        private int indice;
        private int linea = 1;
        private int columna = 1;

        private Scanner(String fuente) {
            this.fuente = fuente;
        }

        private Resultado analizar() {
            while (!terminado()) {
                char actual = mirar();
                if (Character.isWhitespace(actual)) {
                    avanzar();
                } else if (actual == '/' && mirarSiguiente() == '/') {
                    comentarioLinea();
                } else if (actual == '/' && mirarSiguiente() == '*') {
                    comentarioBloque();
                } else if (Character.isLetter(actual) || actual == '_') {
                    identificador();
                } else if (Character.isDigit(actual)) {
                    numero();
                } else {
                    simbolo();
                }
            }
            tokens.add(new Token(TipoToken.FIN, "", linea, columna));
            return new Resultado(tokens, diagnosticos);
        }

        private void identificador() {
            int inicio = indice;
            int inicioColumna = columna;
            while (Character.isLetterOrDigit(mirar()) || mirar() == '_') {
                avanzar();
            }
            String lexema = fuente.substring(inicio, indice);
            tokens.add(new Token(PALABRAS.getOrDefault(lexema, TipoToken.IDENTIFICADOR),
                    lexema, linea, inicioColumna));
        }

        private void numero() {
            int inicio = indice;
            int inicioColumna = columna;
            while (Character.isDigit(mirar())) {
                avanzar();
            }
            tokens.add(new Token(TipoToken.NUMERO, fuente.substring(inicio, indice),
                    linea, inicioColumna));
        }

        private void simbolo() {
            int inicioLinea = linea;
            int inicioColumna = columna;
            char actual = avanzar();
            switch (actual) {
                case '+': agregar(TipoToken.MAS, "+", inicioLinea, inicioColumna); break;
                case '-': agregar(TipoToken.MENOS, "-", inicioLinea, inicioColumna); break;
                case '*': agregar(TipoToken.POR, "*", inicioLinea, inicioColumna); break;
                case '%': agregar(TipoToken.MODULO, "%", inicioLinea, inicioColumna); break;
                case '(': agregar(TipoToken.PARENTESIS_IZQ, "(", inicioLinea, inicioColumna); break;
                case ')': agregar(TipoToken.PARENTESIS_DER, ")", inicioLinea, inicioColumna); break;
                case '{': agregar(TipoToken.LLAVE_IZQ, "{", inicioLinea, inicioColumna); break;
                case '}': agregar(TipoToken.LLAVE_DER, "}", inicioLinea, inicioColumna); break;
                case '[': agregar(TipoToken.CORCHETE_IZQ, "[", inicioLinea, inicioColumna); break;
                case ']': agregar(TipoToken.CORCHETE_DER, "]", inicioLinea, inicioColumna); break;
                case '.': agregar(TipoToken.PUNTO, ".", inicioLinea, inicioColumna); break;
                case ',': agregar(TipoToken.COMA, ",", inicioLinea, inicioColumna); break;
                case ';': agregar(TipoToken.PUNTO_COMA, ";", inicioLinea, inicioColumna); break;
                case '/': agregar(TipoToken.DIVIDIR, "/", inicioLinea, inicioColumna); break;
                case '=': {
                    boolean doble = coincidir('=');
                    agregar(doble ? TipoToken.IGUAL : TipoToken.ASIGNAR,
                            doble ? "==" : "=", inicioLinea, inicioColumna);
                    break;
                }
                case '!': {
                    boolean doble = coincidir('=');
                    agregar(doble ? TipoToken.DIFERENTE : TipoToken.NO,
                            doble ? "!=" : "!", inicioLinea, inicioColumna);
                    break;
                }
                case '<': {
                    boolean doble = coincidir('=');
                    agregar(doble ? TipoToken.MENOR_IGUAL : TipoToken.MENOR,
                            doble ? "<=" : "<", inicioLinea, inicioColumna);
                    break;
                }
                case '>': {
                    boolean doble = coincidir('=');
                    agregar(doble ? TipoToken.MAYOR_IGUAL : TipoToken.MAYOR,
                            doble ? ">=" : ">", inicioLinea, inicioColumna);
                    break;
                }
                case '&':
                    if (coincidir('&')) {
                        agregar(TipoToken.Y, "&&", inicioLinea, inicioColumna);
                    } else {
                        error(inicioLinea, inicioColumna, "Se esperaba '&&' para el operador lógico AND.");
                    }
                    break;
                case '|':
                    if (coincidir('|')) {
                        agregar(TipoToken.O, "||", inicioLinea, inicioColumna);
                    } else {
                        error(inicioLinea, inicioColumna, "Se esperaba '||' para el operador lógico OR.");
                    }
                    break;
                case '"':
                    cadena(inicioLinea, inicioColumna);
                    break;
                default:
                    error(inicioLinea, inicioColumna,
                            "Carácter no reconocido: '" + actual + "'.");
                    break;
            }
        }

        private void cadena(int inicioLinea, int inicioColumna) {
            StringBuilder valor = new StringBuilder();
            while (!terminado() && mirar() != '"') {
                char actual = avanzar();
                if (actual == '\n') {
                    error(inicioLinea, inicioColumna, "La cadena no puede contener saltos de línea.");
                    return;
                }
                if (actual == '\\' && !terminado()) {
                    char escapado = avanzar();
                    if (escapado == '"' || escapado == '\\') {
                        valor.append(escapado);
                    } else {
                        error(linea, columna - 1, "Secuencia de escape no soportada.");
                    }
                } else {
                    valor.append(actual);
                }
            }
            if (terminado()) {
                error(inicioLinea, inicioColumna, "Cadena sin comilla de cierre.");
                return;
            }
            avanzar();
            tokens.add(new Token(TipoToken.CADENA, valor.toString(), inicioLinea, inicioColumna));
        }

        private void comentarioLinea() {
            while (!terminado() && mirar() != '\n') {
                avanzar();
            }
        }

        private void comentarioBloque() {
            int inicioLinea = linea;
            int inicioColumna = columna;
            avanzar();
            avanzar();
            while (!terminado() && !(mirar() == '*' && mirarSiguiente() == '/')) {
                avanzar();
            }
            if (terminado()) {
                error(inicioLinea, inicioColumna, "Comentario de bloque sin cierre '*/'.");
                return;
            }
            avanzar();
            avanzar();
        }

        private boolean coincidir(char esperado) {
            if (terminado() || mirar() != esperado) {
                return false;
            }
            avanzar();
            return true;
        }

        private void agregar(TipoToken tipo, String lexema, int fila, int columnaInicial) {
            tokens.add(new Token(tipo, lexema, fila, columnaInicial));
        }

        private void error(int fila, int columnaInicial, String mensaje) {
            diagnosticos.add(new Diagnostico("LÉXICO", fila, columnaInicial, mensaje));
        }

        private char mirar() {
            return terminado() ? '\0' : fuente.charAt(indice);
        }

        private char mirarSiguiente() {
            return indice + 1 >= fuente.length() ? '\0' : fuente.charAt(indice + 1);
        }

        private char avanzar() {
            char actual = fuente.charAt(indice++);
            if (actual == '\n') {
                linea++;
                columna = 1;
            } else {
                columna++;
            }
            return actual;
        }

        private boolean terminado() {
            return indice >= fuente.length();
        }
    }
}
