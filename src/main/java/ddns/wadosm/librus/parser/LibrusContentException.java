package ddns.wadosm.librus.parser;

/**
 * Librus returned a page that does not have the expected content.
 */
public class LibrusContentException extends RuntimeException {

    public LibrusContentException(String message) {
        super(message);
    }
}
