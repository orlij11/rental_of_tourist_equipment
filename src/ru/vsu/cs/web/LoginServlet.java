package ru.vsu.cs.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/login")
public final class LoginServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (SecurityFilter.staff(request) != null) {
            WebResponses.seeOther(request, response, "/rentals");
            return;
        }
        SecurityFilter.showToken(request);
        WebResponses.render(request, response, "login");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        StaffAccounts accounts = (StaffAccounts) getServletContext().getAttribute(StaffAccounts.class.getName());
        StaffAccounts.Staff staff = accounts.authenticate(request.getParameter("username"), request.getParameter("password"));
        if (staff == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            request.setAttribute("loginError", "Не удалось войти. Проверьте логин и пароль и повторите попытку.");
            SecurityFilter.showToken(request);
            WebResponses.render(request, response, "login");
            return;
        }
        SecurityFilter.startSession(request, staff);
        WebResponses.seeOther(request, response, "/rentals");
    }
}
