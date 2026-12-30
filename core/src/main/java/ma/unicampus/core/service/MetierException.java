package ma.unicampus.core.service;

import jakarta.ejb.ApplicationException;

@ApplicationException(rollback = true)
public class MetierException extends RuntimeException {

    private final ErrorCode errorCode;

    public MetierException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public enum ErrorCode {
        BAD_REQUEST,
        NOT_FOUND,
        CONFLICT,
        PAYLOAD_TOO_LARGE,
        UNSUPPORTED_MEDIA_TYPE
    }
}
