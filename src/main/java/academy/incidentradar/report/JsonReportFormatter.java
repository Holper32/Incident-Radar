package academy.incidentradar.report;

import academy.incidentradar.model.AnalysisReport;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class JsonReportFormatter implements ReportedFormater {

    private static final int CONTROL_CHAR_LIMIT = 0x20;
    private static final String INDENT_1 = "  ";
    private static final String INDENT_2 = "    ";
    private static final String INDENT_3 = "      ";

    @Override
    public String format(AnalysisReport report) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        appendStringArray(sb, "files", report.files());
        appendDateField(sb, "fromDate", report.fromDate());
        appendDateField(sb, "toDate", report.toDate());
        sb.append(INDENT_1)
                .append("\"totalRequestsCount\": ")
                .append(report.totalRequests())
                .append(",\n");
        appendStringArray(sb, "uniqueProtocols", report.uniqueProtocols());
        appendResponseSize(sb, report);
        appendTopResources(sb, report.topResources());

        boolean hasDays = !report.requestsPerDayOfWeek().isEmpty();
        boolean hasComparison = report.comparison().isPresent();
        appendResponseCodes(sb, report.responseCodes(), !hasDays && !hasComparison);

        if (hasDays) {
            appendDaysOfWeek(sb, report.requestsPerDayOfWeek(), !hasComparison);
        }
        if (hasComparison) {
            appendComparison(sb, report.comparison().get());
        }
        sb.append("}\n");
        return sb.toString();
    }

    private void appendStringArray(StringBuilder sb, String fieldName, List<String> items) {
        sb.append(INDENT_1).append('"').append(fieldName).append("\": [");
        if (!items.isEmpty()) {
            sb.append('\n');
            for (int i = 0; i < items.size(); i++) {
                sb.append(INDENT_2).append('"').append(escapeJson(items.get(i))).append('"');
                if (i < items.size() - 1) {
                    sb.append(',');
                }
                sb.append('\n');
            }
            sb.append(INDENT_1);
        }
        sb.append("],\n");
    }

    private void appendDateField(StringBuilder sb, String name, Optional<LocalDate> date) {
        sb.append(INDENT_1).append('"').append(name).append("\": ");
        if (date.isEmpty()) {
            sb.append("null");
        } else {
            sb.append('"').append(escapeJson(date.get().toString())).append('"');
        }
        sb.append(",\n");
    }

    private void appendResponseSize(StringBuilder sb, AnalysisReport report) {
        sb.append(INDENT_1).append("\"responseSizeInBytes\": {\n");
        sb.append(INDENT_2)
                .append("\"average\": ")
                .append(formatDecimal(report.averageResponseSize()))
                .append(",\n");
        sb.append(INDENT_2).append("\"max\": ").append(report.maxResponseSize()).append(",\n");
        sb.append(INDENT_2).append("\"p95\": ").append(report.p95ResponseSize()).append('\n');
        sb.append(INDENT_1).append("},\n");
    }

    private void appendTopResources(StringBuilder sb, List<AnalysisReport.ResourceStat> resources) {
        sb.append(INDENT_1).append("\"resources\": [");
        if (!resources.isEmpty()) {
            sb.append('\n');
            for (int i = 0; i < resources.size(); i++) {
                AnalysisReport.ResourceStat stat = resources.get(i);
                sb.append(INDENT_2).append("{\n");
                sb.append(INDENT_3)
                        .append("\"resource\": \"")
                        .append(escapeJson(stat.resource()))
                        .append("\",\n");
                sb.append(INDENT_3)
                        .append("\"totalRequestsCount\": ")
                        .append(stat.count())
                        .append('\n');
                sb.append(INDENT_2).append('}');
                if (i < resources.size() - 1) {
                    sb.append(',');
                }
                sb.append('\n');
            }
            sb.append(INDENT_1);
        }
        sb.append("],\n");
    }

    private void appendResponseCodes(StringBuilder sb, Map<Integer, Long> codes, boolean isLast) {
        sb.append(INDENT_1).append("\"responseCodes\": [");
        if (!codes.isEmpty()) {
            sb.append('\n');
            int index = 0;
            int size = codes.size();
            for (Map.Entry<Integer, Long> entry : codes.entrySet()) {
                sb.append(INDENT_2).append("{\n");
                sb.append(INDENT_3).append("\"code\": ").append(entry.getKey()).append(",\n");
                sb.append(INDENT_3)
                        .append("\"totalRequestsCount\": ")
                        .append(entry.getValue())
                        .append('\n');
                sb.append(INDENT_2).append('}');
                if (index < size - 1) {
                    sb.append(',');
                }
                sb.append('\n');
                index++;
            }
            sb.append(INDENT_1);
        }
        sb.append(isLast ? "]\n" : "],\n");
    }

    private void appendDaysOfWeek(StringBuilder sb, Map<DayOfWeek, Long> days, boolean isLast) {
        sb.append(INDENT_1).append("\"requestsPerDayOfWeek\": {\n");
        int index = 0;
        int size = days.size();
        for (Map.Entry<DayOfWeek, Long> entry : days.entrySet()) {
            sb.append(INDENT_2)
                    .append('"')
                    .append(entry.getKey().name())
                    .append("\": ")
                    .append(entry.getValue());
            if (index < size - 1) {
                sb.append(',');
            }
            sb.append('\n');
            index++;
        }
        sb.append(INDENT_1).append(isLast ? "}\n" : "},\n");
    }

    private void appendComparison(StringBuilder sb, AnalysisReport.PeriodComparison cmp) {
        sb.append(INDENT_1).append("\"comparison\": {\n");
        sb.append(INDENT_2)
                .append("\"baselineFromDate\": ")
                .append(cmp.baselineFromDate() == null ? "null" : "\"" + cmp.baselineFromDate() + "\"")
                .append(",\n");
        sb.append(INDENT_2)
                .append("\"baselineToDate\": ")
                .append(cmp.baselineToDate() == null ? "null" : "\"" + cmp.baselineToDate() + "\"")
                .append(",\n");
        sb.append(INDENT_2)
                .append("\"baselineTotalRequests\": ")
                .append(cmp.baselineTotalRequests())
                .append(",\n");
        sb.append(INDENT_2)
                .append("\"requestsDelta\": ")
                .append(cmp.requestsDelta())
                .append(",\n");
        sb.append(INDENT_2)
                .append("\"requestsDeltaPercent\": ")
                .append(formatDecimal(cmp.requestsDeltaPercent()))
                .append(",\n");
        sb.append(INDENT_2)
                .append("\"baselineAverageResponseSize\": ")
                .append(formatDecimal(cmp.baselineAverageResponseSize()))
                .append(",\n");
        sb.append(INDENT_2)
                .append("\"averageResponseSizeDelta\": ")
                .append(formatDecimal(cmp.averageResponseSizeDelta()))
                .append(",\n");
        sb.append(INDENT_2)
                .append("\"baselineMaxResponseSize\": ")
                .append(cmp.baselineMaxResponseSize())
                .append(",\n");
        sb.append(INDENT_2)
                .append("\"maxResponseSizeDelta\": ")
                .append(cmp.maxResponseSizeDelta())
                .append(",\n");
        sb.append(INDENT_2)
                .append("\"baselineP95ResponseSize\": ")
                .append(cmp.baselineP95ResponseSize())
                .append(",\n");
        sb.append(INDENT_2)
                .append("\"p95ResponseSizeDelta\": ")
                .append(cmp.p95ResponseSizeDelta())
                .append('\n');
        sb.append(INDENT_1).append("}\n");
    }

    private static String formatDecimal(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private static String escapeJson(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (ch < CONTROL_CHAR_LIMIT) {
                        escaped.append(String.format(Locale.US, "\\u%04x", (int) ch));
                    } else {
                        escaped.append(ch);
                    }
                }
            }
        }
        return escaped.toString();
    }
}
