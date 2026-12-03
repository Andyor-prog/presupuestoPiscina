import argparse
from html import escape
import os
import shutil
from pathlib import Path
import subprocess

from PIL import Image, ImageDraw, ImageFont
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_LEFT
from reportlab.lib.pagesizes import letter
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import inch
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (
    Image as PdfImage,
    PageBreak,
    Paragraph,
    Preformatted,
    SimpleDocTemplate,
    Spacer,
    Table,
    TableStyle,
)


ROOT = Path(__file__).resolve().parent
EVIDENCE = ROOT / "evidencias"
PDF_PATH = ROOT / (
    "CervantesMoraJuanPablo_MunozMadrizNadyaJanneth_"
    "RamirezTorresJesusAdrian_A16_proyecto.pdf"
)

pdfmetrics.registerFont(TTFont("Arial", r"C:\Windows\Fonts\arial.ttf"))
pdfmetrics.registerFont(TTFont("Arial-Bold", r"C:\Windows\Fonts\arialbd.ttf"))
pdfmetrics.registerFont(TTFont("Consolas", r"C:\Windows\Fonts\consola.ttf"))
FONT_REGULAR = ImageFont.truetype(r"C:\Windows\Fonts\consola.ttf", 17)
FONT_BOLD = ImageFont.truetype(r"C:\Windows\Fonts\arialbd.ttf", 18)


def build_capture(filename, heading, command, lines):
    width = 1440
    title_height = 46
    command_height = 38
    margin = 24
    line_height = 22
    height = title_height + command_height + margin * 2 + max(1, len(lines)) * line_height
    image = Image.new("RGB", (width, height), "#101820")
    draw = ImageDraw.Draw(image)
    draw.rectangle((0, 0, width, title_height), fill="#263746")
    draw.text((20, 12), heading, font=FONT_BOLD, fill="#ffffff")
    draw.rectangle((0, title_height, width, title_height + command_height), fill="#17232d")
    draw.text((20, title_height + 9), command, font=FONT_REGULAR, fill="#78dba9")
    y = title_height + command_height + margin
    for line in lines:
        draw.text((margin, y), line.rstrip(), font=FONT_REGULAR, fill="#e7edf2")
        y += line_height
    path = EVIDENCE / filename
    image.save(path)
    return path


def add_page_chrome(canvas, doc):
    canvas.saveState()
    page_width, page_height = letter
    canvas.setStrokeColor(colors.HexColor("#d5e0e8"))
    canvas.setLineWidth(0.6)
    canvas.line(0.65 * inch, 0.55 * inch, page_width - 0.65 * inch, 0.55 * inch)
    canvas.setFont("Arial", 8)
    canvas.setFillColor(colors.HexColor("#536575"))
    canvas.drawString(0.68 * inch, 0.38 * inch, "Proyecto de software | Traductores de Lenguajes I")
    canvas.drawRightString(page_width - 0.68 * inch, 0.38 * inch, str(doc.page))
    canvas.restoreState()


def make_styles():
    styles = getSampleStyleSheet()
    styles.add(ParagraphStyle(
        name="ReportTitle", fontName="Arial-Bold", fontSize=23, leading=29,
        alignment=TA_CENTER, textColor=colors.HexColor("#15324b"), spaceAfter=12))
    styles.add(ParagraphStyle(
        name="Section", fontName="Arial-Bold", fontSize=16, leading=20,
        textColor=colors.HexColor("#15324b"), spaceBefore=5, spaceAfter=10))
    styles.add(ParagraphStyle(
        name="Subsection", fontName="Arial-Bold", fontSize=11, leading=14,
        textColor=colors.HexColor("#1c5878"), spaceBefore=7, spaceAfter=5))
    styles.add(ParagraphStyle(
        name="BodyES", fontName="Arial", fontSize=9.6, leading=14,
        alignment=TA_LEFT, spaceAfter=7))
    styles.add(ParagraphStyle(
        name="SmallES", fontName="Arial", fontSize=8.5, leading=12,
        textColor=colors.HexColor("#33495b"), spaceAfter=5))
    styles.add(ParagraphStyle(
        name="CodeBlock", fontName="Consolas", fontSize=6.5, leading=8.1,
        textColor=colors.HexColor("#17232d"), leftIndent=3, rightIndent=3))
    styles.add(ParagraphStyle(
        name="CoverInfo", fontName="Arial", fontSize=12, leading=19,
        alignment=TA_CENTER, textColor=colors.HexColor("#263746")))
    return styles


