package act14_optimizacion_codigo;

import java.util.ArrayList;
import java.util.List;
import java_cup.runtime.ComplexSymbolFactory;
import java_cup.runtime.Symbol;

/**
 * Cervantes Mora Juan Pablo
 * Muñoz Madriz Nadya Janneth
 * Ramirez Torres Jesus Adrian
 */
public final class AnalizadorSintactico {
    static final class Resultado {
        final Ast.Programa programa;
        final List<Diagnostico> diagnosticos;

        Resultado(Ast.Programa programa, List<Diagnostico> diagnosticos) {
            this.programa = programa;
            this.diagnosticos = diagnosticos;
        }
    }

    public Resultado analizar(List<AnalizadorLexico.Token> tokens) {
        if (tokens == null || tokens.isEmpty()) {
            throw new IllegalArgumentException("La lista de tokens no puede estar vacía.");
        }

        ParserCUP parser = new ParserCUP(
                new CUPScannerAdapter(tokens), new ComplexSymbolFactory());
        Ast.Programa programa = null;
        try {
            Symbol resultado = parser.parse();
            if (resultado.value instanceof Ast.Programa) {
                programa = (Ast.Programa) resultado.value;
            }
        } catch (Exception excepcion) {
            AnalizadorLexico.Token fin = tokens.get(tokens.size() - 1);
            parser.registrarDiagnostico(fin,
                    "CUP no pudo recuperar el análisis: " + excepcion.getMessage());
        }

        List<Diagnostico> diagnosticos = new ArrayList<>(parser.getDiagnosticos());
        if (programa == null && diagnosticos.isEmpty()) {
            AnalizadorLexico.Token fin = tokens.get(tokens.size() - 1);
            diagnosticos.add(new Diagnostico("SINTÁCTICO", fin.linea, fin.columna,
                    "El parser CUP no produjo una estructura de programa."));
        }
        return new Resultado(programa, diagnosticos);
    }
}
