package academy.incidentradar.mandatory.mr3;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.incidentradar.cli.CommandLineFactory;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Обязательные тесты: отчёты и коды возврата — blackbox-проверки CLI. */
@DisplayName("MR3. Отчёты и коды возврата")
class ReportAndExitCodeTest {

    private static final int EXIT_SUCCESS = 0;
    private static final int EXIT_MISUSE = 2;

    private static final Path SIZES_LOG = Path.of("samples", "logs", "reference-sizes.log");
    private static final Path CODES_LOG = Path.of("samples", "logs", "reference-codes.log");

    @Test
    @DisplayName("JSON-отчёт валиден и содержит все обязательные поля")
    void jsonReportIsValidAndComplete(@TempDir Path tempDir) throws IOException {
        Path outputFile = tempDir.resolve("report.json");

        int exitCode = CommandLineFactory.create()
                .execute(
                        "--path", SIZES_LOG.toString(),
                        "--output-format", "json",
                        "--output-path", outputFile.toString());

        assertEquals(EXIT_SUCCESS, exitCode);
        assertTrue(Files.exists(outputFile));

        String json = Files.readString(outputFile, StandardCharsets.UTF_8);
        assertValidJsonSyntax(json);

        assertAll(
                () -> assertTrue(json.contains("\"files\"")),
                () -> assertTrue(json.contains("\"reference-sizes.log\"")),
                () -> assertTrue(json.contains("\"totalRequestsCount\": 5")),
                () -> assertTrue(json.contains("\"responseSizeInBytes\"")),
                () -> assertTrue(json.contains("\"average\": 300.00")),
                () -> assertTrue(json.contains("\"max\": 500")),
                () -> assertTrue(json.contains("\"p95\": 500")),
                () -> assertTrue(json.contains("\"resources\"")),
                () -> assertTrue(json.contains("\"responseCodes\"")));
    }

    @Test
    @DisplayName("Markdown-отчёт содержит заголовок и таблицы")
    void markdownReportHasHeaderAndTables(@TempDir Path tempDir) throws IOException {
        Path outputFile = tempDir.resolve("report.md");

        int exitCode = CommandLineFactory.create()
                .execute(
                        "--path", CODES_LOG.toString(),
                        "--output-format", "markdown",
                        "--output-path", outputFile.toString());

        assertEquals(EXIT_SUCCESS, exitCode);
        assertTrue(Files.exists(outputFile));

        String markdown = Files.readString(outputFile, StandardCharsets.UTF_8);

        assertAll(
                () -> assertTrue(markdown.contains("#### Общая информация")),
                () -> assertTrue(markdown.contains("#### Запрашиваемые ресурсы")),
                () -> assertTrue(markdown.contains("#### Коды ответа")),
                () -> assertTrue(markdown.contains("| Метрика | Значение |")),
                () -> assertTrue(markdown.contains("|:---|---:|")),
                () -> assertTrue(markdown.contains("| Количество запросов | 6 |")),
                () -> assertTrue(markdown.contains("| 200 OK | 2 |")),
                () -> assertTrue(markdown.contains("| 404 Not Found | 1 |")),
                () -> assertTrue(markdown.contains("| 500 Internal Server Error | 3 |")));
    }

