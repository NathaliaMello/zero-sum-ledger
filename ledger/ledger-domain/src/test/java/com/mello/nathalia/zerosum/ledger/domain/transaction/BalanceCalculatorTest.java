package com.mello.nathalia.zerosum.ledger.domain.transaction;

import com.mello.nathalia.zerosum.ledger.domain.account.Account;
import com.mello.nathalia.zerosum.ledger.domain.account.AccountId;
import com.mello.nathalia.zerosum.ledger.domain.account.enums.AccountType;
import com.mello.nathalia.zerosum.ledger.domain.money.Money;
import com.mello.nathalia.zerosum.ledger.domain.money.enums.CurrencyCode;
import com.mello.nathalia.zerosum.ledger.domain.transaction.enuns.TransactionType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

class BalanceCalculatorTest {

    private static final AccountId CUSTOMER =
            new AccountId(UUID.fromString("00000000-0000-0000-0000-0000000000c1"));
    private static final AccountId CASH =
            new AccountId(UUID.fromString("00000000-0000-0000-0000-0000000000ca"));
    private static final Instant OCCURRED_AT = Instant.parse("2026-12-13T10:00:00Z");

    private static Money brl(String amount) {
        return Money.of(amount, CurrencyCode.BRL);
    }

    private static Account liability(AccountId id) {
        return Account.open(id, "Customer account", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
    }

    private static Account asset(AccountId id) {
        return Account.open(id, "Agency cash", AccountType.ASSET,
                CurrencyCode.BRL, brl("0.00"));
    }

    @Test
    void accountWithNoEntriesHasZeroBalance() {
        assertThat(BalanceCalculator.balanceOf(liability(CUSTOMER), List.of()))
                .isEqualTo(brl("0.00"));
    }

    @Test
    void liabilityBalanceIsCreditsMinusDebits() {
        var entries = List.of(
                Entry.credit(CUSTOMER, brl("100.00")),
                Entry.debit(CUSTOMER, brl("30.00")));

        assertThat(BalanceCalculator.balanceOf(liability(CUSTOMER), entries))
                .isEqualTo(brl("70.00"));
    }

    @Test
    void assetBalanceIsDebitsMinusCredits() {
        var entries = List.of(
                Entry.debit(CASH, brl("100.00")),
                Entry.credit(CASH, brl("30.00")));

        assertThat(BalanceCalculator.balanceOf(asset(CASH), entries))
                .isEqualTo(brl("70.00"));
    }

    @Test
    void liabilityBalanceCanBeNegative() {
        var entries = List.of(
                Entry.credit(CUSTOMER, brl("50.00")),
                Entry.debit(CUSTOMER, brl("80.00")));

        assertThat(BalanceCalculator.balanceOf(liability(CUSTOMER), entries))
                .isEqualTo(brl("-30.00"));
    }

    @Test
    void cashDepositIncreasesBothBalances() {
       var deposit = Transaction.register(
               new TransactionId(UUID.fromString("00000000-0000-0000-0000-000000000101")),
               TransactionType.DEPOSIT, "Cash deposit", OCCURRED_AT,
               List.of(Entry.debit(CASH, brl("100.00")),
                       Entry.credit(CUSTOMER, brl("100.00"))));

       var entries = deposit.getEntries();

       assertThat(BalanceCalculator.balanceOf(asset(CASH), entries))
               .isEqualTo(brl("100.00"));
       assertThat(BalanceCalculator.balanceOf(liability(CUSTOMER), entries))
               .isEqualTo(brl("100.00"));
    }

    @Test
    void entriesOfOtherAccountAreIgnored() {
        var entries = List.of(
                Entry.credit(CUSTOMER, brl("100.00")),
                Entry.debit(CASH, brl("100.00")));

        assertThat(BalanceCalculator.balanceOf(liability(CUSTOMER), entries))
                .isEqualTo(brl("100.00"));
        assertThat(BalanceCalculator.balanceOf(asset(CASH), entries))
                .isEqualTo(brl("100.00"));
    }
}
