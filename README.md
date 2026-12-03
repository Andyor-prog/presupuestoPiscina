# Presentación del proyecto: compilador didáctico Java-subset

El proyecto integra análisis léxico, análisis sintáctico con CUP, análisis semántico y
tabla de símbolos, generación y optimización de código intermedio 3AC, y generación
de código ejecutable JVM. El caso de prueba calcula el presupuesto para impermeabilizar
una piscina rectangular.

## Requisitos

- JDK 25 o posterior (Java 25 LTS).
- Maven 3.6 o posterior.
- Python 3 con ReportLab y Pillow para regenerar el PDF y sus evidencias.

## Compilar y ejecutar

Desde la raíz del proyecto:

```text
mvn clean package
mvn exec:java "-Dexec.mainClass=act14_optimizacion_codigo.Main"
```

La gramática está en `src/act14_optimizacion_codigo/gramatica.cup`. Maven ejecuta CUP
durante `generate-sources` y genera `ParserCUP.java` y `sym.java` en el mismo directorio:
`target/generated-sources/cup/act14_optimizacion_codigo/`. No se edita `sym.java`
manualmente; se regenera a partir de la gramática. `CUPScannerAdapter` conecta los tokens
del analizador léxico con los
símbolos CUP y `AnalizadorSintactico` delega el análisis en `ParserCUP`.

El lenguaje de entrada es un subconjunto didáctico de Java, no Java completo: una clase,
métodos estáticos, `int` y `boolean`, constantes `final`, parámetros `String[]`, métodos
auxiliares de una sola sentencia `return`, expresiones, asignación, `if/else`, `while`,
`return` y `System.out.println`. No incluye objetos, campos de clase ni arreglos generales.

## Programa de prueba y resultado

El fuente procesado está en `ejemplos/PresupuestoPiscina.jv`. Las dimensiones y precios
están inicializados directamente y no se solicitan por teclado. Se calcula el piso y las
cuatro paredes interiores: 460 m², 230 litros requeridos, 12 cubetas compradas (240 litros),
10 cubetas cobradas por dos promociones de 5 por 4, $45,000 de material y $46,000 de mano
de obra. El presupuesto total es **$91,000 pesos**.

El ejemplo demuestra métodos parametrizados, expresiones aritméticas y lógicas, tabla de
símbolos, control de flujo con `if/else` y `while`, salida detallada y ejecución del código
generado en la JVM. El compilador acumula errores léxicos, sintácticos y semánticos; el
parser CUP recupera el análisis después de errores de sentencia.

## Reporte y evidencias

```text
python generar_reporte.py
```

El script compila y ejecuta el proyecto con Maven, guarda el registro íntegro en
`evidencias/salida_ejecucion.txt` y genera
`CervantesMoraJuanPablo_MunozMadrizNadyaJanneth_RamirezTorresJesusAdrian_A16_proyecto.pdf`.
El reporte incluye el código fuente del caso, una transcripción de la salida del presupuesto
y capturas del análisis, la tabla de símbolos, recuperación de errores, código 3AC y salida JVM.

Para regenerar el PDF usando la ejecución guardada, sin compilar ni ejecutar de nuevo:

```text
python generar_reporte.py --reutilizar-salida
```

El enlace público del video se añade al reporte mediante la variable de entorno `VIDEO_URL`.
Si no se define, no se muestra una sección de video en la portada.

## Archivos generados

En `salida-ejecutable/compilador-piscina/` se crean:

- `ProgramaGenerado.java` y `ProgramaGenerado.class`: fuente objetivo y bytecode JVM ejecutado.
- `codigo_maquina.txt`: traducción a instrucciones de una ISA educativa con direcciones ilustrativas.
- `tabla_simbolos.txt`: variables, etiquetas y direcciones ilustrativas del backend.

La ISA y sus direcciones son representaciones didácticas; el ejecutable real es bytecode JVM.

## Instrucciones 3AC del backend

Se admiten asignaciones, operaciones enteras `+`, `-`, `*`, `/`, `%`, etiquetas, saltos
incondicionales `goto L1` y condicionales con el formato `if a > b goto L1`. Las variables
sin valor inicial se inicializan en cero al generar el código objeto. Los operandos deben
ser identificadores o enteros decimales.
