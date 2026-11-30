package academy.incidentradar.io;

import academy.incidentradar.exception.UserInputException;
import academy.incidentradar.validator.LogSourceValidator;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

public class LogReader {
    private final HttpClient httpClient;
    private final LogSourceValidator validator = new LogSourceValidator();

    public LogReader() {
        this(HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build());
    }

    public LogReader(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public List<String> readLogs(String path, Consumer<String> lineConsumer) {
        if (validator.isUrl(path)) {
            readFromUrl(path, lineConsumer);
            return List.of(path);
        }
        if (validator.isGlob(path)) {
            return readFromGlob(path, lineConsumer);
        }
        Path file = Paths.get(path);
        readFromFile(file, lineConsumer);
        return List.of(extractFileName(file));
    }

    private void readFromUrl(String url, Consumer<String> lineConsumer) {
        try {
            URI uri = URI.create(url);
            HttpRequest request = HttpRequest.newBuilder().uri(uri).GET().build();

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
        } catch (IllegalArgumentException e) {
            throw new UserInputException("Некорректный URL: " + url);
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

    private List<String> readFromGlob(String globPattern, Consumer<String> lineConsumer) {
        Path searchRoot = validator.resolveRoot(globPattern);
        validator.validateGlobRoot(searchRoot);

        String normalizedGlob = validator.normalizeGlobPattern(globPattern);
        PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + normalizedGlob);

        List<Path> matchedFiles;
        try (Stream<Path> paths = Files.walk(searchRoot)) {
            matchedFiles = paths.filter(Files::isRegularFile)
                    .filter(p -> matcher.matches(p.normalize()))
                    .filter(validator::isSupportedExtension)
                    .sorted(Comparator.comparing(Path::toString))
                    .toList();
        } catch (IOException e) {
            throw new RuntimeException("Ошибка сканирования директории: " + globPattern, e);
        }

        validator.validateMatchedFiles(matchedFiles, globPattern);

        List<String> fileNames = new ArrayList<>(matchedFiles.size());
        for (Path file : matchedFiles) {
            readFromFile(file, lineConsumer);
            fileNames.add(extractFileName(file));
        }
        return List.copyOf(fileNames);
    }

    private String extractFileName(Path file) {
        Path fileName = file.getFileName();
        return fileName == null ? file.toString() : fileName.toString();
    }
}
