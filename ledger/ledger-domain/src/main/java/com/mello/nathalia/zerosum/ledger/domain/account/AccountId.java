package com.mello.nathalia.zerosum.ledger.domain.account;

import java.util.Objects;
import java.util.UUID;

public record AccountId(UUID value){
    public AccountId {
        Objects.requireNonNull(value, "Account id value is required");
    }

    public static AccountId generate() {
        return new AccountId(UUID.randomUUID());
    }
}
