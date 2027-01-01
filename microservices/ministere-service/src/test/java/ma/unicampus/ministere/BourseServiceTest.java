package ma.unicampus.ministere;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BourseServiceTest {

    @Autowired
    private TestRestTemplate http;

    @Test
    void publieLeWsdl() {
        assertThat(http.getForObject("/services/bourses?wsdl", String.class))
                .contains("consulterBourse", "http://ministere.ma/bourses");
    }

    @ParameterizedTest
    @CsvSource({"R130000001,TOTALE", "R130000005,PARTIELLE", "R130000009,AUCUNE"})
    void repondEnSoap(String cne, String attendu) {
        assertThat(appeler(cne)).contains("<statut>" + attendu + "</statut>");
    }

    @Test
    void renvoieUneErreurSoapSansCne() {
        assertThat(appeler("")).contains("Fault");
    }

    private String appeler(String cne) {
        HttpHeaders entetes = new HttpHeaders();
        entetes.setContentType(MediaType.TEXT_XML);
        return http.postForObject("/services/bourses", new HttpEntity<>("""
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                                  xmlns:b="http://ministere.ma/bourses">
                  <soapenv:Body>
                    <b:consulterBourse><cne>%s</cne><annee>2026</annee></b:consulterBourse>
                  </soapenv:Body>
                </soapenv:Envelope>""".formatted(cne), entetes), String.class);
    }
}
