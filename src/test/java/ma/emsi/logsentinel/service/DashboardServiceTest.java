package ma.emsi.logsentinel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import ma.emsi.logsentinel.dao.StatsDao;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DashboardServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");

    @Mock private StatsDao stats;

    private DashboardService service() {
        when(stats.incidentsByStatus(any())).thenReturn(counts(IncidentStatus.class));
        when(stats.unresolvedIncidentsBySeverity(any())).thenReturn(counts(Severity.class));
        when(stats.incidentCreationDates(any(), any())).thenReturn(List.of());
        when(stats.topIncidentSourceIps(any(), anyInt())).thenReturn(List.of());
        when(stats.topRules(any(), anyInt())).thenReturn(List.of());
        return new DashboardService(stats, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void scopesIncidentFiguresToTheAnalyst() {
        DashboardService service = service();

        DashboardService.Dashboard dashboard = service.build(TestData.user(RoleName.ANALYST, 2L));

        assertFalse(dashboard.allIncidents());
        verify(stats).incidentsByStatus(2L);
        verify(stats).unresolvedIncidentsBySeverity(2L);
        verify(stats).averageResolutionSeconds(2L);
    }

    @Test
    void showsEveryIncidentToAdministrators() {
        DashboardService service = service();
        Map<IncidentStatus, Long> byStatus = counts(IncidentStatus.class);
        byStatus.put(IncidentStatus.OPEN, 3L);
        byStatus.put(IncidentStatus.IN_PROGRESS, 2L);
        byStatus.put(IncidentStatus.RESOLVED, 9L);
        when(stats.incidentsByStatus(isNull())).thenReturn(byStatus);
        when(stats.averageResolutionSeconds(isNull())).thenReturn(3.5 * 3600);

        DashboardService.Dashboard dashboard = service.build(TestData.user(RoleName.ADMIN, 1L));

        assertTrue(dashboard.allIncidents());
        assertEquals(5, dashboard.openIncidents());
        assertEquals("3 h 30 min", dashboard.getMeanTimeToResolve());
        assertEquals(DashboardService.TREND_DAYS, dashboard.incidentsPerDay().size());
    }

    @Test
    void fillsDaysWithoutIncidents() {
        LocalDate first = LocalDate.of(2026, 12, 1);
        List<DashboardService.DayCount> days =
                DashboardService.perDay(
                        List.of(
                                Instant.parse("2026-12-02T23:59:59Z"),
                                Instant.parse("2026-12-02T00:00:00Z"),
                                Instant.parse("2026-11-30T12:00:00Z")),
                        first,
                        LocalDate.of(2026, 12, 3));

        assertEquals(3, days.size());
        assertEquals(0, days.get(0).count());
        assertEquals(2, days.get(1).count());
        assertEquals(LocalDate.of(2026, 12, 3), days.get(2).day());
    }

    @Test
    void formatsDurations() {
        assertEquals("—", DashboardService.formatDuration(null));
        assertEquals("< 1 min", DashboardService.formatDuration(Duration.ofSeconds(20)));
        assertEquals("45 min", DashboardService.formatDuration(Duration.ofMinutes(45)));
        assertEquals("2 d 4 h", DashboardService.formatDuration(Duration.ofHours(52)));
    }

    private static <E extends Enum<E>> Map<E, Long> counts(Class<E> type) {
        Map<E, Long> counts = new EnumMap<>(type);
        for (E value : type.getEnumConstants()) {
            counts.put(value, 0L);
        }
        return counts;
    }
}
