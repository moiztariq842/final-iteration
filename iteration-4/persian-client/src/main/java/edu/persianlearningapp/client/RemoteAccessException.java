package edu.persianlearningapp.client;

/**
 * Iteration 4 (WP-03, Haroon Noor): a TRANSPORT failure - the server could not be reached or did not answer
 * (server stopped, network cable out, firewall, timeout, server restarted, ...).
 *
 * As in the slides, the client adapter turns every checked java.rmi.RemoteException into this UNCHECKED
 * exception, so the local IBusinessFacade signatures stay unchanged and no screen imports java.rmi.
 * It is deliberately NOT a BusinessException: "your input is wrong" and "we could not talk to the server"
 * need different reactions (fix the input vs. reconnect and try again).
 *
 * For a change (save, delete, ...) the OUTCOME IS UNKNOWN: the request may have reached the server before
 * the connection broke. That is why the client never repeats it by itself.
 */
public class RemoteAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String operation;
    private boolean reported;

    public RemoteAccessException(String operation, Throwable cause) {
        super("The server could not be reached during '" + operation + "': "
                + (cause == null ? "no reply" : cause.getClass().getSimpleName()
                + (cause.getMessage() == null ? "" : " - " + firstLine(cause.getMessage()))), cause);
        this.operation = operation;
    }

    /** The business operation that was being called, e.g. "renameChapter". */
    public String getOperation() {
        return operation;
    }

    /** True once the user has already been told (so it is not shown twice). */
    public boolean isReported() {
        return reported;
    }

    public void markReported() {
        this.reported = true;
    }

    private static String firstLine(String text) {
        int end = text.indexOf('\n');
        return end < 0 ? text : text.substring(0, end);
    }
}
