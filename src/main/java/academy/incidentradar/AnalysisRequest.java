package academy.incidentradar;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public record AnalysisRequest(
    List<String> paths,
    Optional<LocalDate> fromDate,
    Optional<LocalDate> toDate,
    Optional<LocalDate> compareFromDate,
    Optional<LocalDate> compareToDate,
    List<String> comparePaths) {

    public AnalysisRequest {
        paths = List.copyOf(paths);
        comparePaths = List.copyOf(comparePaths);
    }

    public static AnalysisRequest of(
        String path,
        Optional<LocalDate> fromDate,
        Optional<LocalDate> toDate) {
        return new AnalysisRequest(
            List.of(path),
            fromDate,
            toDate,
            Optional.empty(),
            Optional.empty(),
            List.of());
    }

    public boolean isComparisonEnabled() {
        return compareFromDate.isPresent()
            || compareToDate.isPresent()
            || !comparePaths.isEmpty();
    }
}
