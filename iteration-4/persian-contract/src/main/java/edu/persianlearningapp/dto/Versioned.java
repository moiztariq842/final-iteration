package edu.persianlearningapp.dto;

/**
 * Iteration 4 (WP-01, Moiz Tariq): a DTO whose database row has a version number, for OPTIMISTIC LOCKING.
 *
 * Every successful update adds 1 to the row's version. A client sends back the version it loaded;
 * the server saves only when the row still has that version (UPDATE ... WHERE id = ? AND version = ?).
 * When another client changed the row first, 0 rows are updated and the save fails with a clear
 * "changed by someone else" message instead of silently overwriting the other change.
 */
public interface Versioned {

    /** Use instead of a real version when the caller does not want the version to be checked. */
    int ANY_VERSION = -1;

    int getVersion();
}
