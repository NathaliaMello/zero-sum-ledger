package com.mello.nathalia.zerosum.ledger.domain.transaction;

import com.mello.nathalia.zerosum.ledger.domain.account.AccountId;

import java.util.List;

public interface TransactionRepository {
    List<Entry> entriesOf(AccountId accountId);
    void save(Transaction transaction);
}
