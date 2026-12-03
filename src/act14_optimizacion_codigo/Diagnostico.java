package act14_optimizacion_codigo;

/**
 * Cervantes Mora Juan Pablo
 * Muñoz Madriz Nadya Janneth
 * Ramirez Torres Jesus Adrian
 */
final class Diagnostico {
    final String fase;
    final int linea;
    final int columna;
    final String mensaje;

    Diagnostico(String fase, int linea, int columna, String mensaje) {
        this.fase = fase;
        this.linea = linea;
        this.columna = columna;
        this.mensaje = mensaje;
    }

    @Override
    public String toString() {
        String ubicacion = columna > 0
                ? "línea " + linea + ", columna " + columna
                : "línea " + linea;
        return "[" + fase + "] " + ubicacion + ": " + mensaje;
    }
}
