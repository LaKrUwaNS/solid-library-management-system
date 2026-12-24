package com.library.service;

import com.library.service.contracts.ReportExporter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * SRP & ISP-compliant CSV report exporter separated from core library business logic.
 */
public class CsvReportExporter implements ReportExporter {

    private static final Logger LOGGER = LoggerFactory.getLogger(CsvReportExporter.class);

    @Override
    public void export(Path outputPath, List<String> headers, List<String[]> rows) {
        if (outputPath == null) {
            throw new IllegalArgumentException("Output file path is required.");
        }
        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            writer.write(toCsvLine(headers.toArray(new String[0])));
            writer.newLine();
            for (String[] row : rows) {
                writer.write(toCsvLine(row));
                writer.newLine();
            }
        } catch (IOException ex) {
            LOGGER.error("Failed to export CSV report to {}", outputPath, ex);
            throw new IllegalStateException("Could not write CSV file: " + ex.getMessage(), ex);
        }
    }

    private String toCsvLine(String[] fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            String value = fields[i] != null ? fields[i] : "";
            sb.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        return sb.toString();
    }
}
