package ma.emsi.logsentinel.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Optional;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.web.AppServices;
import ma.emsi.logsentinel.web.WebAttributes;
import ma.emsi.logsentinel.web.WebPaths;

/**
 * Lets only signed-in, active users past, except for the login page and static files. The account
 * is re-read on every request, so disabling a user or changing their role takes effect immediately,
 * even on open sessions.
 */
public class AuthFilter extends HttpFilter {

    @Override
    protected void doFilter(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (isPublic(WebPaths.path(request))) {
            chain.doFilter(request, response);
            return;
        }
        Optional<AppUser> user = signedInUser(request);
        if (user.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.setAttribute(WebAttributes.CURRENT_USER, user.get());
        chain.doFilter(request, response);
    }

    static boolean isPublic(String path) {
        return path.equals("/login") || path.startsWith("/static/") || path.equals("/favicon.ico");
    }

    private Optional<AppUser> signedInUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute(WebAttributes.USER_ID) instanceof Long id)) {
            return Optional.empty();
        }
        Optional<AppUser> user =
                AppServices.from(getServletContext())
                        .users()
                        .findById(id)
                        .filter(AppUser::isActive);
        if (user.isEmpty()) {
            // Deleted or disabled since sign-in.
            session.invalidate();
        }
        return user;
    }
}
