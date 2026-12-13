package ru.vsu.cs.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.vsu.cs.service.ClientService;

import java.io.IOException;

@WebServlet("/clients")
public final class ClientsServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        ListPage page = ListPage.from(request);
        String query = ListPage.query(request, "q");
        request.setAttribute("q", query);
        page.show(request, "clients", WebApplicationListener.queries(getServletContext())
                .clients(query, page.limit(), page.offset()));
        WebResponses.render(request, response, "clients");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) {
        clients().addClient(request.getParameter("fullName"), request.getParameter("phone"),
                SecurityFilter.staff(request).name());
        WebResponses.seeOther(request, response, "/clients");
    }

    private ClientService clients() {
        return WebApplicationListener.services(getServletContext()).clients();
    }
}
