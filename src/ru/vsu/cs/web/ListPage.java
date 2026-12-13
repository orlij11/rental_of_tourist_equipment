package ru.vsu.cs.web;

import jakarta.servlet.http.HttpServletRequest;
import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.exception.ErrorCode;

import java.util.List;

record ListPage(int number) {
    private static final int PAGE_SIZE = 25;

    static ListPage from(HttpServletRequest request) {
        String page = request.getParameter("page");
        long number = page == null ? 1 : FormValues.positiveId(page, "Укажите номер страницы");
        if (number > Integer.MAX_VALUE / PAGE_SIZE) {
            throw new AppException(ErrorCode.VALIDATION, "Слишком большой номер страницы");
        }
        return new ListPage((int) number);
    }

    static String query(HttpServletRequest request, String parameter) {
        String value = request.getParameter(parameter);
        if (value == null) {
            return "";
        }
        value = value.strip();
        if (value.length() > 100) {
            throw new AppException(ErrorCode.VALIDATION, "Поисковый запрос слишком длинный");
        }
        return value;
    }

    int offset() {
        return (number - 1) * PAGE_SIZE;
    }

    int limit() {
        return PAGE_SIZE + 1;
    }

    <T> void show(HttpServletRequest request, String attribute, List<T> rows) {
        request.setAttribute("page", number);
        request.setAttribute("hasNextPage", rows.size() > PAGE_SIZE);
        request.setAttribute(attribute, rows.subList(0, Math.min(PAGE_SIZE, rows.size())));
    }
}
