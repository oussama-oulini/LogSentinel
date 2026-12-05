package ma.emsi.logsentinel.web.filter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.web.WebAttributes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CsrfFilterTest {
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private HttpSession session;
    @Mock private FilterChain chain;

    private final CsrfFilter filter = new CsrfFilter();

    @Test
    void createsTokenForPagesAndExposesIt() throws Exception {
        when(request.getMethod()).thenReturn("GET");
        when(request.getServletPath()).thenReturn("/incidents");
        when(request.getSession()).thenReturn(session);

        filter.doFilter(request, response, chain);

        verify(session).setAttribute(eq(WebAttributes.CSRF_TOKEN), anyString());
        verify(request).setAttribute(eq(WebAttributes.CSRF_TOKEN), anyString());
        verify(chain).doFilter(request, response);
    }

    @Test
    void refusesPostWithoutToken() throws Exception {
        when(request.getMethod()).thenReturn("POST");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(WebAttributes.CSRF_TOKEN)).thenReturn("expected-token");

        assertThrows(ForbiddenException.class, () -> filter.doFilter(request, response, chain));
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void refusesPostWithWrongTokenOrNoSession() throws Exception {
        when(request.getMethod()).thenReturn("POST");
        when(request.getParameter(WebAttributes.CSRF_PARAMETER)).thenReturn("forged");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(WebAttributes.CSRF_TOKEN)).thenReturn("expected-token");

        assertThrows(ForbiddenException.class, () -> filter.doFilter(request, response, chain));

        when(request.getSession(false)).thenReturn(null);
        assertThrows(ForbiddenException.class, () -> filter.doFilter(request, response, chain));
    }

    @Test
    void acceptsPostWithSessionToken() throws Exception {
        when(request.getMethod()).thenReturn("POST");
        when(request.getParameter(WebAttributes.CSRF_PARAMETER)).thenReturn("expected-token");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(WebAttributes.CSRF_TOKEN)).thenReturn("expected-token");

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
    }

    @Test
    void comparesTokensSafely() {
        assertTrue(CsrfFilter.matches("abc", "abc"));
        assertFalse(CsrfFilter.matches("abc", "abd"));
        assertFalse(CsrfFilter.matches(null, null));
        assertFalse(CsrfFilter.matches("abc", null));
    }
}
