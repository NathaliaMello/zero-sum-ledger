package com.mello.nathalia.zerosum.ledger.domain.transaction;

import com.mello.nathalia.zerosum.ledger.domain.account.AccountId;

import java.util.List;
import java.util.Optional;

public interface TransactionRepository {
    List<Entry> entriesOf(AccountId accountId);
    void save(Transaction transaction);
    Optional<Transaction> findById(TransactionId id);
    boolean hasReversalOf(TransactionId id);
}
