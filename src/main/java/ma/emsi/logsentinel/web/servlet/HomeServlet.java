package ma.emsi.logsentinel.web.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/** The application root; the incident list is the start page until the dashboard exists. */
@WebServlet("")
public class HomeServlet extends AppServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        redirect(request, response, "/incidents");
    }
}
