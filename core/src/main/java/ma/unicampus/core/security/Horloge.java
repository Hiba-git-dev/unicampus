package ma.unicampus.core.security;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import java.time.Clock;
import java.time.ZoneId;

@ApplicationScoped
public class Horloge {
    @Produces
    public Clock campus() {
        return Clock.system(ZoneId.of("Africa/Casablanca"));
    }
}
