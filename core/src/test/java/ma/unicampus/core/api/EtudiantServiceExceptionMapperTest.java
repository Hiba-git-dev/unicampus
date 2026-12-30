package ma.unicampus.core.api;

import jakarta.ws.rs.core.Response;
import ma.unicampus.core.service.EtudiantService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class EtudiantServiceExceptionMapperTest {

    private final EtudiantServiceExceptionMapper mapper = new EtudiantServiceExceptionMapper();

    @Test
    void mappeNotFoundVers404() {
        Response response = mapper.toResponse(
                new EtudiantService.EtudiantServiceException(
                        EtudiantService.ErrorType.NOT_FOUND, "Introuvable"
                )
        );
        assertEquals(404, response.getStatus());
        EtudiantServiceExceptionMapper.ErreurResponse body =
                assertInstanceOf(EtudiantServiceExceptionMapper.ErreurResponse.class, response.getEntity());
        assertEquals("Introuvable", body.getMessage());
    }

    @Test
    void mappeConflictVers409() {
        Response response = mapper.toResponse(
                new EtudiantService.EtudiantServiceException(
                        EtudiantService.ErrorType.CONFLICT, "Conflit"
                )
        );
        assertEquals(409, response.getStatus());
    }

    @Test
    void mappeInvalidFiliereVers400() {
        Response response = mapper.toResponse(
                new EtudiantService.EtudiantServiceException(
                        EtudiantService.ErrorType.INVALID_FILIERE, "Filière invalide"
                )
        );
        assertEquals(400, response.getStatus());
    }
}
