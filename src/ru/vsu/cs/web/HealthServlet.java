package ru.vsu.cs.web;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet({"/health/live", "/health/ready", "/health/metrics"})
public final class HealthServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/plain;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        if ("/health/metrics".equals(request.getServletPath())) {
            var metrics = (RequestMetrics) getServletContext().getAttribute(RequestMetrics.class.getName());
            response.setContentType("text/plain;version=0.0.4;charset=UTF-8");
            response.getWriter().print(metrics.exposition());
            return;
        }
        if ("/health/live".equals(request.getServletPath()) || databaseReady()) {
            response.getWriter().println("ok");
        } else {
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            response.getWriter().println("unavailable");
        }
    }

    private boolean databaseReady() {
        var source = WebApplicationListener.dataSource(getServletContext());
        try (var connection = source.getConnection();
             var statement = connection.createStatement()) {
            statement.setQueryTimeout(2);
            statement.execute("SELECT 1 FROM audit_log LIMIT 0");
            return true;
        } catch (SQLException exception) {
            return false;
        }
    }
}
