package ma.unicampus.core.security;

@jakarta.ejb.ApplicationException(rollback = true)
public class Refus extends RuntimeException {
    public Refus() { super("Accès refusé."); }

    public static void exiger(boolean autorise) {
        if (!autorise) throw new Refus();
    }
}
