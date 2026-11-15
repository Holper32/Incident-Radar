package academy.incidentradar;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
        List<String> uniqueProtocols,
        Map<DayOfWeek, Long> requestsPerDayOfWeek,
        Optional<PeriodComparison> comparison) {

    private static final int DEFAULT_TOP_LIMIT = 10;
    private static final double PERCENT_MULTIPLIER = 100.0;

    public AnalysisReport {
        files = List.copyOf(files);
        responseCodes = Collections.unmodifiableMap(new TreeMap<>(responseCodes));
        topResources = List.copyOf(topResources);
        uniqueProtocols = List.copyOf(uniqueProtocols);
        requestsPerDayOfWeek = requestsPerDayOfWeek.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new EnumMap<>(requestsPerDayOfWeek));
    }

    public static AnalysisReport from(
            List<String> files, LocalDate fromDate, LocalDate toDate, LogStatistics statistics) {
        return from(files, fromDate, toDate, statistics, Optional.empty());
    }

    public static AnalysisReport from(
            List<String> files,
            LocalDate fromDate,
            LocalDate toDate,
            LogStatistics statistics,
            Optional<PeriodComparison> comparison) {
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
                statistics.getUniqueProtocols(),
                statistics.getRequestsPerDayOfWeek(),
                comparison);
    }

    public record ResourceStat(String resource, long count) {}

    public record PeriodComparison(
            List<String> baselineFiles,
            LocalDate baselineFromDate,
            LocalDate baselineToDate,
            long baselineTotalRequests,
            long requestsDelta,
            double requestsDeltaPercent,
            double baselineAverageResponseSize,
            double averageResponseSizeDelta,
            long baselineMaxResponseSize,
            long maxResponseSizeDelta,
            long baselineP95ResponseSize,
            long p95ResponseSizeDelta) {

        public PeriodComparison {
            baselineFiles = List.copyOf(baselineFiles);
        }

        public static PeriodComparison between(
                LogStatistics current,
                List<String> baselineFiles,
                LocalDate baselineFromDate,
                LocalDate baselineToDate,
                LogStatistics baseline) {
            long baseReq = baseline.getTotalRequests();
            long currReq = current.getTotalRequests();
            long reqDelta = currReq - baseReq;
            double reqDeltaPct = baseReq == 0
                    ? (currReq > 0 ? PERCENT_MULTIPLIER : 0.0)
                    : LogStatistics.roundTwoDecimals((double) reqDelta * PERCENT_MULTIPLIER / baseReq);

            double baseAvg = baseline.getAverageResponseSize();
            double avgDelta = LogStatistics.roundTwoDecimals(current.getAverageResponseSize() - baseAvg);

            long baseMax = baseline.getMaxResponseSize();
            long maxDelta = current.getMaxResponseSize() - baseMax;

            long baseP95 = baseline.getP95ResponseSize();
            long p95Delta = current.getP95ResponseSize() - baseP95;

            return new PeriodComparison(
                    baselineFiles,
                    baselineFromDate,
                    baselineToDate,
                    baseReq,
                    reqDelta,
                    reqDeltaPct,
                    baseAvg,
                    avgDelta,
                    baseMax,
                    maxDelta,
                    baseP95,
                    p95Delta);
        }
    }
}
