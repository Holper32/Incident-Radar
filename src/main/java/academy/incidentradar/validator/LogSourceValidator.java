package academy.incidentradar.validator;

import academy.incidentradar.exception.UserInputException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class LogSourceValidator {

    public boolean isUrl(String path) {
        return path.startsWith("http://") || path.startsWith("https://");
    }

    public boolean isGlob(String path) {
        for (int i = 0; i < path.length(); i++) {
            if (isGlobMetaChar(path.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    public void validateFile(Path file) {
        if (!Files.exists(file)) {
            throw new UserInputException("Файл не существует: " + file);
        }
        if (!Files.isRegularFile(file)) {
            throw new UserInputException("Указанный путь не является файлом: " + file);
        }
        validateExtension(file);
    }

    public void validateGlobRoot(Path searchRoot) {
        if (!Files.exists(searchRoot)) {
            throw new UserInputException("Базовая директория для поиска по маске не существует: " + searchRoot);
        }
    }

    public void validateMatchedFiles(List<Path> matchedFiles, String globPattern) {
        if (matchedFiles.isEmpty()) {
            throw new UserInputException("Не найдено подходящих лог-файлов по маске: " + globPattern);
        }
    }

    public void validateExtension(Path file) {
        if (!isSupportedExtension(file)) {
            throw new UserInputException("Неподдерживаемое расширение файла: " + file);
        }
    }

    public boolean isSupportedExtension(Path file) {
        Path fileName = file.getFileName();
        if (fileName == null) {
            return false;
        }
        String name = fileName.toString();
        return name.endsWith(".log") || name.endsWith(".txt");
    }

    public Path resolveRoot(String globPattern) {
        int firstWildcard = -1;
        for (int i = 0; i < globPattern.length(); i++) {
            if (isGlobMetaChar(globPattern.charAt(i))) {
                firstWildcard = i;
                break;
            }
        }

        if (firstWildcard == -1) {
            return Paths.get(".");
        }

        String prefix = globPattern.substring(0, firstWildcard);
        int lastSlash = Math.max(prefix.lastIndexOf('/'), prefix.lastIndexOf('\\'));
        if (lastSlash == -1) {
            return Paths.get(".");
        }
        if (lastSlash == 0) {
            return Paths.get(prefix.substring(0, 1));
        }

        String rootPart = prefix.substring(0, lastSlash);
        return rootPart.isEmpty() ? Paths.get("/") : Paths.get(rootPart);
    }

    private boolean isGlobMetaChar(char c) {
        return c == '*' || c == '?' || c == '[' || c == '{';
    }

    public String normalizeGlobPattern(String globPattern) {
        String normalized = globPattern.replace('\\', '/');
        if (normalized.startsWith("./")) {
            return normalized.substring(2);
        }
        return normalized;
    }
}
