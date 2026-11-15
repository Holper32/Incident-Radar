package academy.incidentradar.mandatory.mr2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.incidentradar.model.LogRecord;
import academy.incidentradar.service.LogParser;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: разбор строки лога. */
@DisplayName("MR2. Парсер строки лога")
class LogParsingTest {

    private static final String REFERENCE_LINE = "93.180.71.3 - - [17/May/2015:08:05:32 +0000] "
            + "\"GET /downloads/product_1 HTTP/1.1\" 304 0 \"-\" \"Debian APT-HTTP/1.3\"";

    private final LogParser parser = new LogParser();

    @Test
    @DisplayName("Эталонная строка разбирается на корректные поля")
    void referenceLineIsParsedCorrectly() {
        Optional<LogRecord> parsed = parser.parseLine(REFERENCE_LINE);

        assertTrue(parsed.isPresent());
        LogRecord record = parsed.get();

        assertEquals("93.180.71.3", record.remoteAddr());
        assertEquals("-", record.remoteUser());
        assertEquals(OffsetDateTime.of(2015, 5, 17, 8, 5, 32, 0, ZoneOffset.UTC), record.timeLocal());
        assertEquals("GET", record.requestMethod());
        assertEquals("/downloads/product_1", record.requestResource());
        assertEquals("HTTP/1.1", record.httpProtocol());
        assertEquals(304, record.status());
        assertEquals(0L, record.bodyBytesSent());
        assertEquals("-", record.httpReferer());
        assertEquals("Debian APT-HTTP/1.3", record.httpUserAgent());
    }

    @Test
    @DisplayName("Метод, ресурс и протокол разбираются в три отдельных поля")
    void requestIsSplitIntoThreeFields() {
        Optional<LogRecord> parsed = parser.parseLine(REFERENCE_LINE);

        assertTrue(parsed.isPresent());
        LogRecord record = parsed.get();

        assertEquals("GET", record.requestMethod());
        assertEquals("/downloads/product_1", record.requestResource());
        assertEquals("HTTP/1.1", record.httpProtocol());
    }

    @Test
    @DisplayName("Битая строка пропускается с warning'ом, программа не падает")
    void malformedLineIsSkippedWithWarning() {
        Optional<LogRecord> parsed = parser.parseLine("INVALID_LOG_ENTRY_NOT_MATCHING_FORMAT");
        assertTrue(parsed.isEmpty());
    }
}
