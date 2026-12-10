package edu.college.helpdesk.util;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Utility for secure CSV export.
 * Implements RFC 4180 CSV formatting rules and defends against CSV Formula Injection
 * (CWE-1236 / Spreadsheet Formula Injection) by prepending a single quote to cells beginning
 * with dynamic control characters (=, +, -, @, \t, \r).
 */
public class CsvExportUtil {

    private CsvExportUtil() {
    }

    /**
     * Sanitizes and escapes a single cell value for secure spreadsheet CSV consumption.
     * Prevents formula execution in Excel/Calc/Google Sheets and escapes internal quotes.
     *
     * @param value raw cell text
     * @return properly escaped and injection-safe CSV string
     */
    public static String escapeCsvCell(String value) {
        if (value == null) {
            return "";
        }

        String str = value;

        // Defense against Spreadsheet Formula Injection:
        // If the first character is an executable operator (=, +, -, @, tab, or carriage return),
        // prepend a single quote to force the spreadsheet to evaluate it strictly as plain text.
        if (!str.isEmpty()) {
            char first = str.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                str = "'" + str;
            }
        }

        // Standard RFC 4180 quote wrapping when text contains commas, double quotes, or line breaks
        if (str.contains(",") || str.contains("\"") || str.contains("\n") || str.contains("\r")
                || str.startsWith(" ") || str.endsWith(" ")) {
            return "\"" + str.replace("\"", "\"\"") + "\"";
        }

        return str;
    }

    /**
     * Writes CSV data to disk using UTF-8 encoding with a Byte Order Mark (BOM)
     * to guarantee seamless Unicode text rendering in Microsoft Excel on Windows.
     *
     * @param file target file
     * @param rows rows of cell data
     * @throws IOException on I/O error
     */
    public static void writeCsv(File file, List<String[]> rows) throws IOException {
        if (file == null || rows == null) {
            throw new IllegalArgumentException("File and rows cannot be null.");
        }

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {

            // Write UTF-8 BOM so Windows Excel displays accents/symbols correctly
            writer.write('\ufeff');

            for (String[] row : rows) {
                StringBuilder line = new StringBuilder();
                for (int i = 0; i < row.length; i++) {
                    line.append(escapeCsvCell(row[i]));
                    if (i < row.length - 1) {
                        line.append(",");
                    }
                }
                writer.write(line.toString());
                writer.newLine();
            }
        }
    }
}

