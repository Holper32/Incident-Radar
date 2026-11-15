package academy.incidentradar;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class LogStatistics {

    private static final double P95_QUANTILE = 0.95;
    private static final double PERCENT_MULTIPLIER = 100.0;
    private static final int DECIMAL_SCALE = 2;
    private static final int INITIAL_CAPACITY = 1024;
    private static final int HOURS_IN_DAY = 24;
    private static final int ERROR_STATUS_MIN = 400;

    private long totalRequests;
    private long totalBytes;
    private long maxBytes;
    private long errorRequests;

    private long[] responseSizes = new long[INITIAL_CAPACITY];
    private int sizesCount;

    private final Map<Integer, Long> responseCodes = new HashMap<>();
    private final Map<String, Long> resourceRequests = new HashMap<>();
    private final Map<String, Long> methodCounts = new HashMap<>();
    private final Set<String> uniqueIps = new HashSet<>();
    private final long[] hourlyCounts = new long[HOURS_IN_DAY];

    public void processRecord(LogRecord record) {
        totalRequests++;

        long bytes = record.bodyBytesSent();
        totalBytes += bytes;
        if (bytes > maxBytes) {
            maxBytes = bytes;
        }
        appendResponseSize(bytes);

        int status = record.status();
        responseCodes.merge(status, 1L, Long::sum);
        if (status >= ERROR_STATUS_MIN) {
            errorRequests++;
        }

        resourceRequests.merge(record.requestResource(), 1L, Long::sum);
        methodCounts.merge(record.requestMethod(), 1L, Long::sum);
        uniqueIps.add(record.remoteAddr());
        hourlyCounts[record.timeLocal().getHour()]++;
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

    public List<Map.Entry<String,Long>> getTopResources(int limit) {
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
        return BigDecimal.valueOf(avg)
            .setScale(DECIMAL_SCALE, RoundingMode.HALF_UP)
            .doubleValue();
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

    public Map<String, Long> getHttpMethods() {
        return Collections.unmodifiableMap(methodCounts);
    }

    public long getUniqueIpsCount() {
        return uniqueIps.size();
    }

    public double getErrorRatePercent() {
        if (totalRequests == 0) {
            return 0.0;
        }
        double rate = (double) errorRequests * PERCENT_MULTIPLIER / totalRequests;
        return BigDecimal.valueOf(rate)
            .setScale(DECIMAL_SCALE, RoundingMode.HALF_UP)
            .doubleValue();
    }

    public Map<Integer, Long> getRequestsPerHour() {
        Map<Integer, Long> result = new TreeMap<>();
        for (int hour = 0; hour < HOURS_IN_DAY; hour++) {
            if (hourlyCounts[hour] > 0) {
                result.put(hour, hourlyCounts[hour]);
            }
        }
        return Collections.unmodifiableMap(result);
    }
}
