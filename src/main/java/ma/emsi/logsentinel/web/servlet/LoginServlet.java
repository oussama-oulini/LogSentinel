package ma.emsi.logsentinel.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import ma.emsi.logsentinel.exception.AppException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.web.Params;
import ma.emsi.logsentinel.web.WebAttributes;
import ma.emsi.logsentinel.web.filter.CsrfFilter;

@WebServlet("/login")
public class LoginServlet extends AppServlet {
    /** The same answer for an unknown user, a wrong password or a disabled account. */
    static final String LOGIN_FAILED = "Invalid username or password";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(WebAttributes.USER_ID) != null) {
            redirect(request, response, "/");
            return;
        }
        render(request, response, "login");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = Params.string(request, "username");
        AppUser user;
        try {
            user = services().auth().login(username, Params.raw(request, "password"));
        } catch (AppException exception) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            request.setAttribute("error", LOGIN_FAILED);
            request.setAttribute("username", username);
            render(request, response, "login");
            return;
        }
        // New session id and new CSRF token, so nothing from before sign-in can be reused.
        request.changeSessionId();
        HttpSession session = request.getSession();
        session.removeAttribute(WebAttributes.CSRF_TOKEN);
        CsrfFilter.tokenOf(session);
        session.setAttribute(WebAttributes.USER_ID, user.getId());
        redirect(request, response, "/");
    }
}
