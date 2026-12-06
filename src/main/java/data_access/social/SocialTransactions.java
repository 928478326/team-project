package data_access.social;

import java.util.function.Function;

/** Runs profile, round and message operations against a consistent database snapshot. */
public interface SocialTransactions {
    /**
     * Runs a group of reads or writes in one transaction.
     * @param <T> result type
     * @param write whether the operation writes records
     * @param operation work to execute on the snapshot
     * @return operation result
     */
    <T> T transact(boolean write, Function<SocialRows, T> operation);

    /**
     * Reads the offer for display. Persistent stores fail immediately on a database lock so
     * the caller can defer display and check the latest consent again.
     * @param operation social data to read
     * @param <T> type of the result
     * @return the result of the read
     */
    default <T> T readForDisplay(Function<SocialRows, T> operation) {
        return transact(false, operation);
    }
}
