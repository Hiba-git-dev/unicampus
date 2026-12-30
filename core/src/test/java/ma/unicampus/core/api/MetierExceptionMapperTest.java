package ma.unicampus.core.api;

import ma.unicampus.core.service.MetierException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MetierExceptionMapperTest {

    private final MetierExceptionMapper mapper = new MetierExceptionMapper();

    @Test
    void mappeTousLesCodesMetier() {
        assertEquals(400, mapper.toResponse(new MetierException(MetierException.ErrorCode.BAD_REQUEST, "err")).getStatus());
        assertEquals(404, mapper.toResponse(new MetierException(MetierException.ErrorCode.NOT_FOUND, "err")).getStatus());
        assertEquals(409, mapper.toResponse(new MetierException(MetierException.ErrorCode.CONFLICT, "err")).getStatus());
        assertEquals(413, mapper.toResponse(new MetierException(MetierException.ErrorCode.PAYLOAD_TOO_LARGE, "err")).getStatus());
        assertEquals(415, mapper.toResponse(new MetierException(MetierException.ErrorCode.UNSUPPORTED_MEDIA_TYPE, "err")).getStatus());
    }
}
