package ma.emsi.logsentinel.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Set;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.web.WebAttributes;
import ma.emsi.logsentinel.web.WebPaths;

/**
 * Synchronizer-token protection against cross-site request forgery. Every session gets a random
 * token that each form posts back in the {@code _csrf} field; a state-changing request without the
 * right token is refused with HTTP 403.
 */
public class CsrfFilter extends HttpFilter {
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    protected void doFilter(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (SAFE_METHODS.contains(request.getMethod())) {
            if (WebPaths.isStatic(request)) {
                chain.doFilter(request, response);
                return;
            }
            HttpSession session = request.getSession();
            request.setAttribute(WebAttributes.CSRF_TOKEN, tokenOf(session));
            chain.doFilter(request, response);
            return;
        }
        HttpSession session = request.getSession(false);
        String expected =
                session == null ? null : (String) session.getAttribute(WebAttributes.CSRF_TOKEN);
        String actual = request.getParameter(WebAttributes.CSRF_PARAMETER);
        if (actual == null) {
            actual = request.getHeader("X-CSRF-Token");
        }
        if (!matches(expected, actual)) {
            throw new ForbiddenException(
                    "Your session expired or the form is outdated. Reload the page and try again.");
        }
        request.setAttribute(WebAttributes.CSRF_TOKEN, expected);
        chain.doFilter(request, response);
    }

    /** The token of the session, created on first use. */
    public static String tokenOf(HttpSession session) {
        String token = (String) session.getAttribute(WebAttributes.CSRF_TOKEN);
        if (token == null) {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            session.setAttribute(WebAttributes.CSRF_TOKEN, token);
        }
        return token;
    }

    static boolean matches(String expected, String actual) {
        return expected != null
                && actual != null
                && MessageDigest.isEqual(
                        expected.getBytes(StandardCharsets.UTF_8),
                        actual.getBytes(StandardCharsets.UTF_8));
    }
}
