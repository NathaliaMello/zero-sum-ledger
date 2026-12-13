package com.mello.nathalia.zerosum.ledger.domain.transaction;

import com.mello.nathalia.zerosum.ledger.domain.account.Account;
import com.mello.nathalia.zerosum.ledger.domain.account.AccountId;
import com.mello.nathalia.zerosum.ledger.domain.account.AccountRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

class InMemoryAccountRepository implements AccountRepository {

    private final Map<AccountId, Account> accounts = new HashMap<>();

    void add(Account account) {
        accounts.put(account.getId(), account);
    }

    @Override
    public Optional<Account> findById(AccountId id) {
        return Optional.ofNullable(accounts.get(id));
    }
}
