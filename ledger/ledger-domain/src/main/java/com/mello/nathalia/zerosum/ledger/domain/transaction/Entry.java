package com.mello.nathalia.zerosum.ledger.domain.transaction;

import com.mello.nathalia.zerosum.ledger.domain.account.AccountId;
import com.mello.nathalia.zerosum.ledger.domain.money.Money;
import com.mello.nathalia.zerosum.ledger.domain.transaction.enuns.EntryType;

import java.util.Objects;

public record Entry(AccountId accountId, EntryType type, Money amount) {

    public Entry {
        Objects.requireNonNull(accountId, "Entry account id is required");
        Objects.requireNonNull(type, "Entry type is required");
        Objects.requireNonNull(amount, "Entry amount is required");
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("Entry amount must be positive: " + amount);
        }
    }

    public static Entry debit(AccountId accountId, Money amount) {
        return new Entry(accountId, EntryType.DEBIT, amount);
    }

    public static Entry credit(AccountId accountId, Money amount) {
        return new Entry(accountId, EntryType.CREDIT, amount);
    }
}
