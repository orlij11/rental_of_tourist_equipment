package ru.vsu.cs.web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ru.vsu.cs.exception.AppException;

import java.io.IOException;

public final class WebErrorFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        int status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
        try {
            handleRequest(httpRequest, httpResponse, chain);
            status = httpResponse.getStatus();
        } finally {
            if (!httpRequest.getServletPath().startsWith("/health/")) {
                var metrics = (RequestMetrics) request.getServletContext().getAttribute(RequestMetrics.class.getName());
                if (metrics != null) {
                    metrics.record(status);
                }
            }
        }
    }

    private void handleRequest(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        try {
            chain.doFilter(request, response);
        } catch (AppException exception) {
            if (response.isCommitted()) {
                throw exception;
            }
            int status = switch (exception.getCode()) {
                case VALIDATION -> HttpServletResponse.SC_BAD_REQUEST;
                case NOT_FOUND -> HttpServletResponse.SC_NOT_FOUND;
                case BUSINESS_RULE -> HttpServletResponse.SC_CONFLICT;
                case DATABASE -> HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
            };
            if (status == HttpServletResponse.SC_INTERNAL_SERVER_ERROR) {
                request.getServletContext().log("Ошибка при работе с базой данных", exception);
                response.sendError(status);
                return;
            }
            WebResponses.error(request, response, status, exception.getMessage());
        }
    }
}
