package ma.emsi.logsentinel.web;

import java.io.Serializable;

/** A one-time message shown on the page after a redirect. */
public record Flash(String kind, String message) implements Serializable {
    public static Flash success(String message) {
        return new Flash("success", message);
    }

    public static Flash error(String message) {
        return new Flash("error", message);
    }

    // JavaBean getters for JSP (Expression Language 5 does not read record accessors).
    public String getKind() {
        return kind;
    }

    public String getMessage() {
        return message;
    }
}
