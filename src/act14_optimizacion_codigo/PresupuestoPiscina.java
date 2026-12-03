package act14_optimizacion_codigo;

import java.util.Locale;

/**
 * Cervantes Mora Juan Pablo
 * Muñoz Madriz Nadya Janneth
 * Ramirez Torres Jesus Adrian
 */
public final class PresupuestoPiscina {
    private PresupuestoPiscina() {
    }

    public static void ejecutar() {
        DatosEntrada datos = obtenerDatosIniciales();
        Presupuesto presupuesto = calcularPresupuesto(
                datos.frente,
                datos.largo,
                datos.profundidad,
                datos.coberturaPorLitro,
                datos.litrosPorCubeta,
                datos.precioPorCubeta,
                datos.cubetasPorPromocion,
                datos.cubetasPagadasPorPromocion,
                datos.costoManoObraPorMetroCuadrado);
        mostrarPresupuesto(datos, presupuesto);
    }

    private static DatosEntrada obtenerDatosIniciales() {
        return new DatosEntrada(10, 30, 2, 2, 20, 4500, 5, 4, 100);
    }

    static Presupuesto calcularPresupuesto(
            double frente,
            double largo,
            double profundidad,
            double coberturaPorLitro,
            double litrosPorCubeta,
            double precioPorCubeta,
            int cubetasPorPromocion,
            int cubetasPagadasPorPromocion,
            double costoManoObraPorMetroCuadrado) {
        if (frente <= 0 || largo <= 0 || profundidad <= 0
                || coberturaPorLitro <= 0 || litrosPorCubeta <= 0
                || precioPorCubeta < 0 || cubetasPorPromocion <= 0
                || cubetasPagadasPorPromocion < 0
                || cubetasPagadasPorPromocion > cubetasPorPromocion
                || costoManoObraPorMetroCuadrado < 0) {
            throw new IllegalArgumentException("Los datos del presupuesto deben ser válidos.");
        }

        double areaPiso = frente * largo;
        double areaParedesLargas = 2 * largo * profundidad;
        double areaParedesCortas = 2 * frente * profundidad;
        double areaTotal = areaPiso + areaParedesLargas + areaParedesCortas;
        int litrosNecesarios = (int) Math.ceil(areaTotal / coberturaPorLitro);
        int cubetasNecesarias = (int) Math.ceil(litrosNecesarios / litrosPorCubeta);
        int promocionesCompletas = cubetasNecesarias / cubetasPorPromocion;
        int cubetasPagadas = cubetasNecesarias
                - promocionesCompletas * (cubetasPorPromocion - cubetasPagadasPorPromocion);
        double costoSinPromocion = cubetasNecesarias * precioPorCubeta;
        double costoImpermeabilizante = cubetasPagadas * precioPorCubeta;
        double ahorroPromocion = costoSinPromocion - costoImpermeabilizante;
        double costoManoObra = areaTotal * costoManoObraPorMetroCuadrado;
        double costoTotal = costoImpermeabilizante + costoManoObra;

        return new Presupuesto(areaPiso, areaParedesLargas, areaParedesCortas,
                areaTotal, litrosNecesarios, cubetasNecesarias,
                cubetasNecesarias * litrosPorCubeta, promocionesCompletas,
                cubetasPagadas, ahorroPromocion, costoImpermeabilizante,
                costoManoObra, costoTotal);
    }

