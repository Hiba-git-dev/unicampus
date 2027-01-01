package ma.unicampus.core.web.filter;

import ma.unicampus.core.web.FakeHttp;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LocaleFilterTest {

    @Test
    void choixEnSessionPrioritaire() {
        FakeHttp.Request request = new FakeHttp.Request().withSession();
        request.session.attributes.put(LocaleFilter.SESSION_ATTRIBUTE, Locale.ENGLISH);
        request.locale = Locale.FRENCH;

        assertEquals(Locale.ENGLISH, LocaleFilter.resolveLocale(request.proxy));
    }

    @Test
    void langueNavigateurSupportee() {
        FakeHttp.Request request = new FakeHttp.Request();
        request.locale = Locale.US;

        assertEquals(Locale.ENGLISH, LocaleFilter.resolveLocale(request.proxy));
    }

    @Test
    void francaisParDefautSiLangueNonSupportee() {
        FakeHttp.Request request = new FakeHttp.Request();
        request.locale = Locale.GERMAN;

        assertEquals(Locale.FRENCH, LocaleFilter.resolveLocale(request.proxy));
    }
}
