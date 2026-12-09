package edu.persianlearningapp.businesslayer;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * The ONE checked exception type the business layer throws to the presentation layer.
 *
 * - getMessage() : bilingual (Urdu + English) text that can be shown to the user.
 * - getField()   : which input was wrong, e.g. "title", "persianWord" (NFR-US-06).
 *                  It is "database" for storage failures.
 * - getKind()    : Iteration 4 (WP-01) - what sort of failure it is, so the client can tell a wrong
 *                  input (VALIDATION) from a broken rule (BUSINESS), an edit that lost a race with another
 *                  client (CONFLICT) and a server/database fault (SERVER). Network failures are not
 *                  BusinessExceptions at all: the client sees them as RemoteAccessException (transport).
 *
 * Iteration 4: this class is in the shared contract JAR because it crosses the network. It must never
 * carry a server-side cause (an SQLException would expose SQL and would not even exist on the client),
 * so the RMI service sends withoutCause() copies only.
 */
public class BusinessException extends Exception {

    private static final long serialVersionUID = 2L;   // Iteration 4: new field "kind"

    /** Iteration 4: the sort of failure (see the class comment). */
    public enum Kind {
        VALIDATION,
        BUSINESS,
        CONFLICT,
        SERVER
    }

    /** Fields that name a thing that must exist or a step that must be allowed, not a typed input. */
    private static final Set<String> BUSINESS_FIELDS = new HashSet<String>(Arrays.asList(
            "chapter", "component", "content", "entry", "exercise", "question", "structure",
            "submission", "result", "evaluation", "order"));

    private final String field;
    private final Kind kind;

    public BusinessException(String field, String message) {
        this(field, message, kindOf(field), null);
    }

    public BusinessException(String field, String message, Throwable cause) {
        this(field, message, kindOf(field), cause);
    }

    /** Iteration 4: an exception of an explicit kind. */
    public BusinessException(String field, String message, Kind kind, Throwable cause) {
        super(message, cause);
        this.field = field;
        this.kind = kind == null ? kindOf(field) : kind;
    }

    public String getField() {
        return field;
    }

    public Kind getKind() {
        return kind;
    }

    /** Iteration 4: the same field, message and kind but no cause - the only form sent to a client. */
    public BusinessException withoutCause() {
        return new BusinessException(field, getMessage(), kind, null);
    }

    /** Wraps a database error into a friendly message so SQL details never reach the screen. */
    public static BusinessException databaseError(String whatFailed, Exception cause) {
        return new BusinessException("database",
                "ڈیٹا بیس میں خرابی پیش آئی۔ براہ کرم ڈیٹا بیس کنکشن چیک کریں۔\n"
                + "(Database error while " + whatFailed + ". Please check the database connection.)",
                Kind.SERVER, cause);
    }

    /** Iteration 4: an unexpected fault on the server. The details stay in the server log. */
    public static BusinessException serverError(String operation) {
        return new BusinessException("server",
                "سرور یہ کام مکمل نہیں کر سکا۔ براہ کرم دوبارہ کوشش کریں۔\n"
                + "(The server could not complete '" + operation + "'. Please try again.)",
                Kind.SERVER, null);
    }

    /** Iteration 4: optimistic locking - someone else saved the same item first. */
    public static BusinessException conflict(String what) {
        return new BusinessException("conflict",
                "یہ ڈیٹا کسی اور نے ابھی تبدیل کر دیا ہے، اس لیے آپ کی تبدیلی محفوظ نہیں ہوئی۔"
                + " تازہ ترین ڈیٹا لوڈ کر کے دوبارہ کوشش کریں۔\n"
                + "(This " + what + " was changed by someone else after you loaded it. "
                + "Your change was NOT saved. Press Refresh to load the latest version, then try again.)",
                Kind.CONFLICT, null);
    }

    private static Kind kindOf(String field) {
        if ("database".equals(field) || "server".equals(field)) {
            return Kind.SERVER;
        }
        if ("conflict".equals(field)) {
            return Kind.CONFLICT;
        }
        return BUSINESS_FIELDS.contains(field) ? Kind.BUSINESS : Kind.VALIDATION;
    }
}
