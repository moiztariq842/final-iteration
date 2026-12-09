package edu.persianlearningapp.dataaccesslayer;

/**
 * The data layer's own exception.
 *
 * The MySQL DAOs catch every SQLException and throw this instead, so JDBC / SQL types
 * never leave the data layer. The business layer only knows DALException
 * (3-layer rule: each layer hides its technology from the layer above).
 */
public class DALException extends Exception {

    private static final long serialVersionUID = 1L;

    public DALException(String message, Throwable cause) {
        super(message, cause);
    }
}
