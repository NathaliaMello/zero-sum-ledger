package com.mello.nathalia.zerosum.ledger.domain.transaction;

import com.mello.nathalia.zerosum.ledger.domain.account.AccountId;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

class InMemoryTransactionRepository implements TransactionRepository {

    private final List<Transaction> transactions = new ArrayList<>();

    @Override
    public void save(Transaction transaction) {
        transactions.add(transaction);
    }

    @Override
    public Optional<Transaction> findById(TransactionId id) {
        return transactions.stream()
                .filter(transaction -> transaction.getId().equals(id))
                .findFirst();
    }

    @Override
    public boolean hasReversalOf(TransactionId id) {
        return transactions.stream()
                .anyMatch(transaction -> transaction.getReversalOf()
                        .filter(id::equals)
                        .isPresent());
    }

    @Override
    public List<Entry> entriesOf(AccountId accountId) {
        return transactions.stream()
                .flatMap(transaction -> transaction.getEntries().stream())
                .filter(entry -> entry.accountId().equals(accountId))
                .toList();
    }
}
