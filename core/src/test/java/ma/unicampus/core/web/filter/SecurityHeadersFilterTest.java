package ma.unicampus.core.web.filter;

import ma.unicampus.core.web.FakeHttp;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityHeadersFilterTest {

    @Test
    void poseLesEnTetesDeSecuriteS12() throws Exception {
        FakeHttp.Request request = new FakeHttp.Request();
        FakeHttp.Response response = new FakeHttp.Response();
        FakeHttp.Chain chain = new FakeHttp.Chain();

        new SecurityHeadersFilter().doFilter(request.proxy, response.proxy, chain.proxy);

        String csp = response.headers.get("Content-Security-Policy");
        assertTrue(csp.contains("default-src 'self'"));
        assertTrue(csp.contains("frame-ancestors 'none'"));
        assertEquals("nosniff", response.headers.get("X-Content-Type-Options"));
        assertEquals("DENY", response.headers.get("X-Frame-Options"));
        assertTrue(response.headers.get("Strict-Transport-Security").contains("max-age="));
        assertTrue(chain.called);
    }
}
