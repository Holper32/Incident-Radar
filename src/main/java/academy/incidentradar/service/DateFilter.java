package academy.incidentradar.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

public class DateFilter {

    private final Optional<LocalDate> from;
    private final Optional<LocalDate> to;

    public DateFilter(LocalDate from, LocalDate to) {
        this(Optional.ofNullable(from), Optional.ofNullable(to));
    }

    public DateFilter(Optional<LocalDate> from, Optional<LocalDate> to) {
        this.from = from;
        this.to = to;
    }

    public boolean test(OffsetDateTime dateTime) {
        if (dateTime == null) {
            return false;
        }

        LocalDate logDate = dateTime.toLocalDate();

        if (from.isPresent() && logDate.isBefore(from.get())) {
            return false;
        }

        if (to.isPresent() && logDate.isAfter(to.get())) {
            return false;
        }

        return true;
    }
}
