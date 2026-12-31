package ma.unicampus.core.web.filter;

import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.web.FakeHttp;
import ma.unicampus.core.web.support.CsrfTokenManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsrfFilterTest {

    private final CsrfFilter filter = new CsrfFilter();

    private FakeHttp.Request request(String uri, String method) {
        FakeHttp.Request request = new FakeHttp.Request();
        request.requestUri = uri;
        request.method = method;
        return request;
    }

    @Test
    void postSansJetonValideDonne403() throws Exception {
        FakeHttp.Request request = request("/core/etudiants", "POST");
        FakeHttp.Response response = new FakeHttp.Response();
        FakeHttp.Chain chain = new FakeHttp.Chain();

        filter.doFilter(request.proxy, response.proxy, chain.proxy);

        assertEquals(HttpServletResponse.SC_FORBIDDEN, response.error);
        assertFalse(chain.called);
    }

    @Test
    void postAvecJetonValidePasse() throws Exception {
        FakeHttp.Request request = request("/core/etudiants", "POST").withSession();
        request.session.attributes.put(CsrfTokenManager.SESSION_ATTRIBUTE, "jeton");
        request.parameters.put(CsrfTokenManager.FORM_PARAMETER, "jeton");
        FakeHttp.Response response = new FakeHttp.Response();
        FakeHttp.Chain chain = new FakeHttp.Chain();

        filter.doFilter(request.proxy, response.proxy, chain.proxy);

        assertTrue(chain.called);
        assertNull(response.error);
    }

    @Test
    void getExposeLeJetonAuxJsp() throws Exception {
        FakeHttp.Request request = request("/core/accueil", "GET").withSession();
        request.session.attributes.put(CsrfTokenManager.SESSION_ATTRIBUTE, "jeton");
        FakeHttp.Response response = new FakeHttp.Response();
        FakeHttp.Chain chain = new FakeHttp.Chain();

        filter.doFilter(request.proxy, response.proxy, chain.proxy);

        assertEquals("jeton", request.attributes.get(CsrfTokenManager.REQUEST_ATTRIBUTE));
        assertTrue(chain.called);
    }

    @Test
    void apiRestEstExclueDuControleCsrf() throws Exception {
        FakeHttp.Request request = request("/core/api/v1/etudiants", "POST");
        FakeHttp.Response response = new FakeHttp.Response();
        FakeHttp.Chain chain = new FakeHttp.Chain();

        filter.doFilter(request.proxy, response.proxy, chain.proxy);

        assertTrue(chain.called);
        assertNull(response.error);
    }
}
