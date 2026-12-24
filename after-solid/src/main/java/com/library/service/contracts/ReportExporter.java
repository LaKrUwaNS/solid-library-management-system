package com.library.service.contracts;

import java.nio.file.Path;
import java.util.List;

/**
 * ISP-compliant contract dedicated strictly to exporting tabular reports.
 */
public interface ReportExporter {
    void export(Path outputPath, List<String> headers, List<String[]> rows);
}
