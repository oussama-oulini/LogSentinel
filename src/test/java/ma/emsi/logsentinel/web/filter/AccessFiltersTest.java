package ma.emsi.logsentinel.web.filter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.support.TestData;
import ma.emsi.logsentinel.web.WebAttributes;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AccessFiltersTest {
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private FilterChain chain;

    @Test
    void onlyLoginAndStaticFilesArePublic() {
        assertTrue(AuthFilter.isPublic("/login"));
        assertTrue(AuthFilter.isPublic("/static/app.css"));
        assertFalse(AuthFilter.isPublic("/incidents"));
        assertFalse(AuthFilter.isPublic("/login/../admin/users"));
        assertFalse(AuthFilter.isPublic("/"));
    }

    @Test
    void redirectsAnonymousVisitorsToLogin() throws Exception {
        when(request.getContextPath()).thenReturn("/app");
        when(request.getServletPath()).thenReturn("/incidents");
        when(request.getSession(false)).thenReturn(null);

        new AuthFilter().doFilter(request, response, chain);

        verify(response).sendRedirect("/app/login");
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void reservesAdminAreaToAdministrators() throws Exception {
        AdminFilter filter = new AdminFilter();
        when(request.getAttribute(WebAttributes.CURRENT_USER))
                .thenReturn(TestData.user(RoleName.ANALYST, 2L));

        assertThrows(ForbiddenException.class, () -> filter.doFilter(request, response, chain));

        when(request.getAttribute(WebAttributes.CURRENT_USER))
                .thenReturn(TestData.user(RoleName.ADMIN, 1L));
        filter.doFilter(request, response, chain);
        verify(chain).doFilter(request, response);
    }

    @Test
    void setsHardeningHeaders() throws Exception {
        when(request.getServletPath()).thenReturn("/incidents");

        new SecurityHeadersFilter().doFilter(request, response, chain);

        verify(response)
                .setHeader(
                        "Content-Security-Policy", SecurityHeadersFilter.CONTENT_SECURITY_POLICY);
        verify(response).setHeader("X-Frame-Options", "DENY");
        verify(response).setHeader("Cache-Control", "no-store");
    }
}
