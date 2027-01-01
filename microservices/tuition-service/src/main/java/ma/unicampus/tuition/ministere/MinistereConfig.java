package ma.unicampus.tuition.ministere;

import org.apache.cxf.frontend.ClientProxy;
import org.apache.cxf.jaxws.JaxWsProxyFactoryBean;
import org.apache.cxf.transport.http.HTTPConduit;
import org.apache.cxf.transports.http.configuration.HTTPClientPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinistereConfig {

    /** Client JAX-WS. Aucun appel réseau ici : le Ministère peut être arrêté au démarrage. */
    @Bean
    BourseService bourseService(@Value("${unicampus.ministere.url}") String url) {
        JaxWsProxyFactoryBean fabrique = new JaxWsProxyFactoryBean();
        fabrique.setServiceClass(BourseService.class);
        fabrique.setAddress(url);
        BourseService client = fabrique.create(BourseService.class);

        HTTPClientPolicy delais = new HTTPClientPolicy();
        delais.setConnectionTimeout(2000);
        delais.setReceiveTimeout(3000);
        ((HTTPConduit) ClientProxy.getClient(client).getConduit()).setClient(delais);
        return client;
    }
}
