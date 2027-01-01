package ma.unicampus.commun.erreurs;

/** Traduite en HTTP 409. */
public class ConflitException extends RuntimeException {

    public ConflitException(String message) {
        super(message);
    }
}
