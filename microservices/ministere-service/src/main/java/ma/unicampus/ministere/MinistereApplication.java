package ma.unicampus.ministere;

import jakarta.xml.ws.Endpoint;
import org.apache.cxf.Bus;
import org.apache.cxf.jaxws.EndpointImpl;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** Simulateur du service SOAP « Ministère » (F-23). WSDL : /services/bourses?wsdl */
@SpringBootApplication
public class MinistereApplication {

    public static void main(String[] args) {
        SpringApplication.run(MinistereApplication.class, args);
    }

    @Bean
    Endpoint bourses(Bus bus) {
        EndpointImpl endpoint = new EndpointImpl(bus, new BourseServiceImpl());
        endpoint.publish("/bourses");
        return endpoint;
    }
}
