package academy.incidentradar.mandatory.mr1;

import static org.junit.jupiter.api.Assertions.assertEquals;

import academy.incidentradar.cli.CommandLineFactory;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Обязательные тесты: валидация аргументов командной строки. */
@DisplayName("MR1. Валидация аргументов CLI")
class CliValidationTest {

    @Test
    @DisplayName("Не передан обязательный --path -> exit code 2")
    void missingPathExitsWithTwo() {
        int exitCode = CommandLineFactory.create().execute();
        assertEquals(2, exitCode);
    }

    @ParameterizedTest
    @ValueSource(strings = {"xml", "csv", "txt"})
    @DisplayName("Неподдерживаемый --output-format \"{0}\" -> exit code 2")
    void unsupportedOutputFormatExitsWithTwo(String format) {
        int exitCode = CommandLineFactory.create().execute("--path", "dummy.log", "--output-format", format);
        assertEquals(2, exitCode);
    }

    @Test
    @DisplayName("--from больше или равен --to -> exit code 2")
    void fromNotBeforeToExitsWithTwo() {
        int exitCode = CommandLineFactory.create()
                .execute("--path", "dummy.log", "--from", "2025-03-10", "--to", "2025-03-01");
        assertEquals(2, exitCode);
    }

    @Test
    @DisplayName("Несуществующий локальный файл -> exit code 2")
    void missingLocalFileExitsWithTwo() {
        int exitCode = CommandLineFactory.create().execute("--path", "non_existing_file_path_12345.log");
        assertEquals(2, exitCode);
    }

    @Test
    @DisplayName("Расширение файла отчёта не соответствует формату -> exit code 2")
    void outputExtensionMismatchExitsWithTwo(@TempDir Path tempDir) {
        Path reportFile = tempDir.resolve("report.json");
        int exitCode = CommandLineFactory.create()
                .execute("--path", "dummy.log", "--output-format", "markdown", "--output-path", reportFile.toString());
        assertEquals(2, exitCode);
    }
}