    private static void mostrarPresupuesto(DatosEntrada datos, Presupuesto presupuesto) {
        System.out.println("\n--------------------------------------------------------");
        System.out.println(" PRESUPUESTO PARA IMPERMEABILIZAR LA PISCINA");
        System.out.println("--------------------------------------------------------");
        System.out.printf(Locale.ROOT, "Dimensiones: %.0f m de frente x %.0f m de largo x %.0f m de profundidad%n",
                datos.frente, datos.largo, datos.profundidad);
        System.out.println("\nANÁLISIS DE SUPERFICIE (interior):");
        System.out.printf(Locale.ROOT, "  Piso: %.0f x %.0f = %.2f m²%n",
                datos.frente, datos.largo, presupuesto.areaPiso);
        System.out.printf(Locale.ROOT, "  2 paredes largas: 2 x %.0f x %.0f = %.2f m²%n",
                datos.largo, datos.profundidad, presupuesto.areaParedesLargas);
        System.out.printf(Locale.ROOT, "  2 paredes cortas: 2 x %.0f x %.0f = %.2f m²%n",
                datos.frente, datos.profundidad, presupuesto.areaParedesCortas);
        System.out.printf(Locale.ROOT, "  Área total: %.2f + %.2f + %.2f = %.2f m²%n",
                presupuesto.areaPiso, presupuesto.areaParedesLargas,
                presupuesto.areaParedesCortas, presupuesto.areaTotal);

        System.out.println("\nCÁLCULO DE MATERIAL:");
        System.out.printf(Locale.ROOT, "  Rendimiento (dos manos): %.2f m² por litro%n",
                datos.coberturaPorLitro);
        System.out.printf(Locale.ROOT, "  Litros necesarios: %.2f / %.2f = %d L%n",
                presupuesto.areaTotal, datos.coberturaPorLitro, presupuesto.litrosNecesarios);
        System.out.printf(Locale.ROOT, "  Cubetas necesarias: techo(%d / %.0f) = %d cubetas%n",
                presupuesto.litrosNecesarios, datos.litrosPorCubeta, presupuesto.cubetasNecesarias);
        System.out.printf(Locale.ROOT, "  Litros comprados: %d x %.0f = %.0f L%n",
                presupuesto.cubetasNecesarias, datos.litrosPorCubeta, presupuesto.litrosComprados);
        System.out.printf(Locale.ROOT, "  Promoción: %d cubetas por el precio de %d; promociones aplicadas: %d%n",
                datos.cubetasPorPromocion, datos.cubetasPagadasPorPromocion,
                presupuesto.promocionesAplicadas);
        System.out.printf(Locale.ROOT, "  Cubetas cobradas: %d; ahorro por promoción: $%.2f%n",
                presupuesto.cubetasPagadas, presupuesto.ahorroPromocion);
        System.out.printf(Locale.ROOT, "  Impermeabilizante: %d x $%.2f = $%.2f%n",
                presupuesto.cubetasPagadas, datos.precioPorCubeta,
                presupuesto.costoImpermeabilizante);

        System.out.println("\nCÁLCULO DE MANO DE OBRA Y TOTAL:");
        System.out.printf(Locale.ROOT, "  Mano de obra: %.2f m² x $%.2f = $%.2f%n",
                presupuesto.areaTotal, datos.costoManoObraPorMetroCuadrado,
                presupuesto.costoManoObra);
        System.out.printf(Locale.ROOT, "  PRESUPUESTO TOTAL: $%.2f + $%.2f = $%.2f pesos%n",
                presupuesto.costoImpermeabilizante, presupuesto.costoManoObra,
                presupuesto.costoTotal);
        System.out.println("--------------------------------------------------------");
    }

    private static final class DatosEntrada {
        private final double frente;
        private final double largo;
        private final double profundidad;
        private final double coberturaPorLitro;
        private final double litrosPorCubeta;
        private final double precioPorCubeta;
        private final int cubetasPorPromocion;
        private final int cubetasPagadasPorPromocion;
        private final double costoManoObraPorMetroCuadrado;

        private DatosEntrada(double frente, double largo, double profundidad,
                double coberturaPorLitro, double litrosPorCubeta,
                double precioPorCubeta, int cubetasPorPromocion,
                int cubetasPagadasPorPromocion, double costoManoObraPorMetroCuadrado) {
            this.frente = frente;
            this.largo = largo;
            this.profundidad = profundidad;
            this.coberturaPorLitro = coberturaPorLitro;
            this.litrosPorCubeta = litrosPorCubeta;
            this.precioPorCubeta = precioPorCubeta;
            this.cubetasPorPromocion = cubetasPorPromocion;
            this.cubetasPagadasPorPromocion = cubetasPagadasPorPromocion;
            this.costoManoObraPorMetroCuadrado = costoManoObraPorMetroCuadrado;
        }
    }

    static final class Presupuesto {
        final double areaPiso;
        final double areaParedesLargas;
        final double areaParedesCortas;
        final double areaTotal;
        final int litrosNecesarios;
        final int cubetasNecesarias;
        final double litrosComprados;
        final int promocionesAplicadas;
        final int cubetasPagadas;
        final double ahorroPromocion;
        final double costoImpermeabilizante;
        final double costoManoObra;
        final double costoTotal;

        private Presupuesto(double areaPiso, double areaParedesLargas,
                double areaParedesCortas, double areaTotal, int litrosNecesarios,
                int cubetasNecesarias, double litrosComprados, int promocionesAplicadas,
                int cubetasPagadas, double ahorroPromocion, double costoImpermeabilizante,
                double costoManoObra, double costoTotal) {
            this.areaPiso = areaPiso;
            this.areaParedesLargas = areaParedesLargas;
            this.areaParedesCortas = areaParedesCortas;
            this.areaTotal = areaTotal;
            this.litrosNecesarios = litrosNecesarios;
            this.cubetasNecesarias = cubetasNecesarias;
            this.litrosComprados = litrosComprados;
            this.promocionesAplicadas = promocionesAplicadas;
            this.cubetasPagadas = cubetasPagadas;
            this.ahorroPromocion = ahorroPromocion;
            this.costoImpermeabilizante = costoImpermeabilizante;
            this.costoManoObra = costoManoObra;
            this.costoTotal = costoTotal;
        }
    }
}
