package academy.incidentradar;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LogStatistics {

    private final double percent = 0.95;

    private long totalRequests = 0;
    private long totalBytes = 0;
    private long maxBytes = 0;

    private final Map<Integer, Long> responseCodes = new HashMap<>();
    private final Map<String, Long> resourceRequests = new HashMap<>();
    private final List<Long> responseSizes = new ArrayList<>();

    public void processRecord(LogRecord record) {
        totalRequests++;
        long bytes = record.bodyBytesSent();
        totalBytes += bytes;

        if (bytes > maxBytes) {
            maxBytes = bytes;
        }

        responseSizes.add(bytes);
        responseCodes.merge(record.status(), 1L, Long::sum);
        resourceRequests.merge(record.requestResource(), 1L, Long::sum);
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

        return BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public long getMaxResponseSize() {
        return maxBytes;
    }

    /** Расчет 95-го перцентиля (метод ближайшего ранга / Nearest Rank). */
    public long getP95ResponseSize() {
        if (responseSizes.isEmpty()) {
            return 0L;
        }
        List<Long> sorted = new ArrayList<>(responseSizes);
        Collections.sort(sorted);

        int index = (int) Math.ceil(percent * sorted.size()) - 1;
        if (index < 0) {
            index = 0;
        }
        if (index >= sorted.size()) {
            index = sorted.size() - 1;
        }
        return sorted.get(index);
    }
}
