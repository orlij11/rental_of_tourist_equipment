package ru.vsu.cs.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.exception.ErrorCode;
import ru.vsu.cs.factory.ApplicationFactory;
import ru.vsu.cs.validation.RecordVersion;

import java.io.IOException;

@WebServlet("/admin/correct")
public final class CorrectionServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String kind = kind(request);
        long id = FormValues.positiveId(request.getParameter("id"), "Укажите номер записи");
        ApplicationFactory.Services services = WebApplicationListener.services(getServletContext());
        String version = switch (kind) {
            case "clients" -> {
                var client = services.clients().getClientById(id);
                request.setAttribute("client", client);
                yield RecordVersion.of(client);
            }
            case "equipment" -> {
                var item = services.equipment().getEquipmentById(id);
                request.setAttribute("item", item);
                yield RecordVersion.of(item);
            }
            case "rentals" -> {
                var rental = services.rentals().getRentalById(id);
                request.setAttribute("rental", rental);
                yield RecordVersion.of(rental);
            }
            default -> throw new IllegalStateException("Неизвестный раздел исправления");
        };
        request.setAttribute("recordVersion", version);
        request.setAttribute("recordId", id);
        request.setAttribute("kind", kind);
        WebResponses.render(request, response, "correction");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) {
        String kind = kind(request);
        long id = FormValues.positiveId(request.getParameter("id"), "Укажите номер записи");
        request.setAttribute("correctionKind", kind);
        request.setAttribute("correctionId", id);
        String version = request.getParameter("recordVersion");
        if (version == null || !version.matches("[0-9a-f]{64}")) {
            throw new AppException(ErrorCode.VALIDATION, "Откройте актуальную форму исправления.");
        }
        String actor = SecurityFilter.staff(request).name();
        ApplicationFactory.Services services = WebApplicationListener.services(getServletContext());
        switch (kind) {
            case "clients" -> services.clients().correctClient(id,
                    request.getParameter("fullName"), request.getParameter("phone"), version, actor);
            case "equipment" -> services.equipment().correctEquipment(id,
                    request.getParameter("name"), request.getParameter("inventoryNumber"), version, actor);
            case "rentals" -> services.rentals().correctPlannedReturn(id, FormValues.date(
                    request.getParameter("plannedReturnDate"), "Укажите плановую дату возврата"), version, actor);
        }
        WebResponses.seeOther(request, response, "/" + kind);
    }

    private String kind(HttpServletRequest request) {
        String kind = request.getParameter("kind");
        if (!"clients".equals(kind) && !"equipment".equals(kind) && !"rentals".equals(kind)) {
            throw new AppException(ErrorCode.NOT_FOUND, "Раздел не найден");
        }
        return kind;
    }
}
