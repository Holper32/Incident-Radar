package academy.incidentradar.service;

import academy.incidentradar.io.LogReader;
import academy.incidentradar.model.AnalysisReport;
import academy.incidentradar.model.AnalysisRequest;
import academy.incidentradar.model.LogRecord;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class LogAnalysisService {

    private final LogReader logReader;
    private final LogParser logParser;

    public LogAnalysisService() {
        this(new LogReader(), new LogParser());
    }

    public LogAnalysisService(LogReader logReader, LogParser logParser) {
        this.logReader = logReader;
        this.logParser = logParser;
    }

    public AnalysisReport analyze(AnalysisRequest request) {
        if (request.isComparisonEnabled()) {
            return analyzeWithComparison(request);
        }
        return analyzeSinglePeriod(request);
    }

    private AnalysisReport analyzeSinglePeriod(AnalysisRequest request) {
        DateFilter filter = new DateFilter(request.fromDate(), request.toDate());
        LogStatistics stats = new LogStatistics();

        List<String> readFiles = readAllSources(
                request.paths(),
                line -> logParser
                        .parseLine(line)
                        .filter(record -> filter.test(record.timeLocal()))
                        .ifPresent(stats::processRecord));

        return AnalysisReport.from(readFiles, request.fromDate(), request.toDate(), stats);
    }

    private AnalysisReport analyzeWithComparison(AnalysisRequest request) {
        DateFilter primaryFilter = new DateFilter(request.fromDate(), request.toDate());
        LogStatistics primaryStats = new LogStatistics();

        DateFilter baselineFilter = new DateFilter(request.compareFromDate(), request.compareToDate());
        LogStatistics baselineStats = new LogStatistics();

        List<String> baselineSources = request.comparePaths().isEmpty() ? request.paths() : request.comparePaths();
        boolean sameSource = baselineSources.equals(request.paths());

        List<String> readFiles = readAllSources(request.paths(), line -> {
            Optional<LogRecord> parsed = logParser.parseLine(line);
            if (parsed.isEmpty()) {
                return;
            }
            LogRecord record = parsed.get();
            if (primaryFilter.test(record.timeLocal())) {
                primaryStats.processRecord(record);
            }
            if (sameSource && baselineFilter.test(record.timeLocal())) {
                baselineStats.processRecord(record);
            }
        });

        if (!sameSource) {
            readAllSources(
                    baselineSources,
                    line -> logParser
                            .parseLine(line)
                            .filter(record -> baselineFilter.test(record.timeLocal()))
                            .ifPresent(baselineStats::processRecord));
        }

        AnalysisReport.PeriodComparison comparison = AnalysisReport.PeriodComparison.between(
                primaryStats, request.compareFromDate(), request.compareToDate(), baselineStats);

        return AnalysisReport.from(
                readFiles, request.fromDate(), request.toDate(), primaryStats, Optional.of(comparison));
    }

    private List<String> readAllSources(List<String> sources, Consumer<String> lineConsumer) {
        List<String> allFiles = new ArrayList<>();
        for (String source : sources) {
            allFiles.addAll(logReader.readLogs(source, lineConsumer));
        }
        return List.copyOf(allFiles);
    }
}
