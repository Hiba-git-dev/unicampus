package ma.unicampus.core.api;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import ma.unicampus.core.service.MetierException;

@Provider
public class MetierExceptionMapper implements ExceptionMapper<MetierException> {

    @Override
    public Response toResponse(MetierException exception) {
        int status = switch (exception.getErrorCode()) {
            case BAD_REQUEST -> Response.Status.BAD_REQUEST.getStatusCode();
            case NOT_FOUND -> Response.Status.NOT_FOUND.getStatusCode();
            case CONFLICT -> Response.Status.CONFLICT.getStatusCode();
            case PAYLOAD_TOO_LARGE -> 413;
            case UNSUPPORTED_MEDIA_TYPE -> Response.Status.UNSUPPORTED_MEDIA_TYPE.getStatusCode();
        };

        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new EtudiantServiceExceptionMapper.ErreurResponse(exception.getMessage()))
                .build();
    }
}
