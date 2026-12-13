package ru.vsu.cs.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.vsu.cs.service.EquipmentService;

import java.io.IOException;

@WebServlet("/equipment")
public final class EquipmentServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        ListPage page = ListPage.from(request);
        String query = ListPage.query(request, "q");
        request.setAttribute("q", query);
        page.show(request, "equipment", WebApplicationListener.queries(getServletContext())
                .equipment(query, false, page.limit(), page.offset()));
        WebResponses.render(request, response, "equipment");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) {
        equipment().addEquipment(request.getParameter("name"), request.getParameter("inventoryNumber"),
                SecurityFilter.staff(request).name());
        WebResponses.seeOther(request, response, "/equipment");
    }

    private EquipmentService equipment() {
        return WebApplicationListener.services(getServletContext()).equipment();
    }
}
