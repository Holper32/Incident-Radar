package academy.incidentradar.mandatory.mr2;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.incidentradar.service.DateFilter;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: фильтрация по датам. */
@DisplayName("MR2. Фильтр по датам")
class DateFilterTest {

    private final OffsetDateTime sampleDate = OffsetDateTime.of(2026, 3, 15, 12, 0, 0, 0, ZoneOffset.UTC);

    @Test
    @DisplayName("Без --from и --to обрабатываются все записи")
    void noFilterKeepsEverything() {
        DateFilter filter = new DateFilter((LocalDate) null, null);
        assertTrue(filter.test(sampleDate));
    }

    @Test
    @DisplayName("Только --from: открытая правая граница")
    void onlyFromIsOpenEnded() {
        DateFilter filter = new DateFilter(LocalDate.of(2026, 3, 10), null);

        assertTrue(filter.test(sampleDate));
        assertTrue(filter.test(sampleDate.plusMonths(1)));
        assertFalse(filter.test(sampleDate.minusDays(10)));
    }

    @Test
    @DisplayName("Только --to: открытая левая граница")
    void onlyToIsOpenEnded() {
        DateFilter filter = new DateFilter(null, LocalDate.of(2026, 3, 20));

        assertTrue(filter.test(sampleDate));
        assertTrue(filter.test(sampleDate.minusMonths(1)));
        assertFalse(filter.test(sampleDate.plusDays(11)));
    }

    @Test
    @DisplayName("Обе границы: период включительно")
    void bothBoundsAreInclusive() {
        DateFilter filter = new DateFilter(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 20));

        assertTrue(filter.test(sampleDate));
        assertFalse(filter.test(sampleDate.minusMonths(1)));
        assertFalse(filter.test(sampleDate.plusDays(11)));
    }
}
