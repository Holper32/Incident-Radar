package academy.incidentradar.report;

import academy.incidentradar.model.AnalysisReport;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class AdocReportFormatter implements ReportedFormater {

    private static final String EMPTY_VALUE = "-";
    private static final Locale RU_LOCALE = Locale.forLanguageTag("ru");

    @Override
    public String format(AnalysisReport report) {
        StringBuilder sb = new StringBuilder();
        appendGeneralInfo(sb, report);
        appendTopResources(sb, report);
        appendResponseCodes(sb, report);
        appendDaysOfWeek(sb, report);
        appendComparison(sb, report);
        return sb.toString();
    }

    private void appendGeneralInfo(StringBuilder sb, AnalysisReport report) {
        String filesValue = formatBacktickList(report.files());
        String protocolsValue = formatBacktickList(report.uniqueProtocols());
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
                .append(report.maxResponseSize())
                .append("b\n");
        sb.append("| 95p размер ответа | ").append(report.p95ResponseSize()).append("b\n");
        sb.append("| Уникальные протоколы | ").append(protocolsValue).append('\n');
        sb.append("|===\n\n");
    }

    private void appendTopResources(StringBuilder sb, AnalysisReport report) {
        sb.append("==== Запрашиваемые ресурсы\n\n");
        sb.append("[cols=\"2,1\", options=\"header\"]\n");
        sb.append("|===\n");
        sb.append("| Ресурс | Количество\n");
        for (AnalysisReport.ResourceStat stat : report.topResources()) {
            sb.append("| `")
                    .append(stat.resource())
                    .append("` | ")
                    .append(stat.count())
                    .append('\n');
        }
        sb.append("|===\n\n");
    }

    private void appendResponseCodes(StringBuilder sb, AnalysisReport report) {
        sb.append("==== Коды ответа\n\n");
        sb.append("[cols=\"1,1\", options=\"header\"]\n");
        sb.append("|===\n");
        sb.append("| Код | Количество\n");
        for (Map.Entry<Integer, Long> entry : report.responseCodes().entrySet()) {
            sb.append("| ")
                    .append(HttpStatusText.format(entry.getKey()))
                    .append(" | ")
                    .append(entry.getValue())
                    .append('\n');
        }
        sb.append("|===\n\n");
    }

    private void appendDaysOfWeek(StringBuilder sb, AnalysisReport report) {
        if (report.requestsPerDayOfWeek().isEmpty()) {
            return;
        }
        sb.append("==== Распределение запросов по дням недели\n\n");
        sb.append("[cols=\"1,1\", options=\"header\"]\n");
        sb.append("|===\n");
        sb.append("| День недели | Количество\n");
        for (Map.Entry<DayOfWeek, Long> entry : report.requestsPerDayOfWeek().entrySet()) {
            String dayName = capitalize(entry.getKey().getDisplayName(TextStyle.FULL, RU_LOCALE));
            sb.append("| ")
                    .append(dayName)
                    .append(" | ")
                    .append(entry.getValue())
                    .append('\n');
        }
        sb.append("|===\n\n");
    }

    private void appendComparison(StringBuilder sb, AnalysisReport report) {
        if (report.comparison().isEmpty()) {
            return;
        }
        AnalysisReport.PeriodComparison cmp = report.comparison().get();
        sb.append("==== Сравнение периодов\n\n");
        sb.append("[cols=\"2,1,1,1\", options=\"header\"]\n");
        sb.append("|===\n");
        sb.append("| Метрика | Базовый период | Текущий период | Изменение\n");
        sb.append("| Количество запросов | ")
                .append(cmp.baselineTotalRequests())
                .append(" | ")
                .append(report.totalRequests())
                .append(" | ")
                .append(formatSignedLong(cmp.requestsDelta()))
                .append(" (")
                .append(formatSignedDouble(cmp.requestsDeltaPercent()))
                .append("%)\n");
        sb.append("| Средний размер ответа | ")
                .append(String.format(Locale.US, "%.2fb", cmp.baselineAverageResponseSize()))
                .append(" | ")
                .append(String.format(Locale.US, "%.2fb", report.averageResponseSize()))
                .append(" | ")
                .append(formatSignedDouble(cmp.averageResponseSizeDelta()))
                .append("b\n");
        sb.append("| Максимальный размер ответа | ")
                .append(cmp.baselineMaxResponseSize())
                .append("b | ")
                .append(report.maxResponseSize())
                .append("b | ")
                .append(formatSignedLong(cmp.maxResponseSizeDelta()))
                .append("b\n");
        sb.append("| 95p размер ответа | ")
                .append(cmp.baselineP95ResponseSize())
                .append("b | ")
                .append(report.p95ResponseSize())
                .append("b | ")
                .append(formatSignedLong(cmp.p95ResponseSizeDelta()))
                .append("b\n");
        sb.append("|===\n");
    }

    private String formatBacktickList(List<String> items) {
        if (items.isEmpty()) {
            return EMPTY_VALUE;
        }
        return items.stream().map(item -> "`" + item + "`").collect(Collectors.joining(", "));
    }

    private String formatDate(Optional<LocalDate> date) {
        return date.map(LocalDate::toString).orElse(EMPTY_VALUE);
    }

    private String capitalize(String value) {
        if (value.isEmpty()) {
            return value;
        }
        return value.substring(0, 1).toUpperCase(RU_LOCALE) + value.substring(1);
    }

    private String formatSignedLong(long value) {
        return value > 0 ? "+" + value : String.valueOf(value);
    }

    private String formatSignedDouble(double value) {
        return value > 0 ? String.format(Locale.US, "+%.2f", value) : String.format(Locale.US, "%.2f", value);
    }
}
