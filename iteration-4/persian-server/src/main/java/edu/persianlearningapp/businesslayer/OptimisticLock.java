package edu.persianlearningapp.businesslayer;

import edu.persianlearningapp.dto.Versioned;

/**
 * Iteration 4 (WP-02, Wabil Rehman): the two checks of OPTIMISTIC LOCKING, shared by every BO that updates
 * a versioned row (chapter, glossary entry, question).
 *
 *   1. checkLoadedVersion - the client says which version it loaded. If the row already has another
 *      version, someone else saved first: stop before changing anything.
 *   2. checkSaved         - the DAO updates "WHERE id = ? AND version = ?". If another client saved between
 *      our read and our write, 0 rows change and the DAO returns false: report the conflict.
 * No lock is held while a user is typing, so many clients can work at once; only a real clash fails.
 */
final class OptimisticLock {

    private OptimisticLock() {
    }

    static void checkLoadedVersion(Versioned current, int expectedVersion, String what) throws BusinessException {
        if (expectedVersion != Versioned.ANY_VERSION && current.getVersion() != expectedVersion) {
            throw BusinessException.conflict(what);
        }
    }

    static void checkSaved(boolean updated, String what) throws BusinessException {
        if (!updated) {
            throw BusinessException.conflict(what);
        }
    }
}
