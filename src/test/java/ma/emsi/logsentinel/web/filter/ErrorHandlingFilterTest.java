package ma.emsi.logsentinel.web.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.emsi.logsentinel.exception.AppException;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.exception.NotFoundException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.web.WebAttributes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ErrorHandlingFilterTest {
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private FilterChain chain;

    private final ErrorHandlingFilter filter = new ErrorHandlingFilter();

    @Test
    void mapsApplicationExceptionsToHttpStatuses() {
        assertEquals(404, ErrorHandlingFilter.statusFor(new NotFoundException("x")));
        assertEquals(403, ErrorHandlingFilter.statusFor(new ForbiddenException("x")));
        assertEquals(400, ErrorHandlingFilter.statusFor(new ValidationException("x")));
        assertEquals(409, ErrorHandlingFilter.statusFor(new BusinessRuleException("x")));
        assertEquals(500, ErrorHandlingFilter.statusFor(new AppException("x")));
        assertEquals(500, ErrorHandlingFilter.statusFor(null));
    }

    @Test
    void findsApplicationExceptionWrappedByTheContainer() {
        NotFoundException cause = new NotFoundException("Incident not found");
        assertSame(
                cause,
                ErrorHandlingFilter.findAppException(
                        new ServletException("jsp", new RuntimeException(cause))));
    }

    @Test
    void sendsNotFoundWithTheExceptionMessage() throws Exception {
        doThrow(new NotFoundException("Incident not found")).when(chain).doFilter(any(), any());

        filter.doFilter(request, response, chain);

        verify(request).setAttribute(WebAttributes.ERROR_MESSAGE, "Incident not found");
        verify(response).sendError(404, "Incident not found");
    }

    @Test
    void hidesDetailsOfUnexpectedErrors() throws Exception {
        when(request.getMethod()).thenReturn("GET");
        when(request.getRequestURI()).thenReturn("/incidents");
        doThrow(new IllegalStateException("SQL state 42P01 at db-host:5432"))
                .when(chain)
                .doFilter(any(), any());

        filter.doFilter(request, response, chain);

        verify(response).sendError(500, ErrorHandlingFilter.GENERIC_MESSAGE);
    }

    @Test
    void rethrowsWhenTheResponseIsAlreadyCommitted() throws Exception {
        when(response.isCommitted()).thenReturn(true);
        doThrow(new NotFoundException("gone")).when(chain).doFilter(any(), any());

        assertThrows(NotFoundException.class, () -> filter.doFilter(request, response, chain));
    }
}
