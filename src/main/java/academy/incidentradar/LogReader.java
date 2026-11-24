package academy.incidentradar;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.Paths;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

public class LogReader {
    private final HttpClient httpClient;

    public LogReader() {
        this(HttpClient.newHttpClient());
    }

    public LogReader(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public void readLogs(String path, Consumer<String> lineConsumer) {
        if (isUrl(path)) {
            readFromUrl(path, lineConsumer);
        } else if (isGlob(path)) {
            readFromGlob(path, lineConsumer);
        } else {
            readFromFile(Paths.get(path), lineConsumer);
        }
    }

    private boolean isUrl(String path) {
        return path.startsWith("http://") || path.startsWith("https://");
    }

    private boolean isGlob(String path) {
        for (int i = 0; i < path.length(); i++) {
            if (isGlobMetaChar(path.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private boolean isGlobMetaChar(char c) {
        return c == '*' || c == '?' || c == '[' || c == '{';
    }

    private void readFromUrl(String url, Consumer<String> lineConsumer) {
        try {
            HttpRequest request =
                    HttpRequest.newBuilder().uri(URI.create(url)).GET().build();

            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());

            if (response.statusCode() != HttpURLConnection.HTTP_OK) {
                throw new UserInputException("URL вернул код ошибки: " + response.statusCode());
            }

            try (BufferedReader reader =
                    new BufferedReader(new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    lineConsumer.accept(line);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("HTTP-запрос был прерван", e);
        } catch (IOException e) {
            throw new UserInputException("Не удалось получить доступ к URL: " + e.getMessage());
        }
    }

    private void readFromFile(Path file, Consumer<String> lineConsumer) {
        if (!Files.exists(file)) {
            throw new UserInputException("Файл не существует: " + file);
        }

        validateExtension(file);

        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lineConsumer.accept(line);
            }
        } catch (IOException e) {
            throw new RuntimeException("Ошибка чтения файла: " + file, e);
        }
    }

    private void readFromGlob(String globPattern, Consumer<String> lineConsumer) {
        Path searchRoot = resolveRoot(globPattern);
        if (!Files.exists(searchRoot)) {
            throw new UserInputException("Базовая директория для поиска по маске не существует: " + searchRoot);
        }

        String normalizedGlob = globPattern.replace('\\', '/');
        PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + normalizedGlob);

        List<Path> matchedFiles;
        try (Stream<Path> paths = Files.walk(searchRoot)) {
            matchedFiles = paths.filter(Files::isRegularFile)
                    .filter(matcher::matches)
                    .filter(this::isSupportedExtension)
                    .toList();
        } catch (IOException e) {
            throw new RuntimeException("Ошибка сканирования директории: " + globPattern, e);
        }

        if (matchedFiles.isEmpty()) {
            throw new UserInputException("Не найдено подходящих лог-файлов по маске: " + globPattern);
        }

        for (Path file : matchedFiles) {
            readFromFile(file, lineConsumer);
        }
    }

    private void validateExtension(Path file) {
        if (!isSupportedExtension(file)) {
            throw new UserInputException("Неподдерживаемое расширение файла: " + file);
        }
    }

    private boolean isSupportedExtension(Path file) {
        Path fileName = file.getFileName();
        if (fileName == null) {
            return false;
        }
        String name = fileName.toString();
        return name.endsWith(".log") || name.endsWith(".txt");
    }

    private Path resolveRoot(String globPattern) {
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

        return Paths.get(prefix.substring(0, lastSlash));
    }
}
