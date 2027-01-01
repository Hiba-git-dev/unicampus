package ma.unicampus.library.service;

/** Traduite en HTTP 404. */
public class IntrouvableException extends RuntimeException {

    public IntrouvableException(String message) {
        super(message);
    }
}
