package academy.incidentradar;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public class JsonReportFormatter implements ReportedFormater {

    private static final int CONTROL_CHAR_LIMIT = 0x20;
    private static final String INDENT_1 = "  ";
    private static final String INDENT_2 = "    ";
    private static final String INDENT_3 = "      ";

    @Override
    public String format(AnalysisReport report) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        appendFiles(sb, report.files());
        appendStringField(
            sb,
            "fromDate",
            report.fromDate() == null ? null : report.fromDate().toString()
        );
        appendStringField(
            sb,
            "toDate",
            report.toDate() == null ? null : report.toDate().toString()
        );
        sb.append(INDENT_1).append("\"totalRequests\": ")
            .append(report.totalRequests()).append(",\n");
        sb.append(INDENT_1).append("\"uniqueIpsCount\": ")
            .append(report.uniqueIpsCount()).append(",\n");
        sb.append(INDENT_1).append("\"errorRatePercent\": ")
            .append(String.format(Locale.US, "%.2f", report.errorRatePercent()))
            .append(",\n");
        appendResponseSize(sb, report);
        appendTopResources(sb, report.topResources());
        appendResponseCodes(sb, report.responseCodes());
        appendHttpMethods(sb, report.httpMethods());
        sb.append("}\n");
        return sb.toString();
    }

    private void appendFiles(StringBuilder sb, List<String> files) {
        sb.append(INDENT_1).append("\"files\": [");
        if (!files.isEmpty()) {
            sb.append('\n');
            for (int i = 0; i < files.size(); i++) {
                sb.append(INDENT_2).append('"').append(escapeJson(files.get(i))).append('"');
                if (i < files.size() - 1) {
                    sb.append(',');
                }
                sb.append('\n');
            }
            sb.append(INDENT_1);
        }
        sb.append("],\n");
    }

    private void appendStringField(StringBuilder sb, String name, String value) {
        sb.append(INDENT_1).append('"').append(name).append("\": ");
        if (value == null) {
            sb.append("null");
        } else {
            sb.append('"').append(escapeJson(value)).append('"');
        }
        sb.append(",\n");
    }

    private void appendResponseSize(StringBuilder sb, AnalysisReport report) {
        String avgFormatted = String.format(Locale.US, "%.2f", report.averageResponseSize());
        sb.append(INDENT_1).append("\"responseSizeInBytes\": {\n");
        sb.append(INDENT_2).append("\"average\": ").append(avgFormatted).append(",\n");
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
                sb.append(INDENT_3).append("\"resource\": \"")
                    .append(escapeJson(stat.resource())).append("\",\n");
                sb.append(INDENT_3).append("\"totalRequestsCount\": ")
                    .append(stat.count()).append('\n');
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

    private void appendResponseCodes(StringBuilder sb, Map<Integer, Long> codes) {
        sb.append(INDENT_1).append("\"responseCodes\": [");
        if (!codes.isEmpty()) {
            sb.append('\n');
            int index = 0;
            int size = codes.size();
            for (Map.Entry<Integer, Long> entry : codes.entrySet()) {
                sb.append(INDENT_2).append("{\n");
                sb.append(INDENT_3).append("\"code\": ").append(entry.getKey()).append(",\n");
                sb.append(INDENT_3).append("\"totalRequestsCount\": ")
                    .append(entry.getValue()).append('\n');
                sb.append(INDENT_2).append('}');
                if (index < size - 1) {
                    sb.append(',');
                }
                sb.append('\n');
                index++;
            }
            sb.append(INDENT_1);
        }
        sb.append("],\n");
    }

    private void appendHttpMethods(StringBuilder sb, Map<String, Long> methods) {
        sb.append(INDENT_1).append("\"httpMethods\": {");
        if (!methods.isEmpty()) {
            sb.append('\n');
            int index = 0;
            int size = methods.size();
            for (Map.Entry<String, Long> entry : methods.entrySet()) {
                sb.append(INDENT_2).append('"').append(escapeJson(entry.getKey())).append("\": ")
                    .append(entry.getValue());
                if (index < size - 1) {
                    sb.append(',');
                }
                sb.append('\n');
                index++;
            }
            sb.append(INDENT_1);
        }
        sb.append("}\n");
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
