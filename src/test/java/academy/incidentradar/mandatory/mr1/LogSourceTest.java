package academy.incidentradar.mandatory.mr1;

import static org.junit.jupiter.api.Assertions.assertEquals;

import academy.incidentradar.cli.CommandLineFactory;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: источники логов. */
@DisplayName("MR1. Источники логов")
class LogSourceTest {
    private static final String SAMPLE_LOG_LINE =
            "93.180.71.3 - - [17/May/2015:08:05:32 +0000] \"GET /downloads/product_1 HTTP/1.1\" 304 0 \"-\" \"Debian APT-HTTP/1.3\"\n";

    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("Локальный файл читается")
    void readsLocalFile() {
        int exitCode = CommandLineFactory.create().execute("--path", "samples/logs/access-2025-03-01.log");

        assertEquals(0, exitCode);
    }

    @Test
    @DisplayName("Glob-маска: в отчёт попадают все подошедшие файлы")
    void readsAllFilesMatchingGlob() {
        int exitCode = CommandLineFactory.create().execute("--path", "samples/logs/access-*.log");

        assertEquals(0, exitCode);
    }

    @Test
    @DisplayName("Лог читается по URL")
    void readsRemoteFile() throws IOException {
        String logContent = Files.readString(Path.of("samples/logs/access-2025-03-01.log"));

        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/test.log", exchange -> {
            byte[] responseBytes = logContent.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, responseBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(responseBytes);
            }
        });
        server.start();

        String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/test.log";

        int exitCode = CommandLineFactory.create().execute("--path", url);

        assertEquals(0, exitCode);
    }

    @Test
    @DisplayName("URL вернул 404 -> exit code 2")
    void remote404ExitsWithTwo() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/not-found", exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        server.start();

        String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/not-found";

        int exitCode = CommandLineFactory.create().execute("--path", url);

        assertEquals(2, exitCode);
    }
}
