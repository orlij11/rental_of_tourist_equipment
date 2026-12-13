package ru.vsu.cs.web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@WebFilter("/*")
public final class SecurityFilter implements Filter {
    private static final String STAFF = StaffAccounts.Staff.class.getName();
    private static final String TOKEN = "csrfToken";
    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest http = (HttpServletRequest) request;
        HttpServletResponse output = (HttpServletResponse) response;
        String path = http.getServletPath();
        addResponseHeaders(output);
        if (path.startsWith("/assets/") || path.startsWith("/health/")) {
            chain.doFilter(request, response);
            return;
        }

        output.setHeader("Cache-Control", "no-store");
        HttpSession session = http.getSession(false);
        StaffAccounts.Staff staff = staff(session);
        if (staff != null) {
            request.setAttribute("staffName", staff.name());
            request.setAttribute("admin", staff.admin());
            request.setAttribute(TOKEN, session.getAttribute(TOKEN));
        }
        boolean login = path.equals("/login");
        if (!login && staff == null) {
            WebResponses.seeOther(http, output, "/login");
            return;
        }
        if (path.startsWith("/admin/") && !staff.admin()) {
            WebResponses.error(http, output, 403, "Этот раздел доступен администратору.");
            return;
        }
        if (!"GET".equals(http.getMethod()) && !"HEAD".equals(http.getMethod())
                && !validToken(session, http.getParameter(TOKEN))) {
            WebResponses.error(http, output, 403, "Срок действия формы истёк. Откройте страницу заново.");
            return;
        }
        chain.doFilter(request, response);
    }

    static boolean secureDeployment() {
        return Boolean.parseBoolean(System.getenv("RENTAL_SECURE"));
    }

    static StaffAccounts.Staff staff(HttpServletRequest request) {
        return staff(request.getSession(false));
    }

    static void startSession(HttpServletRequest request, StaffAccounts.Staff staff) {
        HttpSession session = request.getSession();
        request.changeSessionId();
        session.setAttribute(STAFF, staff);
        session.removeAttribute(TOKEN);
        showToken(request);
    }

    static void showToken(HttpServletRequest request) {
        HttpSession session = request.getSession();
        synchronized (session) {
            if (session.getAttribute(TOKEN) == null) {
                byte[] token = new byte[32];
                RANDOM.nextBytes(token);
                session.setAttribute(TOKEN, Base64.getUrlEncoder().withoutPadding().encodeToString(token));
            }
            request.setAttribute(TOKEN, session.getAttribute(TOKEN));
        }
    }

    private static StaffAccounts.Staff staff(HttpSession session) {
        return session == null ? null : (StaffAccounts.Staff) session.getAttribute(STAFF);
    }

    private static boolean validToken(HttpSession session, String token) {
        String expected = session == null ? null : (String) session.getAttribute(TOKEN);
        return expected != null && token != null && expected.length() == token.length()
                && MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8));
    }

    private static void addResponseHeaders(HttpServletResponse response) {
        response.setHeader("Content-Security-Policy",
                "default-src 'none'; style-src 'self'; img-src 'self'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Referrer-Policy", "no-referrer");
        if (secureDeployment()) {
            response.setHeader("Strict-Transport-Security", "max-age=31536000");
        }
    }
}
