package academy.incidentradar;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.concurrent.Callable;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "incident-radar", description = "CLI-утилита для анализа NGINX-логов", mixinStandardHelpOptions = true)
public class IncidentRadarCommand implements Callable<Integer> {

    @Option(
            names = {"-p", "--path"},
            required = true,
            description = "Файл, glob-маска или URL")
    private String path;

    @Option(
            names = {"-f", "--output-format"},
            description = "Формат вывода отчёта: json или markdown")
    private OutputFormat outputFormat;

    @Option(
            names = {"-o", "--output-path"},
            description = "Путь для сохранения отчёта")
    private Path outputPath;

    @Option(names = "--from", description = "Начало периода (например 2026-10-01)")
    private LocalDate from;

    @Option(names = "--to", description = "Конец периода (например 2026-10-31)")
    private LocalDate to;

    @SuppressWarnings("NullAway")
    public IncidentRadarCommand() {}

    public String getPath() {
        return path;
    }

    public OutputFormat getOutputFormat() {
        return outputFormat;
    }

    public Path getOutputPath() {
        return outputPath;
    }

    public LocalDate getFrom() {
        return from;
    }

    public LocalDate getTo() {
        return to;
    }

    @Override
    public Integer call() throws Exception {
        validateArguments();

        LogReader logReader = new LogReader();

        logReader.readLogs(path, line -> {});
        return 0;
    }

    public void validateArguments() {
        if (from != null && to != null && !from.isBefore(to)) {
            throw new UserInputException("Параметр --from должен быть строго меньше --to");
        }

        if (outputFormat != null && outputPath != null) {
            String fileName = outputPath.getFileName().toString().toLowerCase();
            boolean isValid =
                    switch (outputFormat) {
                        case MARKDOWN -> fileName.endsWith(".md") || fileName.endsWith(".markdown");
                        case JSON -> fileName.endsWith(".json");
                        case ADOC -> fileName.endsWith(".aboc");
                    };

            if (!isValid) {
                throw new UserInputException(
                        "Расширение файла " + fileName + " не соответствует формату " + outputFormat);
            }
        }
    }
}
