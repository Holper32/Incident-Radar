package academy.incidentradar;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public record AnalysisReport(
    List<String> files,
    LocalDate fromDate,
    LocalDate toDate,
    long totalRequests,
    double averageResponseSize,
    long maxResponseSize,
    long p95ResponseSize,
    Map<Integer, Long> responseCodes,
    List<ResourceStat> topResources,
    Map<String, Long> httpMethods,
    long uniqueIpsCount,
    double errorRatePercent,
    Map<Integer, Long> requestsPerHour
) {
    private static final int DEFAULT_TOP_LIMIT = 10;

    public AnalysisReport {
        files = List.copyOf(files);
        responseCodes = Collections.unmodifiableMap(new TreeMap<>(responseCodes));
        topResources = List.copyOf(topResources);
        httpMethods = Collections.unmodifiableMap(new TreeMap<>(httpMethods));
        requestsPerHour = Collections.unmodifiableMap(new TreeMap<>(requestsPerHour));
    }

    public static AnalysisReport from(
        List<String> files,
        LocalDate fromDate,
        LocalDate toDate,
        LogStatistics statistics
    ) {
        List<ResourceStat> top = statistics.getTopResources(DEFAULT_TOP_LIMIT).stream()
            .map(entry -> new ResourceStat(entry.getKey(), entry.getValue()))
            .toList();

        return new AnalysisReport(
            files,
            fromDate,
            toDate,
            statistics.getTotalRequests(),
            statistics.getAverageResponseSize(),
            statistics.getMaxResponseSize(),
            statistics.getP95ResponseSize(),
            statistics.getResponseCodes(),
            top,
            statistics.getHttpMethods(),
            statistics.getUniqueIpsCount(),
            statistics.getErrorRatePercent(),
            statistics.getRequestsPerHour()
        );
    }

    public record ResourceStat(String resource, long count) {
    }
}
