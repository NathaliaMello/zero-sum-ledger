package com.mello.nathalia.zerosum.ledger.domain.transaction;

import com.mello.nathalia.zerosum.ledger.domain.account.Account;
import com.mello.nathalia.zerosum.ledger.domain.money.Money;
import com.mello.nathalia.zerosum.ledger.domain.transaction.enuns.EntryType;

import java.util.List;

public final class BalanceCalculator {

    public BalanceCalculator() {
    }

    public static Money balanceOf(Account account, List<Entry> entries) {
        var debits = sumOf(account, entries, EntryType.DEBIT);
        var credits = sumOf(account, entries, EntryType.CREDIT);

        return switch (account.getAccountType()) {
            case ASSET -> debits.subtract(credits);
            case LIABILITY -> credits.subtract(debits);
        };
    }


    private static Money sumOf(Account account, List<Entry> entries, EntryType type) {
        return entries.stream()
                .filter(entry -> entry.accountId().equals(account.getId()))
                .filter(entry -> entry.type() == type)
                .map(Entry::amount)
                .reduce(Money.of("0", account.getCurrencyCode()), Money::add);
    }

}
