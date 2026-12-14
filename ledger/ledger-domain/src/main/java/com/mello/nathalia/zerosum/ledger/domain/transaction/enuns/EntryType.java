package com.mello.nathalia.zerosum.ledger.domain.transaction.enuns;

public enum EntryType {
    DEBIT, CREDIT;

    public EntryType opposite() {
        return switch (this) {
            case DEBIT -> CREDIT;
            case CREDIT -> DEBIT;
        };
    }
}
