package ma.emsi.logsentinel.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import ma.emsi.logsentinel.exception.AppException;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.exception.NotFoundException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.web.WebAttributes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Turns exceptions into HTTP errors rendered by the error page (see {@code web.xml}). Application
 * exceptions carry a message meant for the user; anything else is logged with its stack trace and
 * shown only as a generic message, so no internal detail reaches the browser.
 */
public class ErrorHandlingFilter extends HttpFilter {
    private static final Logger LOG = LoggerFactory.getLogger(ErrorHandlingFilter.class);
    static final String GENERIC_MESSAGE = "An unexpected error occurred. Please try again later.";

    @Override
    protected void doFilter(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException exception) {
            AppException appException = findAppException(exception);
            int status = statusFor(appException);
            String message =
                    appException == null || status == 500
                            ? GENERIC_MESSAGE
                            : appException.getMessage();
            if (status == 500) {
                LOG.error(
                        "Request {} {} failed",
                        request.getMethod(),
                        request.getRequestURI(),
                        exception);
            }
            if (response.isCommitted()) {
                throw exception;
            }
            request.setAttribute(WebAttributes.ERROR_MESSAGE, message);
            response.sendError(status, message);
        }
    }

    static int statusFor(AppException exception) {
        if (exception instanceof NotFoundException) {
            return HttpServletResponse.SC_NOT_FOUND;
        }
        if (exception instanceof ForbiddenException) {
            return HttpServletResponse.SC_FORBIDDEN;
        }
        if (exception instanceof ValidationException) {
            return HttpServletResponse.SC_BAD_REQUEST;
        }
        if (exception instanceof BusinessRuleException) {
            return HttpServletResponse.SC_CONFLICT;
        }
        return HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
    }

    /** Servlet and JSP layers wrap exceptions; look through the causes. */
    static AppException findAppException(Throwable throwable) {
        for (Throwable current = throwable; current != null; current = current.getCause()) {
            if (current instanceof AppException appException) {
                return appException;
            }
            if (current.getCause() == current) {
                break;
            }
        }
        return null;
    }
}
