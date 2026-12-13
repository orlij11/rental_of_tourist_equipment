package ru.vsu.cs.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.vsu.cs.repository.jdbc.JdbcWebQueries;

import java.io.IOException;
import java.time.LocalDate;

@WebServlet("/rentals")
public final class RentalsServlet extends HttpServlet {
    private static final int OPTIONS_LIMIT = 50;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        JdbcWebQueries queries = WebApplicationListener.queries(getServletContext());
        ListPage page = ListPage.from(request);
        LocalDate today = LocalDate.now();
        boolean overdue = "1".equals(request.getParameter("overdue"));
        String clientQuery = ListPage.query(request, "clientQ");
        String equipmentQuery = ListPage.query(request, "equipmentQ");
        var clients = queries.clients(clientQuery, OPTIONS_LIMIT + 1, 0);
        var available = queries.equipment(equipmentQuery, true, OPTIONS_LIMIT + 1, 0);

        page.show(request, "rentals", queries.rentals(overdue, today, page.limit(), page.offset()));
        request.setAttribute("clients", clients.subList(0, Math.min(OPTIONS_LIMIT, clients.size())));
        request.setAttribute("availableEquipment", available.subList(0, Math.min(OPTIONS_LIMIT, available.size())));
        request.setAttribute("moreOptions", clients.size() > OPTIONS_LIMIT || available.size() > OPTIONS_LIMIT);
        request.setAttribute("clientQ", clientQuery);
        request.setAttribute("equipmentQ", equipmentQuery);
        request.setAttribute("overdue", overdue);
        request.setAttribute("today", today);
        WebResponses.render(request, response, "rentals");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) {
        long clientId = FormValues.positiveId(request.getParameter("clientId"), "Выберите клиента");
        long equipmentId = FormValues.positiveId(request.getParameter("equipmentId"), "Выберите снаряжение");
        LocalDate issueDate = FormValues.date(request.getParameter("issueDate"), "Укажите дату выдачи");
        LocalDate plannedReturnDate = FormValues.date(
                request.getParameter("plannedReturnDate"), "Укажите плановую дату возврата");

        WebApplicationListener.services(getServletContext()).rentals()
                .createRental(clientId, equipmentId, issueDate, plannedReturnDate, SecurityFilter.staff(request).name());
        WebResponses.seeOther(request, response, "/rentals");
    }
}
