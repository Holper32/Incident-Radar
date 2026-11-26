package academy.incidentradar.mandatory.mr2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import academy.incidentradar.io.LogReader;
import academy.incidentradar.model.LogRecord;
import academy.incidentradar.service.LogParser;
import academy.incidentradar.service.LogStatistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: подсчёт статистики. */
@DisplayName("MR2. Статистика")
class StatisticsTest {

    private LogRecord createDummyRecord(String resource, long bytes) {
        return new LogRecord(
                "127.0.0.1",
                "-",
                OffsetDateTime.now(Clock.system(ZoneId.systemDefault())),
                "GET",
                resource,
                "HTTP/1.1",
                200,
                bytes,
                "-",
                "-");
    }

    @Test
    @DisplayName("Распределение кодов: 200,200,404,500,500,500 -> 200:2, 404:1, 500:3")
    void responseCodesAreCounted() throws IOException {
        LogParser parser = new LogParser();
        LogStatistics stats = new LogStatistics();

        try (Stream<String> lines = Files.lines(Path.of("samples/logs/reference-codes.log"))) {
            lines.map(parser::parseLine).flatMap(Optional::stream).forEach(stats::processRecord);
        }
        Map<Integer, Long> codes = stats.getResponseCodes();
        assertEquals(2L, codes.get(200));
        assertEquals(1L, codes.get(404));
        assertEquals(3L, codes.get(500));
    }

    @Test
    @DisplayName("Top-10 ресурсов отсортирован по убыванию количества")
    void topResourcesAreSortedDescending() throws IOException {
        LogReader reader = new LogReader();
        LogParser parser = new LogParser();
        LogStatistics stats = new LogStatistics();

        reader.readLogs(
                "samples/logs/access-2025-03-0*.log",
                line -> parser.parseLine(line).ifPresent(stats::processRecord));

        List<Map.Entry<String, Long>> resources = stats.getTopResources(10);
        List<Map.Entry<String, Long>> expected = List.of(
                Map.entry("/api/v1/accounts", 581L),
                Map.entry("/api/v1/cards", 489L),
                Map.entry("/api/v1/payments", 405L),
                Map.entry("/api/v1/transfers", 341L),
                Map.entry("/downloads/product_1", 223L),
                Map.entry("/downloads/product_2", 187L),
                Map.entry("/api/v1/statements", 153L),
                Map.entry("/health", 149L),
                Map.entry("/api/v1/limits", 102L),
                Map.entry("/static/app.js", 98L));

        assertEquals(expected, resources);
    }

    @Test
    @DisplayName("Размеры 100..500: average 300, max 500, p95 500")
    void responseSizeStatistics() throws IOException {
        LogParser parser = new LogParser();
        LogStatistics stats = new LogStatistics();

        try (Stream<String> lines = Files.lines(Path.of("samples/logs/reference-sizes.log"))) {
            lines.map(parser::parseLine).flatMap(Optional::stream).forEach(stats::processRecord);
        }

        assertEquals(300.0, stats.getAverageResponseSize(), 0.001);
        assertEquals(500L, stats.getMaxResponseSize());
        assertEquals(500L, stats.getP95ResponseSize());
    }

    @Test
    @DisplayName("Дробные значения округляются до 2 знаков после запятой")
    void fractionalValuesAreRoundedToTwoDecimals() {
        LogStatistics stats = new LogStatistics();
        stats.processRecord(createDummyRecord("/test", 100));
        stats.processRecord(createDummyRecord("/test", 101));

        assertEquals(100.5, stats.getAverageResponseSize(), 0.001);

        stats.processRecord(createDummyRecord("/test", 100));
        assertEquals(100.33, stats.getAverageResponseSize(), 0.001);
    }

    @Test
    @DisplayName("Выбранный метод расчёта p95 зафиксирован и воспроизводим")
    void p95MethodIsDocumentedAndStable() {
        LogStatistics stats = new LogStatistics();
        for (int i = 1; i <= 100; i++) {
            stats.processRecord(createDummyRecord("/test", i));
        }
        assertEquals(95L, stats.getP95ResponseSize());
    }
}
