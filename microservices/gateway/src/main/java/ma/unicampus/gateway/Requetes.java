package ma.unicampus.gateway;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/** Fenêtre glissante par sujet JWT, sur l'instance unique de la démo. */
@Component
public class Requetes implements GlobalFilter, Ordered {
    private static final Logger LOG = LoggerFactory.getLogger(Requetes.class);
    private static final String HEADER = "X-Correlation-Id";
    private static final int LIMITE = 100;
    private static final long MINUTE = Duration.ofMinutes(1).toMillis();
    private final Map<String, ArrayDeque<Long>> passages = new ConcurrentHashMap<>();
    private final AtomicLong prochainNettoyage = new AtomicLong();

    boolean accepter(String sujet, long maintenant) {
        long prochain = prochainNettoyage.get();
        if (maintenant >= prochain && prochainNettoyage.compareAndSet(prochain, maintenant + MINUTE)) {
            passages.forEach((k, v) -> passages.computeIfPresent(k,
                    (key, file) -> file.getLast() <= maintenant - MINUTE ? null : file));
        }
        boolean[] admis = {false};
        passages.compute(sujet, (key, file) -> {
            if (file == null) file = new ArrayDeque<>();
            while (!file.isEmpty() && file.getFirst() <= maintenant - MINUTE) file.removeFirst();
            if (file.size() < LIMITE) {
                file.addLast(maintenant);
                admis[0] = true;
            }
            return file;
        });
        return admis[0];
    }

    @Override public int getOrder() { return -100; }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        var req = exchange.getRequest();
        String fourni = req.getHeaders().getFirst(HEADER);
        String id = fourni != null && fourni.matches("[A-Za-z0-9-]{1,64}") ? fourni : UUID.randomUUID().toString();
        exchange.getResponse().beforeCommit(() -> {
            exchange.getResponse().getHeaders().set(HEADER, id);
            return Mono.empty();
        });
        if ("/core/deconnexion".equals(req.getPath().value())) {
            // Le WAR a validé le formulaire CSRF avant de rediriger vers Keycloak.
            exchange.getResponse().beforeCommit(() -> exchange.getResponse().getStatusCode() == HttpStatus.SEE_OTHER
                    ? exchange.getSession().flatMap(org.springframework.web.server.WebSession::invalidate)
                    : Mono.empty());
        }
        return exchange.getPrincipal().flatMap(principal -> {
            String sujet = principal.getName();
            if (sujet == null || sujet.isBlank()) {
                exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                exchange.getResponse().getHeaders().set("WWW-Authenticate", "Bearer error=\"invalid_token\"");
                return exchange.getResponse().setComplete();
            }
            if (req.getPath().value().contains("/api/") && !accepter(sujet, System.currentTimeMillis())) {
                exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
                exchange.getResponse().getHeaders().set("Retry-After", "60");
                return exchange.getResponse().setComplete();
            }
            var proxied = req.mutate().headers(h -> {
                h.set(HEADER, id);
                h.remove("Forwarded");
                h.remove("X-Forwarded-For");
                h.remove("X-Forwarded-Host");
                h.remove("X-Forwarded-Port");
                h.remove("X-Forwarded-Proto");
                h.remove("X-Forwarded-Prefix");
                h.remove("X-Real-IP");
                if (req.getRemoteAddress() != null) {
                    h.set("X-Real-IP", req.getRemoteAddress().getAddress().getHostAddress());
                }
            }).build();
            return chain.filter(exchange.mutate().request(proxied).build());
        }).doFinally(signal -> LOG.atInfo().addKeyValue("correlationId", id)
                .log("{} {}", req.getMethod(), exchange.getResponse().getStatusCode()));
    }
}
