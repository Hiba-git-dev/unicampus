package ma.unicampus.core.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SecurityHeadersFilterTest {

    @Test
    void poseLesEnTetesDeSecuriteS12() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        new SecurityHeadersFilter().doFilter(request, response, chain);

        verify(response).setHeader(eq("Content-Security-Policy"), contains("default-src 'self'"));
        verify(response).setHeader(eq("Content-Security-Policy"), contains("frame-ancestors 'none'"));
        verify(response).setHeader("X-Content-Type-Options", "nosniff");
        verify(response).setHeader("X-Frame-Options", "DENY");
        verify(response).setHeader(eq("Strict-Transport-Security"), contains("max-age="));
        verify(chain).doFilter(request, response);
    }
}
