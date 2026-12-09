package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dataaccesslayer.DALException;

/**
 * The ONE exception type the business layer throws to the presentation layer.
 *
 * - getMessage() : bilingual (Urdu + English) text that can be shown to the administrator.
 * - getField()   : which input was wrong, e.g. "title", "persianWord" (NFR-US-06).
 *                  It is "database" for storage failures.
 */
public class BusinessException extends Exception {

    private static final long serialVersionUID = 1L;

    private final String field;

    public BusinessException(String field, String message) {
        super(message);
        this.field = field;
    }

    public BusinessException(String field, String message, Throwable cause) {
        super(message, cause);
        this.field = field;
    }

    public String getField() {
        return field;
    }

    /** Wraps a database error into a friendly message so SQL details never reach the screen. */
    public static BusinessException databaseError(String whatFailed, DALException cause) {
        return new BusinessException("database",
                "ڈیٹا بیس میں خرابی پیش آئی۔ براہ کرم ڈیٹا بیس کنکشن چیک کریں۔\n"
                + "(Database error while " + whatFailed + ". Please check the database connection.)",
                cause);
    }
}
