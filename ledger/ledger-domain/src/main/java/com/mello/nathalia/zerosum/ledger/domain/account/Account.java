package com.mello.nathalia.zerosum.ledger.domain.account;

import com.mello.nathalia.zerosum.ledger.domain.account.enums.AccountStatus;
import com.mello.nathalia.zerosum.ledger.domain.account.enums.AccountType;
import com.mello.nathalia.zerosum.ledger.domain.money.Money;
import com.mello.nathalia.zerosum.ledger.domain.money.enums.CurrencyCode;
import com.mello.nathalia.zerosum.ledger.domain.transaction.BalanceCalculator;

import java.math.BigDecimal;
import java.util.Objects;

public class Account {

    private final AccountId id;
    private final String description;
    private final AccountType accountType;
    private final CurrencyCode currencyCode;
    private final Money limit;
    private AccountStatus accountStatus;

    public static Account open(AccountId id, String description, AccountType type, CurrencyCode currencyCode, Money limit) {
        return new Account(id, description, type, currencyCode, limit, AccountStatus.OPEN);
    }

    public void block() {
        if (accountStatus != AccountStatus.OPEN) {
            throw new IllegalStateException(
                    "Only an open account can be blocked. Current status: " + accountStatus);
        }
        accountStatus = AccountStatus.BLOCKED;
    }

    public void unblock() {
        if (accountStatus != AccountStatus.BLOCKED) {
            throw new IllegalStateException(
                    "Only a blocked account can be unblocked. Current status: " + accountStatus);
        }
        accountStatus = AccountStatus.OPEN;
    }

    public void close(Money currentBalance) {
        Objects.requireNonNull(currentBalance, "Current balance is required");
        if (accountStatus != AccountStatus.OPEN && accountStatus != AccountStatus.BLOCKED) {
            throw new IllegalStateException(
                    "Only an open or blocked account can be closed. Current status: " + accountStatus);
        }
        if (!currentBalance.isZero()) {
            throw new IllegalStateException(
                    "Only an account with zero balance can be closed. Current balance: "
                            + currentBalance.amount());
        }
        accountStatus = AccountStatus.CLOSED;
    }

    private Account(AccountId id, String description, AccountType accountType, CurrencyCode currencyCode,
                    Money limit, AccountStatus accountStatus) {
        this.id = Objects.requireNonNull(id, "Account id is required");
        this.description = validateDescription(description);
        this.accountType = Objects.requireNonNull(accountType, "Account type is required");
        this.currencyCode = Objects.requireNonNull(currencyCode, "Currency is required");
        this.limit = validateLimit(limit, currencyCode);
        this.accountStatus = validateAccountStatus(accountStatus);
    }

    private static Money validateLimit(Money limit, CurrencyCode currencyCode) {
        Objects.requireNonNull(limit, "Account limit amount is required");
        if (limit.currencyCode() != currencyCode) {
            throw new IllegalArgumentException("Account limit currency must be the same as account currency");
        }

        if (limit.isNegative()) {
            throw new IllegalArgumentException("Account limit must not be negative");
        }
        return limit;
    }

    private static AccountStatus validateAccountStatus(AccountStatus accountStatus) {
        Objects.requireNonNull(accountStatus, "Account status is required");
        return accountStatus;
    }

    private String validateDescription(String description) {
        Objects.requireNonNull(description, "Account description is required");
        if (description.isBlank()) {
            throw new IllegalArgumentException("Account description must not be blank");
        }
        return description;
    }

    public AccountId getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public AccountType getAccountType() {
        return accountType;
    }

    public CurrencyCode getCurrencyCode() {
        return currencyCode;
    }

    public Money getLimit() {
        return limit;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Account account = (Account) o;
        return Objects.equals(id, account.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