    @Test
    @DisplayName("Существующий файл отчёта не перезаписывается -> ошибка")
    void existingOutputFileIsNotOverwritten(@TempDir Path tempDir) throws IOException {
        Path existingReport = tempDir.resolve("existing-report.json");
        String originalContent = "{\"preserved\": true}";
        Files.writeString(existingReport, originalContent, StandardCharsets.UTF_8);

        int exitCode = CommandLineFactory.create()
                .execute(
                        "--path", CODES_LOG.toString(),
                        "--output-format", "json",
                        "--output-path", existingReport.toString());

        assertEquals(EXIT_MISUSE, exitCode);
        assertEquals(originalContent, Files.readString(existingReport, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Успешный запуск -> exit code 0")
    void successfulRunExitsWithZero(@TempDir Path tempDir) {
        Path outputFile = tempDir.resolve("result.md");

        int exitCode = CommandLineFactory.create()
                .execute(
                        "-p", CODES_LOG.toString(),
                        "-f", "markdown",
                        "-o", outputFile.toString());

        assertEquals(EXIT_SUCCESS, exitCode);
        assertTrue(Files.exists(outputFile));
    }

    @Test
    @DisplayName("Некорректное использование -> exit code 2, а не 1")
    void misuseExitsWithTwoNotOne(@TempDir Path tempDir) {
        Path missingLog = tempDir.resolve("does-not-exist.log");
        Path wrongExtOutput = tempDir.resolve("report.txt");

        assertAll(
                () -> assertEquals(EXIT_MISUSE, CommandLineFactory.create().execute()),
                () -> assertEquals(EXIT_MISUSE, CommandLineFactory.create().execute("-p", missingLog.toString())),
                () -> assertEquals(
                        EXIT_MISUSE, CommandLineFactory.create().execute("-p", CODES_LOG.toString(), "-f", "xml")),
                () -> assertEquals(
                        EXIT_MISUSE,
                        CommandLineFactory.create()
                                .execute(
                                        "-p", CODES_LOG.toString(),
                                        "--from", "2025-05-20",
                                        "--to", "2025-05-17")),
                () -> assertEquals(
                        EXIT_MISUSE,
                        CommandLineFactory.create()
                                .execute(
                                        "-p", CODES_LOG.toString(),
                                        "-f", "json",
                                        "-o", wrongExtOutput.toString())));
    }

    @Test
    @DisplayName("Эталонная статистика по glob-маске access-2025-03-0*.log совпадает с README")
    void sampleLogsMatchReferenceStatistics(@TempDir Path tempDir) throws IOException {
        Path outputFile = tempDir.resolve("full-report.json");

        int exitCode = CommandLineFactory.create()
                .execute(
                        "--path", "samples/logs/access-2025-03-0*.log",
                        "--output-format", "json",
                        "--output-path", outputFile.toString());

        assertEquals(EXIT_SUCCESS, exitCode);
        String json = Files.readString(outputFile, StandardCharsets.UTF_8);
        assertValidJsonSyntax(json);

        assertAll(
                () -> assertTrue(json.contains("\"totalRequestsCount\": 3000")),
                () -> assertTrue(json.contains("\"average\": 2363.94")),
                () -> assertTrue(json.contains("\"max\": 10891")),
                () -> assertTrue(json.contains("\"p95\": 5450")),
                () -> assertTrue(json.contains("\"/api/v1/accounts\"")));
    }

    private void assertValidJsonSyntax(String rawJson) {
        String json = rawJson.trim();
        assertTrue(json.startsWith("{") && json.endsWith("}"));

        JsonScanState state = new JsonScanState();
        for (int i = 0; i < json.length(); i++) {
            state.accept(json.charAt(i));
        }
        assertTrue(state.isBalanced());
    }

    private static final class JsonScanState {
        private int curlyDepth;
        private int squareDepth;
        private boolean inString;
        private boolean escaped;

        void accept(char ch) {
            if (escaped) {
                escaped = false;
                return;
            }
            if (ch == '\\' && inString) {
                escaped = true;
                return;
            }
            if (ch == '"') {
                inString = !inString;
                return;
            }
            if (!inString) {
                updateBrackets(ch);
            }
        }

        private void updateBrackets(char ch) {
            switch (ch) {
                case '{' -> curlyDepth++;
                case '}' -> curlyDepth--;
                case '[' -> squareDepth++;
                case ']' -> squareDepth--;
                default -> {}
            }
            assertTrue(curlyDepth >= 0 && squareDepth >= 0);
        }

        boolean isBalanced() {
            return !inString && curlyDepth == 0 && squareDepth == 0;
        }
    }
}
