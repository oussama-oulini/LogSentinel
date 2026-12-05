package ma.emsi.logsentinel.web.servlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import ma.emsi.logsentinel.exception.NotFoundException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.support.TestData;
import ma.emsi.logsentinel.web.Params;
import ma.emsi.logsentinel.web.ViewFunctions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WebHelpersTest {
    @Mock private HttpServletRequest request;

    @Test
    void splitsPathIntoSegments() {
        when(request.getPathInfo()).thenReturn("/12/edit");
        assertEquals(List.of("12", "edit"), AppServlet.segments(request));
        when(request.getPathInfo()).thenReturn(null);
        assertEquals(List.of(), AppServlet.segments(request));
    }

    @Test
    void treatsMalformedIdsAsMissingPages() {
        assertEquals(12L, AppServlet.id("12"));
        assertThrows(NotFoundException.class, () -> AppServlet.id("abc"));
        assertThrows(NotFoundException.class, () -> AppServlet.id("0"));
        assertThrows(NotFoundException.class, () -> AppServlet.id("99999999999999999999"));
    }

    @Test
    void parsesTypedParameters() {
        when(request.getParameter("severity")).thenReturn("critical");
        when(request.getParameter("bad")).thenReturn("EXTREME");
        when(request.getParameter("blank")).thenReturn("  ");
        when(request.getParameter("from")).thenReturn("2026-12-05");
        when(request.getParameter("page")).thenReturn("x");

        assertEquals(Severity.CRITICAL, Params.optionalEnum(request, "severity", Severity.class));
        assertThrows(
                ValidationException.class,
                () -> Params.optionalEnum(request, "bad", Severity.class));
        assertNull(Params.string(request, "blank"));
        assertEquals(Instant.parse("2026-12-05T00:00:00Z"), Params.dayStart(request, "from"));
        assertEquals(
                Instant.parse("2026-12-05T23:59:59.999999999Z"), Params.dayEnd(request, "from"));
        assertThrows(ValidationException.class, () -> Params.intOrDefault(request, "page", 0));
    }

    @Test
    void offersOnlyAllowedStatusChanges() {
        Incident incident = new Incident();
        incident.setStatus(IncidentStatus.IN_PROGRESS);
        incident.setSeverity(Severity.CRITICAL);

        assertEquals(
                List.of(IncidentStatus.UNDER_REVIEW),
                IncidentServlet.nextStatuses(incident, TestData.user(RoleName.ADMIN, 1L)));
        assertEquals(
                List.of(),
                IncidentServlet.nextStatuses(incident, TestData.user(RoleName.ANALYST, 2L)));

        incident.setSeverity(Severity.MEDIUM);
        assertEquals(
                List.of(IncidentStatus.RESOLVED),
                IncidentServlet.nextStatuses(incident, TestData.user(RoleName.ANALYST, 2L)));
    }

    @Test
    void formatsValuesForViews() {
        assertEquals(
                "2026-12-05 10:15:30 UTC",
                ViewFunctions.datetime(Instant.parse("2026-12-05T10:15:30Z")));
        assertEquals("", ViewFunctions.datetime(null));
        assertEquals("in-progress", ViewFunctions.css(IncidentStatus.IN_PROGRESS));
    }
}
