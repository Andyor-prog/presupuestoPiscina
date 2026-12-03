package act14_optimizacion_codigo;

import java.util.List;
import java_cup.runtime.Scanner;
import java_cup.runtime.Symbol;

/**
 * Cervantes Mora Juan Pablo
 * Muñoz Madriz Nadya Janneth
 * Ramirez Torres Jesus Adrian
 */
final class CUPScannerAdapter implements Scanner {
    private final List<AnalizadorLexico.Token> tokens;
    private int actual;

    CUPScannerAdapter(List<AnalizadorLexico.Token> tokens) {
        this.tokens = tokens;
    }

    @Override
    public Symbol next_token() {
        AnalizadorLexico.Token token = tokens.get(Math.min(actual++, tokens.size() - 1));
        if (token.tipo == AnalizadorLexico.TipoToken.FIN) {
            return simbolo(sym.EOF, token);
        }
        return simbolo(idSimbolo(token.tipo), token);
    }

    private Symbol simbolo(int id, AnalizadorLexico.Token token) {
        return new Symbol(id, token.linea, token.columna, token);
    }

    private int idSimbolo(AnalizadorLexico.TipoToken tipo) {
        switch (tipo) {
            case CLASS: return sym.CLASS;
            case PUBLIC: return sym.PUBLIC;
            case STATIC: return sym.STATIC;
            case INT: return sym.INT;
            case BOOLEAN: return sym.BOOLEAN;
            case VOID: return sym.VOID;
            case STRING: return sym.STRING;
            case FINAL: return sym.FINAL;
            case IF: return sym.IF;
            case ELSE: return sym.ELSE;
            case WHILE: return sym.WHILE;
            case RETURN: return sym.RETURN;
            case TRUE: return sym.TRUE;
            case FALSE: return sym.FALSE;
            case SYSTEM: return sym.SYSTEM;
            case OUT: return sym.OUT;
            case PRINTLN: return sym.PRINTLN;
            case IDENTIFICADOR: return sym.IDENTIFICADOR;
            case NUMERO: return sym.NUMERO;
            case CADENA: return sym.CADENA;
            case MAS: return sym.MAS;
            case MENOS: return sym.MENOS;
            case POR: return sym.POR;
            case DIVIDIR: return sym.DIVIDIR;
            case MODULO: return sym.MODULO;
            case ASIGNAR: return sym.ASIGNAR;
            case IGUAL: return sym.IGUAL;
            case DIFERENTE: return sym.DIFERENTE;
            case MENOR: return sym.MENOR;
            case MENOR_IGUAL: return sym.MENOR_IGUAL;
            case MAYOR: return sym.MAYOR;
            case MAYOR_IGUAL: return sym.MAYOR_IGUAL;
            case Y: return sym.Y;
            case O: return sym.O;
            case NO: return sym.NO;
            case PARENTESIS_IZQ: return sym.PARENTESIS_IZQ;
            case PARENTESIS_DER: return sym.PARENTESIS_DER;
            case LLAVE_IZQ: return sym.LLAVE_IZQ;
            case LLAVE_DER: return sym.LLAVE_DER;
            case CORCHETE_IZQ: return sym.CORCHETE_IZQ;
            case CORCHETE_DER: return sym.CORCHETE_DER;
            case PUNTO: return sym.PUNTO;
            case COMA: return sym.COMA;
            case PUNTO_COMA: return sym.PUNTO_COMA;
            case FIN:
            default:
                throw new IllegalArgumentException("Token no mapeable a CUP: " + tipo);
        }
    }
}
