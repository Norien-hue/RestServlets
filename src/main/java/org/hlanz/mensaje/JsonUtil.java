package org.hlanz.mensaje;

import org.hlanz.entity.Pastel;
import java.util.List;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class JsonUtil {
    // Usamos DecimalFormat con Locale.US para forzar punto como separador decimal
    private static final DecimalFormat df;

    static {
        df = new DecimalFormat("0.00");
        df.setDecimalFormatSymbols(DecimalFormatSymbols.getInstance(Locale.US));
        df.setGroupingUsed(false);
    }

    public static String pastelToJson(Pastel p) {
        if (p == null) return "null";

        // Asegurar que el precio use punto decimal
        String precioFormateado = df.format(p.getPrecio());

        return String.format(
                "{\"id\":%d,\"nombre\":\"%s\",\"sabor\":\"%s\",\"precio\":%s,\"porciones\":%d}",
                p.getId() != null ? p.getId() : 0,
                escapeJson(p.getNombre()),
                escapeJson(p.getSabor()),
                precioFormateado,  // Usamos el precio formateado con punto
                p.getPorciones()
        );
    }

    private static String escapeJson(String text) {
        if (text == null) return "";

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < ' ') {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    public static String pastelesListToJson(List<Pastel> pasteles) {
        if (pasteles == null || pasteles.isEmpty()) {
            return "[]";
        }

        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < pasteles.size(); i++) {
            json.append(pastelToJson(pasteles.get(i)));
            if (i < pasteles.size() - 1) {
                json.append(",");
            }
        }
        json.append("]");
        return json.toString();
    }

    // Convertir JSON simple a objeto Pastel (sin librerías externas)
    public static Pastel jsonToPastel(String json) {
        if (json == null || json.trim().isEmpty()) {
            return null;
        }

        Pastel pastel = new Pastel();

        try {
            // Extraer valores del JSON de forma simple
            pastel.setNombre(extraerValor(json, "nombre"));
            pastel.setSabor(extraerValor(json, "sabor"));

            String precioStr = extraerValor(json, "precio");
            if (precioStr != null && !precioStr.isEmpty()) {
                // Reemplazar comas por puntos para parsear correctamente
                precioStr = precioStr.replace(',', '.');
                try {
                    pastel.setPrecio(Double.parseDouble(precioStr));
                } catch (NumberFormatException e) {
                    pastel.setPrecio(0.0);
                }
            }

            String porcionesStr = extraerValor(json, "porciones");
            if (porcionesStr != null && !porcionesStr.isEmpty()) {
                try {
                    pastel.setPorciones(Integer.parseInt(porcionesStr));
                } catch (NumberFormatException e) {
                    pastel.setPorciones(0);
                }
            }
        } catch (Exception e) {
            System.err.println("Error al convertir JSON a Pastel: " + e.getMessage());
            return null;
        }

        return pastel;
    }

    private static String extraerValor(String json, String clave) {
        if (json == null || clave == null) return null;

        String patron = "\"" + clave + "\"";
        int inicio = json.indexOf(patron);
        if (inicio == -1) return null;

        inicio = json.indexOf(":", inicio) + 1;
        if (inicio == 0) return null;

        // Encontrar el inicio del valor
        while (inicio < json.length() && Character.isWhitespace(json.charAt(inicio))) {
            inicio++;
        }

        // Si el valor es una cadena entre comillas
        if (inicio < json.length() && json.charAt(inicio) == '"') {
            inicio++; // Saltar la comilla inicial
            int fin = json.indexOf("\"", inicio);
            if (fin == -1) return null;
            return unescapeJson(json.substring(inicio, fin));
        }
        // Si el valor es un número o booleano o null
        else {
            int fin = inicio;
            while (fin < json.length() && ",}]".indexOf(json.charAt(fin)) == -1) {
                fin++;
            }
            String valor = json.substring(inicio, fin).trim();
            if ("null".equals(valor)) return null;
            return valor;
        }
    }

    private static String unescapeJson(String text) {
        if (text == null) return "";

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                char next = text.charAt(i + 1);
                switch (next) {
                    case '"': sb.append('"'); i++; break;
                    case '\\': sb.append('\\'); i++; break;
                    case 'b': sb.append('\b'); i++; break;
                    case 'f': sb.append('\f'); i++; break;
                    case 'n': sb.append('\n'); i++; break;
                    case 'r': sb.append('\r'); i++; break;
                    case 't': sb.append('\t'); i++; break;
                    case 'u': // Unicode escape
                        if (i + 5 < text.length()) {
                            String hex = text.substring(i + 2, i + 6);
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                                i += 5;
                            } catch (NumberFormatException e) {
                                sb.append(c);
                            }
                        } else {
                            sb.append(c);
                        }
                        break;
                    default: sb.append(c);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}