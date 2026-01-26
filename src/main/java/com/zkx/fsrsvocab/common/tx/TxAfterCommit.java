package com.zkx.fsrsvocab.common.tx;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Minimal after-commit helper.
 *
 * <p>Rule (Batch 6A): all "write -> broadcast" flows must ensure broadcasts happen
 * <b>after</b> the DB transaction commits.
 *
 * <p>Behavior:
 * <ul>
 *   <li>If transaction synchronization is active, register an {@code afterCommit} callback.</li>
 *   <li>Otherwise (no active tx), run immediately.</li>
 * </ul>
 */
public final class TxAfterCommit {

    private TxAfterCommit() {}

    public static void run(Runnable action) {
        if (action == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            // No surrounding transaction; safe to run now.
            action.run();
        }
    }

    /**
     * Backward-compatible alias.
     *
     * <p>Some call sites historically used {@code runAfterCommit(...)}. Keep this alias to
     * prevent accidental compile breaks. Prefer {@link #run(Runnable)} for new code.
     */
    public static void runAfterCommit(Runnable action) {
        run(action);
    }
}
