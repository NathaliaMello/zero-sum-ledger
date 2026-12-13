package com.mello.nathalia.zerosum.ledger.domain.transaction;

import com.mello.nathalia.zerosum.ledger.domain.account.AccountId;
import com.mello.nathalia.zerosum.ledger.domain.money.Money;
import com.mello.nathalia.zerosum.ledger.domain.money.enums.CurrencyCode;
import com.mello.nathalia.zerosum.ledger.domain.transaction.enuns.EntryType;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class EntryTest {

    private static final AccountId ACCOUNT_A =
            new AccountId(UUID.fromString("00000000-0000-0000-0000-00000000000a"));

    private static Money brl(String amount) {
        return Money.of(amount, CurrencyCode.BRL);
    }

    @Test
    void entryDebitShouldCreateDebitEntry() {
        var entry = Entry.debit(ACCOUNT_A, brl("100.00"));
        assertThat(entry.accountId()).isEqualTo(ACCOUNT_A);
        assertThat(entry.amount()).isEqualTo(brl("100.00"));
        assertThat(entry.type()).isEqualTo(EntryType.DEBIT);
    }

    @Test
    void entryCreditShouldCreateCreditEntry() {
        var entry = Entry.credit(ACCOUNT_A, brl("100.00"));
        assertThat(entry.accountId()).isEqualTo(ACCOUNT_A);
        assertThat(entry.amount()).isEqualTo(brl("100.00"));
        assertThat(entry.type()).isEqualTo(EntryType.CREDIT);
    }

    @Test
    void entryWithNullAccountIdIsRejected() {
        assertThatThrownBy(() -> Entry.credit(null, brl("100.00")))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Entry account id is required");
    }

    @Test
    void entryWithNullTypeIsRejected() {
        assertThatThrownBy(() -> new Entry(ACCOUNT_A, null,  brl("100.00")))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Entry type is required");
    }

    @Test
    void entryWithNullAmountIsRejected() {
        assertThatThrownBy(() -> new Entry(ACCOUNT_A, EntryType.CREDIT, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Entry amount is required");
    }

    @Test
    void entryWithNegativeAmountIsRejected() {
        assertThatThrownBy(() -> Entry.credit(ACCOUNT_A, brl("-100.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Entry amount must be positive: ");
    }

    @Test
    void entryWithZeroAmountIsRejected() {
        assertThatThrownBy(() -> Entry.credit(ACCOUNT_A, brl("0.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Entry amount must be positive: ");
    }

}
