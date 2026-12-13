package ru.vsu.cs.web;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.time.LocalDate;

@WebServlet("/rentals/return")
public final class RentalReturnServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) {
        long id = FormValues.positiveId(request.getParameter("rentalId"), "Укажите номер выдачи");
        LocalDate actualReturnDate = FormValues.date(
                request.getParameter("actualReturnDate"), "Укажите фактическую дату возврата");

        WebApplicationListener.services(getServletContext()).rentals().returnEquipment(id, actualReturnDate, SecurityFilter.staff(request).name());
        WebResponses.seeOther(request, response, "/rentals");
    }
}
