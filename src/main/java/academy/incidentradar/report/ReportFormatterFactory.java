package academy.incidentradar.report;

import java.nio.file.Path;
import java.util.Optional;

public class ReportFormatterFactory {

    public OutputFormat resolveFormat(Optional<OutputFormat> requestedFormat, Optional<Path> outputPath) {
        if (requestedFormat.isPresent()) {
            return requestedFormat.get();
        }
        if (outputPath.isPresent()) {
            Path fileName = outputPath.get().getFileName();
            if (fileName != null) {
                String name = fileName.toString();
                for (OutputFormat format : OutputFormat.values()) {
                    if (format.matchesExtension(name)) {
                        return format;
                    }
                }
            }
        }
        return OutputFormat.MARKDOWN;
    }

    public ReportedFormater create(OutputFormat format) {
        return switch (format) {
            case JSON -> new JsonReportFormatter();
            case MARKDOWN -> new MarkdownReportedFormatter();
            case ADOC -> new AdocReportFormatter();
        };
    }
}
