package ma.emsi.logsentinel.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.web.WebAttributes;

/**
 * Reserves the {@code /admin/*} area to administrators. The services check permissions again, so
 * this filter is a first barrier, not the only one.
 */
public class AdminFilter extends HttpFilter {

    @Override
    protected void doFilter(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        AppUser user = (AppUser) request.getAttribute(WebAttributes.CURRENT_USER);
        if (user == null || !user.isAdmin()) {
            throw new ForbiddenException("Administrator role is required");
        }
        chain.doFilter(request, response);
    }
}
