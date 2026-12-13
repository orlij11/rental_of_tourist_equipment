package ru.vsu.cs.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/admin/audit")
public final class AuditServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        ListPage page = ListPage.from(request);
        page.show(request, "events", WebApplicationListener.queries(getServletContext()).audit(page.limit(), page.offset()));
        WebResponses.render(request, response, "audit");
    }
}
