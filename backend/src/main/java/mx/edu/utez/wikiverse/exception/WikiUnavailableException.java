package mx.edu.utez.wikiverse.exception;

/** La wiki no respondió, respondió con error o la página no existe. */
public class WikiUnavailableException extends RuntimeException {

    private final boolean notFound;

    public WikiUnavailableException(String message, boolean notFound) {
        super(message);
        this.notFound = notFound;
    }

    public WikiUnavailableException(String message, Throwable cause) {
        super(message, cause);
        this.notFound = false;
    }

    public boolean isNotFound() {
        return notFound;
    }
}
