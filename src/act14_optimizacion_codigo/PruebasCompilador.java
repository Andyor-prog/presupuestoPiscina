package act14_optimizacion_codigo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Cervantes Mora Juan Pablo
 * Muñoz Madriz Nadya Janneth
 * Ramirez Torres Jesus Adrian
 */
public final class PruebasCompilador {
    private PruebasCompilador() {
    }

    public static void ejecutar() {
        verificarTokensCompuestos();
        verificarCompilacionValida();
        verificarErroresPorFase();
        verificarAlcanzabilidadConSaltos();
        System.out.println(">> PRUEBAS AUTOMÁTICAS DEL COMPILADOR: 4 grupos aprobados");
    }

    private static void verificarTokensCompuestos() {
        AnalizadorLexico.Resultado resultado = new AnalizadorLexico()
                .analizar("a == b && c != d || e <= f && g >= h");
        exigir(resultado.diagnosticos.isEmpty(), "El lexer reportó errores para operadores válidos.");
        List<AnalizadorLexico.TipoToken> operadores = new ArrayList<>();
        for (AnalizadorLexico.Token token : resultado.tokens) {
            if (token.tipo == AnalizadorLexico.TipoToken.IGUAL
                    || token.tipo == AnalizadorLexico.TipoToken.Y
                    || token.tipo == AnalizadorLexico.TipoToken.DIFERENTE
                    || token.tipo == AnalizadorLexico.TipoToken.O
                    || token.tipo == AnalizadorLexico.TipoToken.MENOR_IGUAL
                    || token.tipo == AnalizadorLexico.TipoToken.MAYOR_IGUAL) {
                operadores.add(token.tipo);
            }
        }
        exigir(operadores.equals(Arrays.asList(
                AnalizadorLexico.TipoToken.IGUAL,
                AnalizadorLexico.TipoToken.Y,
                AnalizadorLexico.TipoToken.DIFERENTE,
                AnalizadorLexico.TipoToken.O,
                AnalizadorLexico.TipoToken.MENOR_IGUAL,
                AnalizadorLexico.TipoToken.Y,
                AnalizadorLexico.TipoToken.MAYOR_IGUAL)),
                "El lexer clasificó incorrectamente los operadores compuestos.");
    }

    private static void verificarCompilacionValida() {
        String fuente = String.join("\n",
                "class Prueba {",
                "  static int sumar(int a, int b) { return a + b; }",
                "  static void main() {",
                "    int total = sumar(2, 3);",
                "    if (total == 5 && total > 0) { System.out.println(total); }",
                "  }",
                "}");
        CompiladorFuente.Resultado resultado = new CompiladorFuente().compilar(fuente);
        exigir(resultado.exitoso(), "El programa válido no completó todas las fases: "
                + resultado.todosLosErrores());
        exigir(resultado.codigoOptimizado.stream()
                .anyMatch(instruccion -> "CONDICIONAL".equals(instruccion.tipo)),
                "No se generó 3AC para la condición.");
        exigir(resultado.codigoOptimizado.stream()
                .anyMatch(instruccion -> "IMPRIMIR".equals(instruccion.tipo)),
                "No se generó la instrucción de salida.");
    }

    private static void verificarErroresPorFase() {
        CompiladorFuente.Resultado lexico = new CompiladorFuente().compilar(
                "class L { static void main() { @ } }");
        exigir(!lexico.erroresLexicos.isEmpty(), "No se detectó el error léxico.");

        CompiladorFuente.Resultado sintactico = new CompiladorFuente().compilar(
                "class S { static void main() { int a = ; int posterior = 2; } }");
        exigir(!sintactico.erroresSintacticos.isEmpty(),
                "No se detectó el error sintáctico.");
        exigir(sintactico.programa != null
                        && sintactico.programa.clase.metodos.get(0).cuerpo.sentencias.stream()
                            .anyMatch(sentencia -> sentencia instanceof Ast.Declaracion
                                    && "posterior".equals(
                                        ((Ast.Declaracion) sentencia).nombre)),
                "CUP no recuperó el análisis después del error de sentencia.");

        CompiladorFuente.Resultado semantico = new CompiladorFuente().compilar(
                "class M { static void main() { int a = true; System.out.println(noExiste); } }");
        exigir(semantico.erroresSemanticos.size() >= 2,
                "El análisis semántico no acumuló errores independientes.");
        exigir(semantico.codigoOptimizado == null,
                "Se generó código a pesar de tener errores semánticos.");

        CompiladorFuente.Resultado noInicializada = new CompiladorFuente().compilar(
                "class I { static void main() { int valor; System.out.println(valor); } }");
        exigir(noInicializada.erroresSemanticos.stream()
                        .anyMatch(error -> error.mensaje.contains("antes de recibir un valor")),
                "No se detectó el uso de una variable antes de inicializarla.");
    }

    private static void verificarAlcanzabilidadConSaltos() {
        List<Instruccion3AC> codigo = Arrays.asList(
                new Instruccion3AC("if x > 0 goto L1", "CONDICIONAL", null, "x", ">", "0"),
                new Instruccion3AC("goto L2", "GOTO", "L2", null, null, null),
                new Instruccion3AC("dead = 99", "ASIGNACION", "dead", "99", null, null),
                new Instruccion3AC("L1:", "ETIQUETA", "L1", null, null, null),
                new Instruccion3AC("result = 1", "ASIGNACION", "result", "1", null, null),
                new Instruccion3AC("goto L3", "GOTO", "L3", null, null, null),
                new Instruccion3AC("L2:", "ETIQUETA", "L2", null, null, null),
                new Instruccion3AC("result = 0", "ASIGNACION", "result", "0", null, null),
                new Instruccion3AC("L3:", "ETIQUETA", "L3", null, null, null));
        List<Instruccion3AC> optimizado =
                new Optimizador3AC().eliminarCodigoInalcanzable(codigo);
        exigir(optimizado.stream().noneMatch(i -> "dead = 99".equals(i.textoOriginal)),
                "No se eliminó la instrucción inalcanzable.");
        exigir(optimizado.stream().anyMatch(i -> "L1".equals(i.destino))
                        && optimizado.stream().anyMatch(i -> "L2".equals(i.destino)),
                "La optimización eliminó una etiqueta destino válida.");
    }

    private static void exigir(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new IllegalStateException("Falló una prueba del compilador: " + mensaje);
        }
    }
}
