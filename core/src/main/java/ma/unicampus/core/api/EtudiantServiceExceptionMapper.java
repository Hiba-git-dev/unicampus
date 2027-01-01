package ma.unicampus.core.api;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import ma.unicampus.core.service.EtudiantService;

@Provider
public class EtudiantServiceExceptionMapper
        implements ExceptionMapper<EtudiantService.EtudiantServiceException> {

    @Override
    public Response toResponse(EtudiantService.EtudiantServiceException exception) {
        Response.Status status = switch (exception.getErrorType()) {
            case NOT_FOUND -> Response.Status.NOT_FOUND;
            case CONFLICT -> Response.Status.CONFLICT;
            case INVALID_FILIERE -> Response.Status.BAD_REQUEST;
        };

        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErreurResponse(exception.getMessage()))
                .build();
    }

    public static class ErreurResponse {
        private String message;

        public ErreurResponse() {
        }

        public ErreurResponse(String message) {
            this.message = message;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
