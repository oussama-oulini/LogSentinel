package ma.emsi.logsentinel.web;

import jakarta.servlet.http.HttpServletRequest;

/** Path checks for filters. */
public final class WebPaths {
    private WebPaths() {}

    /**
     * The decoded, normalized path inside the application, e.g. {@code /incidents/3}. Unlike {@code
     * getRequestURI()}, it cannot be fooled by {@code /static/../admin} or encoded characters,
     * because it is what the container used to choose the servlet.
     */
    public static String path(HttpServletRequest request) {
        String servletPath = request.getServletPath();
        String pathInfo = request.getPathInfo();
        return (servletPath == null ? "" : servletPath) + (pathInfo == null ? "" : pathInfo);
    }

    public static boolean isStatic(HttpServletRequest request) {
        String path = path(request);
        return path.startsWith("/static/") || path.startsWith("/webjars/");
    }
}
