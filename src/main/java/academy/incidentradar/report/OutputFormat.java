package academy.incidentradar.report;

import java.util.Locale;

public enum OutputFormat {
    MARKDOWN("markdown", ".md"),
    JSON("json", ".json"),
    ADOC("adoc", ".adoc");

    private final String cliName;
    private final String fileExtension;

    OutputFormat(String cliName, String fileExtension) {
        this.cliName = cliName;
        this.fileExtension = fileExtension;
    }

    public String getCliName() {
        return cliName;
    }

    public String getFileExtension() {
        return fileExtension;
    }

    public boolean matchesExtension(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        return switch (this) {
            case MARKDOWN -> lower.endsWith(".md") || lower.endsWith(".markdown");
            case JSON -> lower.endsWith(".json");
            case ADOC -> lower.endsWith(".adoc");
        };
    }

    public static OutputFormat fromCliValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Не указан формат вывода (--output-format)");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (OutputFormat format : values()) {
            if (format.cliName.equals(normalized)) {
                return format;
            }
        }
        throw new IllegalArgumentException("Неподдерживаемый формат вывода: " + value);
    }
}
