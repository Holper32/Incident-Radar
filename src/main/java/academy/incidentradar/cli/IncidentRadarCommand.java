package academy.incidentradar.cli;

import academy.incidentradar.exception.UserInputException;
import academy.incidentradar.io.ReportWriter;
import academy.incidentradar.model.AnalysisReport;
import academy.incidentradar.model.AnalysisRequest;
import academy.incidentradar.report.OutputFormat;
import academy.incidentradar.report.ReportFormatterFactory;
import academy.incidentradar.service.LogAnalysisService;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import picocli.CommandLine.Command;
import picocli.CommandLine.ITypeConverter;
import picocli.CommandLine.Option;

@Command(name = "incident-radar", description = "CLI-утилита для анализа NGINX-логов", mixinStandardHelpOptions = true)
public class IncidentRadarCommand implements Callable<Integer> {

    private final LogAnalysisService analysisService;
    private final ReportWriter reportWriter;
    private final ReportFormatterFactory formatterFactory;
    private final PrintStream out;

    @Option(
            names = {"-p", "--path"},
            required = true,
            arity = "1..*",
            description = "Файл, glob-маска или URL")
    private List<String> paths = List.of();

    @Option(
            names = {"-f", "--output-format"},
            converter = OutputFormatConverter.class,
            description = "Формат вывода отчёта: json, markdown или adoc")
    private OutputFormat outputFormat;

    @Option(
            names = {"-o", "--output-path"},
            description = "Путь для сохранения отчёта (если не задан — вывод в stdout)")
    private Path outputPath;

    @Option(names = "--from", description = "Начало периода (например 2026-10-01)")
    private LocalDate from;

    @Option(names = "--to", description = "Конец периода (например 2026-10-31)")
    private LocalDate to;

    @Option(names = "--compare-from", description = "Начало базового периода для сравнения")
    private LocalDate compareFrom;

    @Option(names = "--compare-to", description = "Конец базового периода для сравнения")
    private LocalDate compareTo;

    @Option(
            names = "--compare-path",
            arity = "1..*",
            description = "Путь/маска/URL для базового периода (по умолчанию --path)")
    private List<String> comparePaths = List.of();

    @SuppressWarnings("NullAway")
    public IncidentRadarCommand() {
        this(
                new LogAnalysisService(),
                new ReportWriter(),
                new ReportFormatterFactory(),
                new PrintStream(System.out, true, StandardCharsets.UTF_8));
    }

    @SuppressWarnings("NullAway")
    public IncidentRadarCommand(
            LogAnalysisService analysisService,
            ReportWriter reportWriter,
            ReportFormatterFactory formatterFactory,
            PrintStream out) {
        this.analysisService = analysisService;
        this.reportWriter = reportWriter;
        this.formatterFactory = formatterFactory;
        this.out = out;
    }

    public String getPath() {
        if (paths == null || paths.isEmpty()) {
            return "";
        }
        return paths.get(0);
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

        Optional<OutputFormat> requestedFormat = Optional.ofNullable(outputFormat);
        Optional<Path> targetPath = Optional.ofNullable(outputPath);
        OutputFormat effectiveFormat = formatterFactory.resolveFormat(requestedFormat, targetPath);

        if (targetPath.isPresent()) {
            reportWriter.validateOutputPath(targetPath.get(), effectiveFormat);
        }

        List<String> safeComparePaths = comparePaths == null ? List.of() : comparePaths;

        AnalysisRequest request = new AnalysisRequest(
                paths,
                Optional.ofNullable(from),
                Optional.ofNullable(to),
                Optional.ofNullable(compareFrom),
                Optional.ofNullable(compareTo),
                safeComparePaths);

        AnalysisReport report = analysisService.analyze(request);
        String formattedReport = formatterFactory.create(effectiveFormat).format(report);

        if (targetPath.isPresent()) {
            reportWriter.write(targetPath.get(), formattedReport);
        } else {
            out.print(formattedReport);
        }

        return 0;
    }

    public void validateArguments() {
        if (paths == null || paths.isEmpty()) {
            throw new UserInputException("Не указан путь к логам (--path)");
        }
        if (from != null && to != null && !from.isBefore(to)) {
            throw new UserInputException("Параметр --from должен быть строго меньше --to");
        }
        if (compareFrom != null && compareTo != null && !compareFrom.isBefore(compareTo)) {
            throw new UserInputException("Параметр --compare-from должен быть строго меньше --compare-to");
        }
    }

    public static class OutputFormatConverter implements ITypeConverter<OutputFormat> {
        @Override
        public OutputFormat convert(String value) {
            return OutputFormat.fromCliValue(value);
        }
    }
}
