package academy.incidentradar.io;

import academy.incidentradar.exception.UserInputException;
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
    private final LogSourceValidator validator = new LogSourceValidator();

    public LogReader() {
        this(HttpClient.newHttpClient());
    }

    public LogReader(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public void readLogs(String path, Consumer<String> lineConsumer) {
        if (validator.isUrl(path)) {
            readFromUrl(path, lineConsumer);
        } else if (validator.isGlob(path)) {
            readFromGlob(path, lineConsumer);
        } else {
            readFromFile(Paths.get(path), lineConsumer);
        }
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
        validator.validateFile(file);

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
        Path searchRoot = validator.resolveRoot(globPattern);
        validator.validateGlobRoot(searchRoot);

        String normalizedGlob = globPattern.replace('\\', '/');
        PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + normalizedGlob);

        List<Path> matchedFiles;
        try (Stream<Path> paths = Files.walk(searchRoot)) {
            matchedFiles = paths.filter(Files::isRegularFile)
                    .filter(matcher::matches)
                    .filter(validator::isSupportedExtension)
                    .toList();
        } catch (IOException e) {
            throw new RuntimeException("Ошибка сканирования директории: " + globPattern, e);
        }

        validator.validateMatchedFiles(matchedFiles, globPattern);

        for (Path file : matchedFiles) {
            readFromFile(file, lineConsumer);
        }
    }
}
