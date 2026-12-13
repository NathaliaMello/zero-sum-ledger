package com.mello.nathalia.zerosum.ledger.domain.transaction;

import java.util.Objects;
import java.util.UUID;

public record TransactionId(UUID value) {

    public TransactionId {
        Objects.requireNonNull(value, "Transaction Id value is required");
    }

    public static TransactionId generate() {
        return new TransactionId(UUID.randomUUID());
    }
}