def make_table(rows, widths, header=True):
    table = Table(rows, colWidths=widths, repeatRows=1 if header else 0, hAlign="LEFT")
    commands = [
        ("GRID", (0, 0), (-1, -1), 0.45, colors.HexColor("#c8d5df")),
        ("VALIGN", (0, 0), (-1, -1), "TOP"),
        ("LEFTPADDING", (0, 0), (-1, -1), 7),
        ("RIGHTPADDING", (0, 0), (-1, -1), 7),
        ("TOPPADDING", (0, 0), (-1, -1), 6),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 6),
    ]
    if header:
        commands.extend([
            ("BACKGROUND", (0, 0), (-1, 0), colors.HexColor("#15324b")),
            ("TEXTCOLOR", (0, 0), (-1, 0), colors.white),
            ("FONTNAME", (0, 0), (-1, 0), "Arial-Bold"),
        ])
    commands.append(("FONTNAME", (0, 1 if header else 0), (-1, -1), "Arial"))
    commands.append(("FONTSIZE", (0, 0), (-1, -1), 8.5))
    table.setStyle(TableStyle(commands))
    return table


def main():
    EVIDENCE.mkdir(exist_ok=True)
    parser = argparse.ArgumentParser(description="Genera el reporte PDF de A16_proyecto.")
    parser.add_argument(
        "--reutilizar-salida",
        action="store_true",
        help="Genera el PDF usando evidencias/salida_ejecucion.txt sin compilar ni ejecutar.")
    args = parser.parse_args()
    evidence_path = EVIDENCE / "salida_ejecucion.txt"

    if args.reutilizar_salida:
        if not evidence_path.is_file():
            raise RuntimeError(f"No existe la salida guardada: {evidence_path}")
        output = evidence_path.read_text(encoding="utf-8")
    else:
        maven = os.environ.get("MAVEN_CMD") or shutil.which("mvn")
        if not maven:
            raise RuntimeError(
                "No se encontró Maven. Instálelo, defina MAVEN_CMD o use "
                "--reutilizar-salida para trabajar con la evidencia guardada.")
        run_result = subprocess.run(
            [maven, "-q", "clean", "package", "exec:java",
             "-Dexec.mainClass=act14_optimizacion_codigo.Main"],
            cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, check=False)
        output = run_result.stdout.decode("utf-8", errors="replace")
        evidence_path.write_text(output, encoding="utf-8")
        if run_result.returncode != 0:
            raise RuntimeError(
                f"Falló la compilación o ejecución de Maven (código {run_result.returncode}).\n"
                + output)

    if "\ufffd" in output:
        raise RuntimeError("La salida contiene caracteres inválidos; revise la codificación UTF-8.")
    required_sections = [
        ">> FASE 1: ANÁLISIS LÉXICO",
        ">> FASE 2: ANÁLISIS SINTÁCTICO",
        ">> FASE 3: ANÁLISIS SEMÁNTICO Y TABLA DE SÍMBOLOS",
        ">> CÓDIGO INTERMEDIO 3AC",
        ">> CÓDIGO 3AC OPTIMIZADO",
        "PRESUPUESTO PARA IMPERMEABILIZAR LA PISCINA",
    ]
    missing_sections = [section for section in required_sections if section not in output]
    if missing_sections:
        raise RuntimeError(
            "La salida guardada no contiene las secciones requeridas: "
            + ", ".join(missing_sections))

    phases_start = output.index(">> FASE 1: ANÁLISIS LÉXICO")
    phases_end = output.index(">> CÓDIGO INTERMEDIO 3AC", phases_start)
    errors_start = output.index(">> GESTIÓN TOLERANTE A ERRORES POR FASE")
    errors_end = output.index("PRUEBAS VALIDAS (OPTIMIZABLES)", errors_start)
    ir_start = output.index(">> CÓDIGO INTERMEDIO 3AC")
    ir_end = output.index(">> GENERACIÓN Y EJECUCIÓN DEL CÓDIGO OBJETO JVM", ir_start)
    budget_start = output.rindex("PRESUPUESTO PARA IMPERMEABILIZAR LA PISCINA")
    budget_end = output.index("Ejecutable JVM generado y ejecutado desde:", budget_start)
    phase_lines = output[phases_start:phases_end].strip().splitlines()
    syntax_start = phase_lines.index(">> FASE 2: ANÁLISIS SINTÁCTICO")
    semantic_start = phase_lines.index(">> FASE 3: ANÁLISIS SEMÁNTICO Y TABLA DE SÍMBOLOS")
    lex_lines = phase_lines[:syntax_start]
    syntax_lines = phase_lines[syntax_start:semantic_start]
    symbol_lines = phase_lines[semantic_start:]
    symbol_end = symbol_lines.index("Errores: ninguno.")
    symbol_table = symbol_lines[1:symbol_end]
    symbol_excerpt = symbol_table[:11] + ["   ..."] + symbol_table[-8:]
    error_lines = output[errors_start:errors_end].strip().splitlines()
    ir_lines = output[ir_start:ir_end].strip().splitlines()
    budget_lines = output[budget_start:budget_end].strip().splitlines()
    optimized_start = ir_lines.index(">> CÓDIGO 3AC OPTIMIZADO:")
    generated_ir = ir_lines[:optimized_start]
    optimized_ir = ir_lines[optimized_start:]
    ir_capture = generated_ir[:17] + ["   ..."] + optimized_ir[:17]
    runtime_command = 'mvn exec:java "-Dexec.mainClass=act14_optimizacion_codigo.Main"'

    captures = [
        build_capture(
            "captura_analisis_lexico_sintactico.png",
            "Salida real - Análisis léxico y sintáctico",
            runtime_command,
            lex_lines[:14] + lex_lines[-1:] + syntax_lines),
        build_capture(
            "captura_tabla_simbolos.png",
            "Salida real - Tabla de símbolos (extracto)",
            runtime_command,
            symbol_excerpt),
        build_capture(
            "captura_gestion_errores.png",
            "Salida real - Gestión de errores por fase",
            runtime_command,
            error_lines),
        build_capture(
            "captura_3ac_optimizado.png",
            "Salida real - Código intermedio 3AC y optimización",
            runtime_command,
            ir_capture),
        build_capture(
            "captura_ejecucion_presupuesto_compilado.png",
            "Salida real - Ejecución JVM del programa compilado",
            runtime_command,
            budget_lines),
    ]

    styles = make_styles()
    video_url = os.environ.get("VIDEO_URL", "").strip()
    if video_url:
        video_paragraph = Paragraph(
            "<b>Enlace público del video:</b> "
            f'<link href="{escape(video_url, quote=True)}" color="#1769aa">'
            f"{escape(video_url)}</link>",
            styles["BodyES"])
    else:
        video_paragraph = None
    story = [
        Spacer(1, 0.55 * inch),
        Paragraph("UNIVERSIDAD DE GUADALAJARA", styles["CoverInfo"]),
        Spacer(1, 0.35 * inch),
        Paragraph("Reporte de la práctica", styles["ReportTitle"]),
        Spacer(1, 0.25 * inch),
        Paragraph(
            "Presupuesto para impermeabilizar una piscina",
            styles["CoverInfo"]),
        Spacer(1, 0.35 * inch),
        Paragraph("<b>Equipo 5</b>", styles["CoverInfo"]),
        Spacer(1, 0.22 * inch),
        Paragraph("<b>Integrantes</b>", styles["Subsection"]),
        Paragraph(
            "Cervantes Mora Juan Pablo &nbsp;|&nbsp; 223977265<br/>"
            "Muñoz Madriz Nadya Janneth &nbsp;|&nbsp; 220478101<br/>"
            "Ramirez Torres Jesus Adrian &nbsp;|&nbsp; 222348582",
            styles["CoverInfo"]),
        *([Spacer(1, 0.15 * inch), video_paragraph] if video_paragraph else []),
        Spacer(1, 0.3 * inch),
        Paragraph("<b>Profesor:</b> José Navarro Rios", styles["CoverInfo"]),
        PageBreak(),
        Paragraph("1. Resumen ejecutivo y objetivo", styles["Section"]),
        Paragraph(
            "El compilador procesa un programa de prueba escrito en un subconjunto didáctico "
            "de Java. Recorre análisis léxico, sintáctico y semántico; registra clases, métodos "
            "y variables en una tabla de símbolos; genera y optimiza código intermedio 3AC; "
            "y traduce el resultado a una ISA educativa y a una clase Java que el JDK compila "
            "y la JVM ejecuta. El caso integrado calcula el presupuesto de impermeabilización "
            "de una piscina.",
            styles["BodyES"]),
        Paragraph("Objetivo y alcance", styles["Subsection"]),
        Paragraph(
            "Demostrar el flujo completo de compilación con una fuente que contiene clases, "
            "métodos parametrizados, constantes, variables, expresiones aritméticas y lógicas, "
            "condicionales, ciclos y salida. Las direcciones de la ISA son ilustrativas; el "
            "programa ejecutable real se genera como bytecode JVM.",
            styles["BodyES"]),
        Paragraph(
            "La gramática fuente está en src/act14_optimizacion_codigo/gramatica.cup. "
            "Durante generate-sources, java-cup genera ParserCUP.java y sym.java juntos "
            "en target/generated-sources/cup; AnalizadorSintactico invoca ese parser usando "
            "los símbolos producidos por el lexer.",
            styles["BodyES"]),
        Paragraph("2. Arquitectura y flujo de trabajo", styles["Section"]),
        make_table([
            ["Componente", "Responsabilidad"],
            ["AnalizadorLexico", "Reconoce palabras reservadas, identificadores, literales y operadores; reporta errores con ubicación."],
            ["AnalizadorSintactico", "Valida la gramática y recupera el análisis tras errores de sentencia."],
            ["AnalizadorSemantico / TablaSimbolos", "Verifica tipos, declaraciones, ámbitos, constantes, llamadas y retornos."],
            ["GeneradorCodigoIntermedio", "Traduce expresiones y control de flujo a instrucciones 3AC."],
            ["Optimizador3AC", "Elimina código inalcanzable según el flujo real de saltos y aplica reglas demostradas."],
            ["GeneradorCodigoEjecutable", "Emite ISA educativa, símbolos, fuente Java y bytecode JVM ejecutable."],
            ["CompiladorFuente y pruebas", "Integran las fases y prueban programas válidos, errores y resultados."],
        ], [2.05 * inch, 4.65 * inch]),
        Spacer(1, 8),
        make_table([
            ["Etapa", "Descripción"],
            ["1. Léxico", "Fuente de caracteres → tokens con línea y columna."],
            ["2. Sintaxis", "Tokens → estructura de clase, métodos, sentencias y expresiones."],
            ["3. Semántica", "Tipos y ámbitos validados; errores acumulados; tabla de símbolos."],
            ["4. Síntesis", "AST → 3AC → optimización del flujo → ISA ilustrativa y Java."],
            ["5. Ejecución", "El JDK compila la fuente generada; la JVM ejecuta el programa."],
        ], [1.7 * inch, 5.0 * inch]),
        Paragraph("Alcance del lenguaje fuente", styles["Subsection"]),
        Paragraph(
            "Es un subconjunto didáctico, no Java completo: una clase con métodos static, "
            "tipos int/boolean, constantes final, parámetros String[], llamadas, expresiones, "
            "if/else, while, return y System.out.println. Los métodos auxiliares se limitan "
            "a una sentencia return para su expansión a 3AC. No se admiten objetos, campos "
            "ni arreglos generales.",
            styles["SmallES"]),
        Paragraph("3. Optimizaciones y verificación", styles["Section"]),
        make_table([
            ["Regla demostrada", "Efecto"],
            ["Código inalcanzable", "Elimina instrucciones posteriores a un salto hasta su etiqueta destino."],
            ["Variables no usadas", "Conserva las variables que influyen en el resultado solicitado."],
            ["Cálculos repetidos", "Reutiliza el valor de una subexpresión equivalente."],
            ["Asignaciones sobrescritas", "Retira asignaciones reemplazadas y simplifica copias temporales."],
            ["Constantes encadenadas", "Reduce x + 5 + 10 a x + 15."],
        ], [2.0 * inch, 4.7 * inch]),
        Spacer(1, 8),
        Paragraph(
            "La ejecución realiza cinco demostraciones de optimización y tres controles "
            "negativos: no elimina datos necesarios, no fusiona expresiones diferentes "
            "y preserva el flujo condicional. En la prueba aritmética, con x = 10, tanto "
            "el código original como el optimizado producen 25.",
            styles["BodyES"]),
        make_table([
            ["Validación", "Resultado observado"],
            ["Cálculo original", "t1 = x + 5; t2 = t1 + 10; result = t2 → 25"],
            ["Cálculo optimizado", "result = x + 15 → 25"],
            ["Salto condicional", "x = 10; como x > 5, result = 10"],
        ], [2.0 * inch, 4.7 * inch]),
        Paragraph("4. Traducción y productos generados", styles["Section"]),
        Paragraph(
            "Para el ejemplo result = x + 15, el backend produce instrucciones "
            "ilustrativas LOAD, ADDI y STORE; asigna direcciones a variables y etiquetas; "
            "y genera una clase Java que ejecuta la operación. Las direcciones 0x1000 y "
            "0x2000 no representan código nativo. La fuente y el archivo .class sí son "
            "compilados por el JDK y ejecutados por la JVM.",
            styles["BodyES"]),
        make_table([
            ["Archivo", "Contenido"],
            ["ProgramaGenerado.java / .class", "Fuente objetivo generada y bytecode JVM ejecutable."],
            ["codigo_maquina.txt", "Secuencia de instrucciones de la ISA educativa."],
            ["tabla_simbolos.txt", "Variables, etiquetas y direcciones ilustrativas."],
        ], [2.3 * inch, 4.4 * inch]),
        Paragraph("5. Caso aplicado: presupuesto de piscina", styles["Section"]),
        Paragraph(
            "El ejemplo usa datos inicializados en el código y una función parametrizada "
            "para calcular el presupuesto. Se considera el interior de la piscina abierta: "
            "piso y cuatro paredes. El rendimiento indicado ya corresponde a dos manos.",
            styles["BodyES"]),
        make_table([
            ["Cálculo", "Operación", "Resultado"],
            ["Piso", "10 x 30", "300 m²"],
            ["Paredes largas", "2 x 30 x 2", "120 m²"],
            ["Paredes cortas", "2 x 10 x 2", "40 m²"],
            ["Área interior", "300 + 120 + 40", "460 m²"],
            ["Pintura requerida", "460 / 2", "230 L"],
            ["Compra de cubetas", "techo(230 / 20)", "12 cubetas / 240 L"],
            ["Promoción", "2 grupos de 5 por el precio de 4", "10 cubetas cobradas"],
            ["Material", "10 x $4,500", "$45,000"],
            ["Mano de obra", "460 x $100", "$46,000"],
            ["Presupuesto total", "$45,000 + $46,000", "$91,000 pesos"],
        ], [1.55 * inch, 2.95 * inch, 2.2 * inch]),
        Spacer(1, 6),
        Paragraph(
            "El redondeo hacia arriba asegura material suficiente: se compran 240 L "
            "para cubrir los 230 L requeridos. La promoción reduce el cobro de 12 a "
            "10 cubetas y ahorra $9,000 frente al precio regular. El costo de mano de "
            "obra se calcula sobre los 460 m² considerados.",
            styles["BodyES"]),
        Paragraph("6. Evidencia de ejecución", styles["Section"]),
        Paragraph(
            "Las siguientes capturas se preparan a partir de la salida estándar obtenida "
            "al compilar y ejecutar el programa con el JDK. Los valores corresponden a "
            "esa ejecución; el registro completo se conserva en evidencias/salida_ejecucion.txt.",
            styles["BodyES"]),
    ]

    capture_titles = [
        "Evidencia 1 — Análisis léxico y sintáctico con CUP",
        "Evidencia 2 — Tabla de símbolos del análisis semántico",
        "Evidencia 3 — Recuperación de errores por fase",
        "Evidencia 4 — 3AC generado y optimizado",
        "Evidencia 5 — Presupuesto ejecutado en JVM",
    ]
    for title, capture in zip(capture_titles, captures):
        story.extend([
            PageBreak(),
            Paragraph(title, styles["Section"]),
            Spacer(1, 5),
            PdfImage(str(capture), width=7.05 * inch, height=5.5 * inch, kind="proportional"),
        ])

    story.extend([
        PageBreak(),
        Paragraph("7. Ejecución del proyecto", styles["Section"]),
        Paragraph("Requisitos: JDK 25 (LTS) y Maven 3.6 o posterior.", styles["BodyES"]),
        Preformatted(
            "mvn clean package\n"
            'mvn exec:java "-Dexec.mainClass=act14_optimizacion_codigo.Main"',
            styles["CodeBlock"]),
        Spacer(1, 8),
        Paragraph(
            "El programa principal ejecuta las pruebas del compilador, compila el fuente "
            "ejemplos/PresupuestoPiscina.jv y ejecuta el programa JVM generado. Los archivos "
            "de salida quedan en salida-ejecutable/compilador-piscina/.",
            styles["BodyES"]),
        PageBreak(),
        Paragraph("Anexo A. Código fuente del caso de prueba", styles["Section"]),
        Paragraph(
            "Fuente real procesada por el lexer, el parser CUP, el análisis semántico y "
            "el generador de código intermedio.",
            styles["BodyES"]),
        Preformatted(
            (ROOT / "ejemplos" / "PresupuestoPiscina.jv").read_text(encoding="utf-8"),
            styles["CodeBlock"]),
        PageBreak(),
        Paragraph("Anexo B. Salida de ejecución del presupuesto", styles["Section"]),
        Paragraph(
            "Extracto de la ejecución guardada en evidencias/salida_ejecucion.txt. "
            "Incluye los conceptos y valores calculados por el programa compilado.",
            styles["BodyES"]),
        Preformatted("\n".join(budget_lines), styles["CodeBlock"]),
        Paragraph("Conclusión", styles["Subsection"]),
        Paragraph(
            "La entrega muestra el recorrido del programa fuente por el análisis léxico, "
            "sintáctico con CUP, semántico, generación y optimización 3AC, y ejecución JVM. "
            "El caso de piscina arroja 460 m², 230 L, 12 cubetas adquiridas (10 cobradas por "
            "promoción), $45,000 de material, $46,000 de mano de obra y $91,000 de total.",
            styles["BodyES"]),
    ])

    document = SimpleDocTemplate(
        str(PDF_PATH), pagesize=letter,
        rightMargin=0.68 * inch, leftMargin=0.68 * inch,
        topMargin=0.68 * inch, bottomMargin=0.72 * inch,
        title="Reporte de la práctica",
        author=(
            "Cervantes Mora Juan Pablo; Muñoz Madriz Nadya Janneth; "
            "Ramirez Torres Jesus Adrian"),
        subject="Arquitectura, resultados y evidencias de ejecución del proyecto")
    document.build(story, onFirstPage=add_page_chrome, onLaterPages=add_page_chrome)
    print(f"PDF: {PDF_PATH}")
    print(f"Capturas: {len(captures)}")
    print(f"Salida: {evidence_path}")
    print(f"Bytes PDF: {PDF_PATH.stat().st_size}")


if __name__ == "__main__":
    main()
