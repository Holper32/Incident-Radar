package academy.incidentradar;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

public class LogReader {
    private final HttpClient httpClient;

    public LogReader() {
        this.httpClient = HttpClient.newHttpClient();
    }

    public Stream<String> readLogs(String path) {
        if (isUrl(path)) {
            return readFromUrl(path);
        }
        if (isGlob(path)) {
            return readFromGlobMask(path);
        }
        return readFromFile(Paths.get(path));
    }

    private Stream<String> readFromUrl(String Url){
        try {
            HttpRequest httpRequest=HttpRequest.newBuilder()
                .uri(URI.create(Url))
                .GET()
                .build();
            HttpResponse<Stream<String>> httpResponse=httpClient.send(httpRequest,HttpResponse.BodyHandlers.ofLines());
            if(httpResponse.statusCode() != 200) {
                throw new UserInputException("URL вернул статус: " + httpResponse.statusCode());
            }
            return httpResponse.body();
        }catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Запрос к URL был прерван", e);
        } catch (IOException e) {
            throw new UserInputException("Не удалось подключиться к URL: " + e.getMessage());
        }

    }

    //глобмаски
    private Stream<String> readFromGlobMask(String globPath){
        Path dir=resolveRoot(globPath);
        PathMatcher pathMatcher= FileSystems.getDefault().getPathMatcher("glob:"+globPath);
        try {
            List<Path> files=Files.walk(dir)
                .filter(pathMatcher::matches)
                .toList();
            if (files.isEmpty()) {
                throw new UserInputException("По маске не найдено ни одного подходящего файла: " + globPath);
            }
            return files.stream().flatMap(this::readFromFile);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    //чтение из файла
    private Stream<String> readFromFile(Path file)  {
        if (!Files.exists(file)){
            throw new UserInputException("файл не найден: "+ file);
        }
        validateExtension(file);
        try {
            return Files.lines(file);
        } catch (IOException e) {
            throw new RuntimeException("ошибка чтения файла: "+ e);
        }
    }

    private boolean isUrl(String path) {
        return path.startsWith("http://") || path.startsWith("https://");
    }

    private boolean isGlob(String path) {
        return path.contains("*") || path.contains("?");
    }

    private void validateExtension(Path file){
        String name=file.getFileName().toString();
        if(!name.endsWith(".txt") || !name.endsWith(".log")){
            throw new UserInputException("Такое расширение файла не поддерживается: " +file);
        }
    }
    private Path resolveRoot(String globPattern) {
        int firstWildcard = -1;
        for (int i = 0; i < globPattern.length(); i++) {
            char c = globPattern.charAt(i);
            if (c == '*' || c == '?') {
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

        return Paths.get(prefix.substring(0, lastSlash));
    }
}
