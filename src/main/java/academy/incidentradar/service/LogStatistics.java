package academy.incidentradar.service;

import academy.incidentradar.model.LogRecord;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class LogStatistics {

    private static final double P95_QUANTILE = 0.95;
    private static final int DECIMAL_SCALE = 2;
    private static final int INITIAL_CAPACITY = 1024;

    private long totalRequests;
    private long totalBytes;
    private long maxBytes;

    private long[] responseSizes = new long[INITIAL_CAPACITY];
    private int sizesCount;

    private final Map<Integer, Long> responseCodes = new HashMap<>();
    private final Map<String, Long> resourceRequests = new HashMap<>();
    private final Set<String> uniqueProtocols = new TreeSet<>();
    private final Map<DayOfWeek, Long> dayOfWeekCounts = new EnumMap<>(DayOfWeek.class);

    public void processRecord(LogRecord record) {
        totalRequests++;

        long bytes = record.bodyBytesSent();
        totalBytes += bytes;
        if (bytes > maxBytes) {
            maxBytes = bytes;
        }
        appendResponseSize(bytes);

        responseCodes.merge(record.status(), 1L, Long::sum);
        resourceRequests.merge(record.requestResource(), 1L, Long::sum);
        uniqueProtocols.add(record.httpProtocol());
        dayOfWeekCounts.merge(record.timeLocal().getDayOfWeek(), 1L, Long::sum);
    }

    private void appendResponseSize(long value) {
        if (sizesCount == responseSizes.length) {
            responseSizes = Arrays.copyOf(responseSizes, responseSizes.length * 2);
        }
        responseSizes[sizesCount++] = value;
    }

    public long getTotalRequests() {
        return totalRequests;
    }

    public Map<Integer, Long> getResponseCodes() {
        return Collections.unmodifiableMap(responseCodes);
    }

    public List<Map.Entry<String, Long>> getTopResources(int limit) {
        return resourceRequests.entrySet().stream()
                .sorted((e1, e2) -> Long.compare(e2.getValue(), e1.getValue()))
                .limit(limit)
                .toList();
    }

    public double getAverageResponseSize() {
        if (totalRequests == 0) {
            return 0.0;
        }
        double avg = (double) totalBytes / totalRequests;
        return roundTwoDecimals(avg);
    }

    public long getMaxResponseSize() {
        return maxBytes;
    }

    /** Расчет 95-го перцентиля (метод ближайшего ранга / Nearest Rank). */
    public long getP95ResponseSize() {
        if (sizesCount == 0) {
            return 0L;
        }
        long[] sorted = Arrays.copyOf(responseSizes, sizesCount);
        Arrays.sort(sorted);

        int index = (int) Math.ceil(P95_QUANTILE * sizesCount) - 1;
        if (index < 0) {
            index = 0;
        }
        if (index >= sizesCount) {
            index = sizesCount - 1;
        }
        return sorted[index];
    }

    public List<String> getUniqueProtocols() {
        return List.copyOf(uniqueProtocols);
    }

    public Map<DayOfWeek, Long> getRequestsPerDayOfWeek() {
        if (dayOfWeekCounts.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new EnumMap<>(dayOfWeekCounts));
    }

    public static double roundTwoDecimals(double value) {
        return BigDecimal.valueOf(value)
                .setScale(DECIMAL_SCALE, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
