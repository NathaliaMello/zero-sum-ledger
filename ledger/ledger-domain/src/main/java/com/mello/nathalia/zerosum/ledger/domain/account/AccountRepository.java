package com.mello.nathalia.zerosum.ledger.domain.account;

import java.util.Optional;

public interface AccountRepository {
    Optional<Account> findById(AccountId id);
}
