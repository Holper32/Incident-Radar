package academy.incidentradar;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Locale;

public class ArgumentValidator {

    public void validateDates(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new UserInputException("Параметр --from не может быть позже --to");
        }
    }

    public void validateOutput(Path outputPath, OutputFormat outputFormat) {
        if (outputPath == null) {
            return;
        }
        if (Files.exists(outputPath) && Files.isDirectory(outputPath)) {
            throw new UserInputException("Путь сохранения указывает на директорию: " + outputPath);
        }
        Path fileNamePath = outputPath.getFileName();
        if (fileNamePath == null) {
            throw new UserInputException("Некорректный путь сохранения: " + outputPath);
        }
        if (outputFormat != null) {
            String fileName = fileNamePath.toString().toLowerCase(Locale.ROOT);
            boolean isValid =
                    switch (outputFormat) {
                        case MARKDOWN -> fileName.endsWith(".md") || fileName.endsWith(".markdown");
                        case JSON -> fileName.endsWith(".json");
                        // case ADOC -> fileName.endsWith(".adoc");
                    };
            if (!isValid) {
                throw new UserInputException(
                        "Расширение файла " + fileName + " не соответствует формату " + outputFormat);
            }
        }
    }
}
