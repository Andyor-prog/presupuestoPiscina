package act14_optimizacion_codigo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * Cervantes Mora Juan Pablo
 * Muñoz Madriz Nadya Janneth
 * Ramirez Torres Jesus Adrian
 */
public final class DemostracionCompilador {
    private DemostracionCompilador() {
    }

    public static void ejecutar() throws IOException, InterruptedException {
        System.out.println("\n========================================================");
        System.out.println("COMPILACIÓN INTEGRAL DEL PROGRAMA DE PRUEBA");
        System.out.println("========================================================");
        System.out.println(">> FUENTE JAVA-SUBSET: clase, métodos, constantes, expresiones y control");

        String fuente = new String(Files.readAllBytes(
                Paths.get("ejemplos", "PresupuestoPiscina.jv")), StandardCharsets.UTF_8);
        System.out.println(fuente);
        CompiladorFuente.Resultado resultado = new CompiladorFuente().compilar(fuente);
        mostrarFaseLexica(resultado);
        mostrarFaseSintactica(resultado);
        mostrarFaseSemantica(resultado);
        if (!resultado.exitoso()) {
            mostrarErrores(resultado.todosLosErrores());
            return;
        }

        mostrarCodigo("CÓDIGO INTERMEDIO 3AC", resultado.codigoIntermedio);
        mostrarCodigo("CÓDIGO 3AC OPTIMIZADO", resultado.codigoOptimizado);
        System.out.println(">> GENERACIÓN Y EJECUCIÓN DEL CÓDIGO OBJETO JVM");
        new GeneradorCodigoEjecutable().generarYEjecutar(
                resultado.codigoOptimizado, java.util.Collections.emptyMap(),
                Paths.get("salida-ejecutable", "compilador-piscina"));

        probarErroresPorFase();
    }

    private static void mostrarFaseLexica(CompiladorFuente.Resultado resultado) {
        System.out.println("\n>> FASE 1: ANÁLISIS LÉXICO");
        System.out.println("Tokens reconocidos: " + (resultado.tokens.size() - 1));
        int limite = Math.min(24, resultado.tokens.size() - 1);
        for (int i = 0; i < limite; i++) {
            System.out.println("   " + resultado.tokens.get(i));
        }
        if (resultado.tokens.size() - 1 > limite) {
            System.out.println("   ... (" + (resultado.tokens.size() - 1 - limite)
                    + " tokens adicionales)");
        }
        System.out.println("Errores léxicos: " + resultado.erroresLexicos.size());
    }

    private static void mostrarFaseSintactica(CompiladorFuente.Resultado resultado) {
        System.out.println("\n>> FASE 2: ANÁLISIS SINTÁCTICO");
        if (resultado.erroresSintacticos.isEmpty() && resultado.programa != null) {
            System.out.println("Estructura reconocida: clase "
                    + resultado.programa.clase.nombre + ", "
                    + resultado.programa.clase.metodos.size() + " métodos.");
        }
        mostrarErrores(resultado.erroresSintacticos);
    }

    private static void mostrarFaseSemantica(CompiladorFuente.Resultado resultado) {
        System.out.println("\n>> FASE 3: ANÁLISIS SEMÁNTICO Y TABLA DE SÍMBOLOS");
        if (resultado.tablaSimbolos != null) {
            System.out.print(resultado.tablaSimbolos.comoTabla());
        }
        mostrarErrores(resultado.erroresSemanticos);
    }

    private static void mostrarCodigo(String titulo, List<Instruccion3AC> codigo) {
        System.out.println("\n>> " + titulo + ":");
        for (Instruccion3AC instruccion : codigo) {
            System.out.println("   " + instruccion.textoOriginal);
        }
    }

    private static void probarErroresPorFase() {
        System.out.println("\n>> GESTIÓN TOLERANTE A ERRORES POR FASE");
        mostrarError("LÉXICO", String.join("\n",
                "class ErrorLexico {",
                "  static void main() { int valor = 1; @ int otro = 2; }",
                "}"));
        mostrarError("SINTÁCTICO", String.join("\n",
                "class ErrorSintactico {",
                "  static void main() { int valor = ; int posterior = 2; }",
                "}"));
        mostrarError("SEMÁNTICO", String.join("\n",
                "class ErrorSemantico {",
                "  static void main() { int valor = true; System.out.println(noExiste); }",
                "}"));
    }

    private static void mostrarError(String fase, String fuente) {
        CompiladorFuente.Resultado resultado = new CompiladorFuente().compilar(fuente);
        System.out.println("   Caso " + fase + ":");
        List<Diagnostico> errores = resultado.todosLosErrores();
        if (errores.isEmpty()) {
            System.out.println("      No se detectaron errores.");
        } else {
            for (Diagnostico diagnostico : errores) {
                if (diagnostico.fase.equals(fase)) {
                    System.out.println("      " + diagnostico);
                }
            }
            System.out.println("      El análisis continúa y conserva los diagnósticos encontrados.");
        }
    }

    private static void mostrarErrores(List<Diagnostico> errores) {
        if (errores.isEmpty()) {
            System.out.println("Errores: ninguno.");
            return;
        }
        for (Diagnostico error : errores) {
            System.out.println("   " + error);
        }
    }
}
