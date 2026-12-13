package ru.vsu.cs.web;

import java.util.concurrent.atomic.LongAdder;

final class RequestMetrics {
    private final LongAdder requests = new LongAdder();
    private final LongAdder clientErrors = new LongAdder();
    private final LongAdder serverErrors = new LongAdder();

    void record(int status) {
        requests.increment();
        if (status >= 500) {
            serverErrors.increment();
        } else if (status >= 400) {
            clientErrors.increment();
        }
    }

    String exposition() {
        return """
                # TYPE rental_http_requests_total counter
                rental_http_requests_total %d
                # TYPE rental_http_client_errors_total counter
                rental_http_client_errors_total %d
                # TYPE rental_http_server_errors_total counter
                rental_http_server_errors_total %d
                """.formatted(requests.sum(), clientErrors.sum(), serverErrors.sum());
    }
}
