package com.mello.nathalia.zerosum.ledger.domain.transaction;

import com.mello.nathalia.zerosum.ledger.domain.account.AccountId;

import java.util.ArrayList;
import java.util.List;

class InMemoryTransactionRepository implements TransactionRepository {

    private final List<Transaction> transactions = new ArrayList<>();

    @Override
    public void save(Transaction transaction) {
        transactions.add(transaction);
    }

    @Override
    public List<Entry> entriesOf(AccountId accountId) {
        return transactions.stream()
                .flatMap(transaction -> transaction.getEntries().stream())
                .filter(entry -> entry.accountId().equals(accountId))
                .toList();
    }
}
