package act14_optimizacion_codigo;

import java.util.ArrayList;
import java.util.List;

/**
 * Cervantes Mora Juan Pablo
 * Muñoz Madriz Nadya Janneth
 * Ramirez Torres Jesus Adrian
 */
public final class CompiladorFuente {
    public static final class Resultado {
        public final List<AnalizadorLexico.Token> tokens;
        public final List<Diagnostico> erroresLexicos;
        public final List<Diagnostico> erroresSintacticos;
        public final List<Diagnostico> erroresSemanticos;
        public final Ast.Programa programa;
        public final TablaSimbolos tablaSimbolos;
        public final List<Instruccion3AC> codigoIntermedio;
        public final List<Instruccion3AC> codigoOptimizado;

        private Resultado(AnalizadorLexico.Resultado lexico,
                AnalizadorSintactico.Resultado sintactico,
                AnalizadorSemantico.Resultado semantico,
                List<Instruccion3AC> codigoIntermedio,
                List<Instruccion3AC> codigoOptimizado) {
            this.tokens = lexico.tokens;
            this.erroresLexicos = lexico.diagnosticos;
            this.erroresSintacticos = sintactico.diagnosticos;
            this.erroresSemanticos = semantico == null
                    ? new ArrayList<>() : semantico.diagnosticos;
            this.programa = sintactico.programa;
            this.tablaSimbolos = semantico == null ? null : semantico.tabla;
            this.codigoIntermedio = codigoIntermedio;
            this.codigoOptimizado = codigoOptimizado;
        }

        public boolean exitoso() {
            return erroresLexicos.isEmpty() && erroresSintacticos.isEmpty()
                    && erroresSemanticos.isEmpty() && codigoOptimizado != null;
        }

        public List<Diagnostico> todosLosErrores() {
            List<Diagnostico> errores = new ArrayList<>();
            errores.addAll(erroresLexicos);
            errores.addAll(erroresSintacticos);
            errores.addAll(erroresSemanticos);
            return errores;
        }
    }

    private final AnalizadorLexico lexico = new AnalizadorLexico();
    private final AnalizadorSintactico sintactico = new AnalizadorSintactico();
    private final AnalizadorSemantico semantico = new AnalizadorSemantico();
    private final GeneradorCodigoIntermedio generador = new GeneradorCodigoIntermedio();
    private final Optimizador3AC optimizador = new Optimizador3AC();

    public Resultado compilar(String fuente) {
        AnalizadorLexico.Resultado resultadoLexico = lexico.analizar(fuente);
        AnalizadorSintactico.Resultado resultadoSintactico =
                sintactico.analizar(resultadoLexico.tokens);
        AnalizadorSemantico.Resultado resultadoSemantico = null;
        List<Instruccion3AC> codigoIntermedio = null;
        List<Instruccion3AC> codigoOptimizado = null;

        if (resultadoSintactico.programa != null
                && resultadoSintactico.diagnosticos.isEmpty()) {
            resultadoSemantico = semantico.analizar(resultadoSintactico.programa);
            if (resultadoSemantico.diagnosticos.isEmpty()
                    && resultadoLexico.diagnosticos.isEmpty()) {
                codigoIntermedio = generador.generar(
                        resultadoSintactico.programa, resultadoSemantico);
                codigoOptimizado = optimizador.eliminarCodigoInalcanzable(codigoIntermedio);
            }
        }
        return new Resultado(resultadoLexico, resultadoSintactico,
                resultadoSemantico, codigoIntermedio, codigoOptimizado);
    }
}
