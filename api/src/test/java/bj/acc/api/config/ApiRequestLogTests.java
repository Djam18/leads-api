package bj.acc.api.config;

import jakarta.servlet.ServletException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApiRequestLogTests {
    @Test
    void correlatesDownstreamLogsAndClearsContextOnFailure() {
        var request = new MockHttpServletRequest("GET", "/api/v1/prospects");
        request.addHeader("X-Request-Id", "untrusted-value");
        var response = new MockHttpServletResponse();

        assertThatThrownBy(() -> new ApiRequestLog().doFilter(request, response, (incoming, outgoing) -> {
            String header = response.getHeader("X-Request-Id");
            assertThat(UUID.fromString(header).toString()).isEqualTo(MDC.get("requestId"));
            throw new ServletException("Test failure");
        })).isInstanceOf(ServletException.class).hasMessage("Test failure");

        assertThat(MDC.get("requestId")).isNull();
    }
}
