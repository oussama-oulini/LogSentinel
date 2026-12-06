package ma.emsi.logsentinel.web;

/** Names of the session and request attributes shared by filters, servlets and views. */
public final class WebAttributes {
    /** Session: id of the signed-in user (the account is re-read on every request). */
    public static final String USER_ID = "userId";

    /** Session: anti-CSRF token; also copied to a request attribute for the forms. */
    public static final String CSRF_TOKEN = "csrfToken";

    /** Session: message to show once after a redirect. */
    public static final String FLASH = "flash";

    /** Request: the signed-in {@code AppUser}. */
    public static final String CURRENT_USER = "currentUser";

    /** Request: message of the error page. */
    public static final String ERROR_MESSAGE = "errorMessage";

    /** Form field that carries the anti-CSRF token. */
    public static final String CSRF_PARAMETER = "_csrf";

    private WebAttributes() {}
}
