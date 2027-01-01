package ma.unicampus.core.web.support;

import ma.unicampus.core.web.FakeHttp;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsrfTokenManagerTest {

    @Test
    void creeUnJetonEtLeConserveEnSession() {
        FakeHttp.Request request = new FakeHttp.Request();

        String token = CsrfTokenManager.token(request.proxy);

        assertFalse(token.isBlank());
        assertEquals(token, request.session.attributes.get(CsrfTokenManager.SESSION_ATTRIBUTE));
    }

    @Test
    void reutiliseLeJetonExistant() {
        FakeHttp.Request request = new FakeHttp.Request().withSession();
        request.session.attributes.put(CsrfTokenManager.SESSION_ATTRIBUTE, "jeton-existant");

        assertEquals("jeton-existant", CsrfTokenManager.token(request.proxy));
    }

    @Test
    void deuxJetonsCreesSontDifferents() {
        String premier = CsrfTokenManager.token(new FakeHttp.Request().proxy);
        String second = CsrfTokenManager.token(new FakeHttp.Request().proxy);

        assertNotEquals(premier, second);
    }

    @Test
    void valideLeBonJetonEtRefuseLesAutres() {
        FakeHttp.Request request = new FakeHttp.Request().withSession();
        request.session.attributes.put(CsrfTokenManager.SESSION_ATTRIBUTE, "bon-jeton");

        request.parameters.put(CsrfTokenManager.FORM_PARAMETER, "bon-jeton");
        assertTrue(CsrfTokenManager.isValid(request.proxy));

        request.parameters.put(CsrfTokenManager.FORM_PARAMETER, "mauvais-jeton");
        assertFalse(CsrfTokenManager.isValid(request.proxy));

        request.parameters.remove(CsrfTokenManager.FORM_PARAMETER);
        assertFalse(CsrfTokenManager.isValid(request.proxy));
    }

    @Test
    void refuseSansSession() {
        assertFalse(CsrfTokenManager.isValid(new FakeHttp.Request().proxy));
    }
}
