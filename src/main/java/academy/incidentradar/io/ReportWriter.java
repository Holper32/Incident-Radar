package academy.incidentradar.io;

import academy.incidentradar.exception.UserInputException;
import academy.incidentradar.report.OutputFormat;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class ReportWriter {

    public void validateOutputPath(Path outputPath, OutputFormat format) {
        if (outputPath == null) {
            throw new UserInputException("Не указан путь сохранения (--output-path)");
        }
        if (Files.exists(outputPath)) {
            if (Files.isDirectory(outputPath)) {
                throw new UserInputException("Путь сохранения указывает на директорию: " + outputPath);
            }
            throw new UserInputException("Выходной файл уже существует: " + outputPath);
        }
        Path fileNamePath = outputPath.getFileName();
        if (fileNamePath == null) {
            throw new UserInputException("Некорректный путь сохранения: " + outputPath);
        }
        String fileName = fileNamePath.toString();
        if (!format.matchesExtension(fileName)) {
            throw new UserInputException("Расширение файла " + fileName + " не соответствует формату "
                    + format.getCliName() + " (ожидается " + format.getFileExtension() + ")");
        }
    }

    public void write(Path outputPath, String content) throws IOException {
        Path parent = outputPath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(outputPath, content, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
    }
}
