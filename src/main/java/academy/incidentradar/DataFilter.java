package academy.incidentradar;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public class DataFilter {
    private LocalDate to;
    private LocalDate from;

    public DataFilter(LocalDate to, LocalDate from) {
        this.to = to;
        this.from = from;
    }

    public boolean test(OffsetDateTime dateTime) {
        if (dateTime == null) {
            return false;
        }

        LocalDate logDate = dateTime.toLocalDate();

        if (from != null && logDate.isBefore(from)) {
            return false;
        }

        // Включительно: если logDate строго после to — отсекаем
        if (to != null && logDate.isAfter(to)) {
            return false;
        }

        return true;
    }
}
