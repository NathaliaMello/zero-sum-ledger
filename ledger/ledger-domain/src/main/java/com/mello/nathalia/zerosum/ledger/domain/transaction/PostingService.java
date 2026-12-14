package com.mello.nathalia.zerosum.ledger.domain.transaction;

import com.mello.nathalia.zerosum.ledger.domain.account.AccountRepository;
import com.mello.nathalia.zerosum.ledger.domain.account.enums.AccountStatus;

import java.util.ArrayList;
import java.util.Objects;

public final class PostingService {

    private final AccountRepository accounts;
    private final TransactionRepository transactions;

    public PostingService(AccountRepository accounts, TransactionRepository transactions) {
        this.accounts = Objects.requireNonNull(accounts, "Account repository is required");
        this.transactions = Objects.requireNonNull(transactions, "Transaction repository is required");
    }

    public void post(Transaction transaction) {
        Objects.requireNonNull(transaction, "Transaction is required");
        transaction.getReversalOf().ifPresent(originalId -> {
            if (transactions.findById(originalId).isEmpty()) {
                throw new IllegalArgumentException("Original transaction not found: " + originalId.value());
            }
            if (transactions.hasReversalOf(originalId)) {
                throw new IllegalStateException("Transaction already reversed: " + originalId.value());
            }
        });
        for (Entry entry : transaction.getEntries()) {
            var account = accounts.findById(entry.accountId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Account not found: " + entry.accountId()));
            if (!account.getAccountStatus().equals(AccountStatus.OPEN)) {
                throw new IllegalStateException("Only opened accounts can post transactions. This account is currently "
                        + account.getAccountStatus());
            }
            if (!account.getCurrencyCode().equals(entry.amount().currencyCode())) {
                throw new IllegalArgumentException("Only transactions in the same currency as the account can be posted. This transaction is in "
                        + entry.amount().currencyCode() + " but the account is in " + account.getCurrencyCode());
            }

            var entriesAfterPosting = new ArrayList<>(transactions.entriesOf(account.getId()));
            entriesAfterPosting.addAll(transaction.getEntries());

            var newBalance = BalanceCalculator.balanceOf(account, entriesAfterPosting);
            if (newBalance.add(account.getLimit()).isNegative()) {
                throw new IllegalStateException("Limit exceeded for account "
                        + account.getId().value() + ": balance would be " + newBalance.amount());
            }
        }

        transactions.save(transaction);
    }


}
