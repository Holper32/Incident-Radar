package academy.incidentradar;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class AdocReportFormatter implements ReportedFormater {

    private static final String EMPTY_VALUE = "-";

    @Override
    public String format(AnalysisReport report) {
        StringBuilder sb = new StringBuilder();
        appendGeneralInfo(sb, report);
        appendTopResources(sb, report);
        appendResponseCodes(sb, report);
        return sb.toString();
    }

    private void appendGeneralInfo(StringBuilder sb, AnalysisReport report) {
        String filesValue = report.files().isEmpty()
            ? EMPTY_VALUE
            : report.files().stream()
            .map(name -> "`" + name + "`")
            .collect(Collectors.joining(", "));
        String avgFormatted = String.format(Locale.US, "%.2f", report.averageResponseSize());

        sb.append("==== Общая информация\n\n");
        sb.append("[cols=\"1,1\", options=\"header\"]\n");
        sb.append("|===\n");
        sb.append("| Метрика | Значение\n");
        sb.append("| Файл(-ы) | ").append(filesValue).append('\n');
        sb.append("| Начальная дата | ").append(formatDate(report.fromDate())).append('\n');
        sb.append("| Конечная дата | ").append(formatDate(report.toDate())).append('\n');
        sb.append("| Количество запросов | ").append(report.totalRequests()).append('\n');
        sb.append("| Средний размер ответа | ").append(avgFormatted).append("b\n");
        sb.append("| Максимальный размер ответа | ")
            .append(report.maxResponseSize()).append("b\n");
        sb.append("| 95p размер ответа | ").append(report.p95ResponseSize()).append("b\n");
        sb.append("| Уникальных IP | ").append(report.uniqueIpsCount()).append('\n');
        sb.append("|===\n\n");
    }

    private void appendTopResources(StringBuilder sb, AnalysisReport report) {
        sb.append("==== Запрашиваемые ресурсы\n\n");
        sb.append("[cols=\"2,1\", options=\"header\"]\n");
        sb.append("|===\n");
        sb.append("| Ресурс | Количество\n");
        for (AnalysisReport.ResourceStat stat : report.topResources()) {
            sb.append("| `").append(stat.resource()).append("` | ")
                .append(stat.count()).append('\n');
        }
        sb.append("|===\n\n");
    }

    private void appendResponseCodes(StringBuilder sb, AnalysisReport report) {
        sb.append("==== Коды ответа\n\n");
        sb.append("[cols=\"1,1\", options=\"header\"]\n");
        sb.append("|===\n");
        sb.append("| Код | Количество\n");
        for (Map.Entry<Integer, Long> entry : report.responseCodes().entrySet()) {
            sb.append("| ").append(entry.getKey()).append(" | ")
                .append(entry.getValue()).append('\n');
        }
        sb.append("|===\n");
    }

    private String formatDate(LocalDate date) {
        return date == null ? EMPTY_VALUE : date.toString();
    }
}
