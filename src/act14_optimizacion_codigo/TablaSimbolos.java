package act14_optimizacion_codigo;

import java.util.ArrayList;
import java.util.List;

/**
 * Cervantes Mora Juan Pablo
 * Muñoz Madriz Nadya Janneth
 * Ramirez Torres Jesus Adrian
 */
public final class TablaSimbolos {
    private final List<String[]> entradas = new ArrayList<>();

    void agregar(String ambito, String nombre, String categoria, Ast.Tipo tipo, String detalle) {
        entradas.add(new String[] {ambito, nombre, categoria, tipo.name().toLowerCase(), detalle});
    }

    public String comoTabla() {
        StringBuilder texto = new StringBuilder();
        texto.append(String.format("%-22s | %-18s | %-12s | %-10s | %s%n",
                "Ámbito", "Símbolo", "Categoría", "Tipo", "Detalle"));
        texto.append("-----------------------|--------------------|--------------|------------|----------\n");
        for (String[] entrada : entradas) {
            texto.append(String.format("%-22s | %-18s | %-12s | %-10s | %s%n",
                    entrada[0], entrada[1], entrada[2], entrada[3], entrada[4]));
        }
        return texto.toString();
    }
}
