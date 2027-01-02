package ma.unicampus.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class Gateway {
    public static void main(String[] args) {
        SpringApplication.run(Gateway.class, args);
    }

    @Bean
    RouteLocator routes(RouteLocatorBuilder routes) {
        var builder = routes.routes();
        for (String service : new String[]{"library", "internship", "tuition", "notification"}) {
            builder.route(service, r -> r.path("/" + service + "/api/v1/**")
                    .filters(f -> f.stripPrefix(1).removeRequestHeader("Cookie"))
                    .uri("lb://" + service + "-service"));
        }
        return builder
                .route("rest", r -> r.path("/core/api/**")
                        .filters(f -> f.removeRequestHeader("Cookie")).uri("http://core:8080"))
                .route("ws", r -> r.path("/core/ws/**")
                        .and().header("Origin", "https://localhost:8443")
                        .filters(f -> f.tokenRelay()).uri("ws://core:8080"))
                .route("web", r -> r.path("/core", "/core/**")
                        .and().not(p -> p.path("/core/ws/**", "/core/api/**", "/core/interne/**"))
                        .filters(f -> f.tokenRelay().preserveHostHeader()).uri("http://core:8080"))
                .build();
    }
}
