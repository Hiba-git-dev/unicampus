package ma.unicampus.core.api;

import jakarta.ejb.EJBAccessException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import ma.unicampus.core.security.Refus;

@Provider
public class RefusMapper implements ExceptionMapper<Refus> {
    @Override public Response toResponse(Refus erreur) { return Response.status(403).build(); }

    @Provider
    public static class Role implements ExceptionMapper<EJBAccessException> {
        @Override public Response toResponse(EJBAccessException erreur) { return Response.status(403).build(); }
    }
}
