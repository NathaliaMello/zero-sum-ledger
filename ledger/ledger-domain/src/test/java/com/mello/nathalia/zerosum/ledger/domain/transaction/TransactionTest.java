package com.mello.nathalia.zerosum.ledger.domain.transaction;

import com.mello.nathalia.zerosum.ledger.domain.account.AccountId;
import com.mello.nathalia.zerosum.ledger.domain.money.Money;
import com.mello.nathalia.zerosum.ledger.domain.money.enums.CurrencyCode;
import com.mello.nathalia.zerosum.ledger.domain.transaction.enuns.TransactionType;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransactionTest {

    private static final AccountId ACCOUNT_A = new AccountId(UUID.fromString("00000000-0000-0000-0000-00000000000a"));
    private static final AccountId ACCOUNT_B = new AccountId(UUID.fromString("00000000-0000-0000-0000-00000000000b"));
    private static final AccountId ACCOUNT_C = new AccountId(UUID.fromString("00000000-0000-0000-0000-00000000000c"));
    private static final TransactionId TRANSACTION_ID = new TransactionId(UUID.fromString("00000000-0000-0000-0000-00000000000d"));
    private static final TransactionId OTHER_TRANSACTION_ID = new TransactionId(UUID.fromString("00000000-0000-0000-0000-00000000000e"));
    private static final Instant OCCURRED_AT = Instant.parse("2026-12-13T10:00:00Z");
    private static final Instant OCCURRED_AT_2 = Instant.parse("2026-12-13T10:00:10Z");

    private static Money brl(String amount) {
        return Money.of(amount, CurrencyCode.BRL);
    }
    private static Money usd(String amount) {
        return Money.of(amount, CurrencyCode.USD);
    }

    @Test
    void registerANewTransaction() {
        var debit = Entry.debit(ACCOUNT_A, brl("100.00"));
        var credit = Entry.credit(ACCOUNT_B, brl("100.00"));

        var transaction = Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to B", OCCURRED_AT, List.of(debit, credit));

        assertThat(transaction.getId()).isEqualTo(TRANSACTION_ID);
        assertThat(transaction.getType()).isEqualTo(TransactionType.TRANSFER);
        assertThat(transaction.getDescription()).isEqualTo("Transfer A to B");
        assertThat(transaction.getOccurredAt()).isEqualTo(OCCURRED_AT);
        assertThat(transaction.getEntries()).containsExactly(debit, credit);
    }

    @Test
    void registersBalancedTransactionWithThreeEntries() {
        var debitA = Entry.debit(ACCOUNT_A, brl("60.00"));
        var debitB = Entry.debit(ACCOUNT_B, brl("40.00"));
        var credit = Entry.credit(ACCOUNT_C, brl("100.00"));

        var transaction = Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A and B to C", OCCURRED_AT, List.of(debitA, debitB, credit));

        assertThat(transaction.getId()).isEqualTo(TRANSACTION_ID);
        assertThat(transaction.getEntries()).containsExactly(debitA, debitB, credit);
    }

    @Test
    void changingTheOriginalListDoesNotAffectTheTransaction() {
        var debit = Entry.debit(ACCOUNT_A, brl("100.00"));
        var credit = Entry.credit(ACCOUNT_B, brl("100.00"));
        var originalList = new ArrayList<>(List.of(debit, credit));

        var transaction = Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to B", OCCURRED_AT, originalList);

        originalList.add(Entry.credit(ACCOUNT_C, brl("50.00")));

        assertThat(transaction.getEntries()).containsExactly(debit, credit);
    }

    @Test
    void transactionsWithSameIdAreEqualEvenWithDifferentData() {
        var debitA = Entry.debit(ACCOUNT_A, brl("60.00"));
        var debitB = Entry.debit(ACCOUNT_B, brl("40.00"));
        var creditC = Entry.credit(ACCOUNT_C, brl("60.00"));
        var creditD = Entry.credit(ACCOUNT_C, brl("40.00"));

        var transaction = Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to C", OCCURRED_AT, List.of(debitA, creditC));
        var sameTransaction = Transaction.register(TRANSACTION_ID, TransactionType.DEPOSIT,
                "Transfer B to C", OCCURRED_AT_2, List.of(debitB, creditD));

        assertThat(transaction).isEqualTo(sameTransaction);
        assertThat(transaction).hasSameHashCodeAs(sameTransaction);
    }

    @Test
    void transactionsWithDifferentIdsAreNotEqualEvenWithSameData() {
        var debitA = Entry.debit(ACCOUNT_A, brl("60.00"));
        var creditC = Entry.credit(ACCOUNT_C, brl("60.00"));

        var transactionA = Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to C", OCCURRED_AT, List.of(debitA, creditC));
        var otherTransaction = Transaction.register(OTHER_TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to C", OCCURRED_AT, List.of(debitA, creditC));

        assertThat(transactionA).isNotEqualTo(otherTransaction);
    }

    @Test
    void transactionWithNullTransactionIdIsRejected() {
        var debit = Entry.debit(ACCOUNT_A, brl("100.00"));
        var credit = Entry.credit(ACCOUNT_B, brl("100.00"));

        assertThatThrownBy(() -> Transaction.register(null, TransactionType.TRANSFER,
                "Transfer A to B", OCCURRED_AT, List.of(debit, credit)))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Transaction id is required");
    }

    @Test
    void transactionWithNullEntryListIsRejected() {
        assertThatThrownBy(() -> Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to B", OCCURRED_AT, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Transaction entries are required");
    }

    @Test
    void unbalancedTransactionIsRejected() {
        var debit = Entry.debit(ACCOUNT_A, brl("100.00"));
        var credit = Entry.credit(ACCOUNT_B, brl("90.00"));

        assertThatThrownBy(() -> Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to B", OCCURRED_AT, List.of(debit, credit)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Transaction entries must have equal debits and credits");
    }


    @Test
    void transactionWithLessThanTwoEntriesIsRejected() {
        var debit = Entry.debit(ACCOUNT_A, brl("100.00"));

        assertThatThrownBy(() -> Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A", OCCURRED_AT, List.of(debit)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Transaction must have at least two entries");
    }

    @Test
    void transactionWithNullTypeIsRejected() {
        var debit = Entry.debit(ACCOUNT_A, brl("100.00"));
        var credit = Entry.credit(ACCOUNT_B, brl("100.00"));

        assertThatThrownBy(() -> Transaction.register(TRANSACTION_ID, null,
                "Transfer A to B", OCCURRED_AT, List.of(debit, credit)))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Transaction type is required");
    }

    @Test
    void transactionWithNullDescriptionIsRejected() {
        var debit = Entry.debit(ACCOUNT_A, brl("100.00"));
        var credit = Entry.credit(ACCOUNT_B, brl("100.00"));

        assertThatThrownBy(() -> Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                null, OCCURRED_AT, List.of(debit, credit)))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Transaction description is required");
    }

    @Test
    void transactionWithBlankDescriptionIsRejected() {
        var debit = Entry.debit(ACCOUNT_A, brl("100.00"));
        var credit = Entry.credit(ACCOUNT_B, brl("100.00"));

        assertThatThrownBy(() -> Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "  ", OCCURRED_AT, List.of(debit, credit)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Transaction description must not be blank");
    }

    @Test
    void transactionWithNullOccurrenceTimeIsRejected() {
        var debit = Entry.debit(ACCOUNT_A, brl("100.00"));
        var credit = Entry.credit(ACCOUNT_B, brl("100.00"));

        assertThatThrownBy(() -> Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to B", null, List.of(debit, credit)))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Transaction occurrence time is required");
    }

    @Test
    void transactionIsImmutable() {
        var classes = new ClassFileImporter().importClasses(Transaction.class);

        fields().that().areDeclaredIn(Transaction.class)
                .should().beFinal()
                .check(classes);

        noMethods().that().areDeclaredIn(Transaction.class)
                .should().haveNameMatching("set.*")
                .check(classes);
    }

    @Test
    void addNewEntryInEntriesAfterTransactionIsRegisteredIsRejected() {
        var debit = Entry.debit(ACCOUNT_A, brl("100.00"));
        var credit = Entry.credit(ACCOUNT_B, brl("100.00"));
        var newCredit = Entry.credit(ACCOUNT_C, brl("100.00"));
        var transaction = Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to B", OCCURRED_AT, List.of(debit, credit));

        assertThatThrownBy(() -> transaction.getEntries().add(newCredit))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void removeEntryInEntriesAfterTransactionIsRegisteredIsRejected() {
        var debit = Entry.debit(ACCOUNT_A, brl("100.00"));
        var credit = Entry.credit(ACCOUNT_B, brl("100.00"));
        var transaction = Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to B", OCCURRED_AT, List.of(debit, credit));

        assertThatThrownBy(() -> transaction.getEntries().remove(credit))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void setNewEntryInEntriesAfterTransactionIsRegisteredIsRejected() {
        var debit = Entry.debit(ACCOUNT_A, brl("100.00"));
        var credit = Entry.credit(ACCOUNT_B, brl("100.00"));
        var transaction = Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to B", OCCURRED_AT, List.of(debit, credit));

        assertThatThrownBy(() -> transaction.getEntries().set(0, credit))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void transactionWithRepeatingAccountEntriesIsRejected() {
        var debitA = Entry.debit(ACCOUNT_A, brl("120.00"));
        var creditC = Entry.credit(ACCOUNT_C, brl("60.00"));
        var creditC2 = Entry.credit(ACCOUNT_C, brl("60.00"));

        assertThatThrownBy(() -> Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to C", OCCURRED_AT, List.of(debitA, creditC, creditC2)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Each account can appear only once in a transaction");
    }

    @Test
    void transactionWithMixedCurrenciesIsRejected() {
        var debitA = Entry.debit(ACCOUNT_A, brl("60.00"));
        var creditC = Entry.credit(ACCOUNT_C, usd("60.00"));

        assertThatThrownBy(() -> Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to C", OCCURRED_AT, List.of(debitA, creditC)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Transaction entries must be in the same currency");

    }

    @Test
    void transactionDebitingAndCreditingTheSameAccountIsRejected() {
        var debit = Entry.debit(ACCOUNT_A, brl("100.00"));
        var credit = Entry.credit(ACCOUNT_A, brl("100.00"));

        assertThatThrownBy(() -> Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to A", OCCURRED_AT, List.of(debit, credit)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Each account can appear only once in a transaction");
    }

    @Test
    void registeringAReversalIsRejected() {
        assertThatThrownBy(() -> Transaction.register(TRANSACTION_ID, TransactionType.REVERSAL,
                "Fake reversal", OCCURRED_AT, List.of(
                        Entry.debit(ACCOUNT_A, brl("100.00")),
                        Entry.credit(ACCOUNT_B, brl("100.00")))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("reversal");
    }

    @Test
    void registeredTransactionHasNoReversalReference() {
        var transaction = transfer();

        assertThat(transaction.getReversalOf()).isEmpty();
    }

    @Test
    void reversingMirrorsTheEntriesAndReferencesTheOriginal() {
        var original = transfer();

        var reversal = original.reverse(OTHER_TRANSACTION_ID, OCCURRED_AT_2);

        assertThat(reversal.getId()).isEqualTo(OTHER_TRANSACTION_ID);
        assertThat(reversal.getType()).isEqualTo(TransactionType.REVERSAL);
        assertThat(reversal.getOccurredAt()).isEqualTo(OCCURRED_AT_2);
        assertThat(reversal.getReversalOf()).contains(TRANSACTION_ID);
        assertThat(reversal.getEntries()).containsExactly(
                Entry.credit(ACCOUNT_A, brl("100.00")),
                Entry.debit(ACCOUNT_B, brl("100.00")));
    }

    @Test
    void reversingAReversalIsRejected() {
        var reversal = transfer().reverse(OTHER_TRANSACTION_ID, OCCURRED_AT_2);

        assertThatThrownBy(() -> reversal.reverse(
                new TransactionId(UUID.fromString("00000000-0000-0000-0000-00000000000f")),
                OCCURRED_AT_2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("A reversal cannot be reversed");
    }

    @Test
    void reversingKeepsTheOriginalUnchanged() {
        var original = transfer();

        original.reverse(OTHER_TRANSACTION_ID, OCCURRED_AT_2);

        assertThat(original.getType()).isEqualTo(TransactionType.TRANSFER);
        assertThat(original.getReversalOf()).isEmpty();
        assertThat(original.getEntries()).containsExactly(
                Entry.debit(ACCOUNT_A, brl("100.00")),
                Entry.credit(ACCOUNT_B, brl("100.00")));
    }

    private static Transaction transfer() {
        return Transaction.register(TRANSACTION_ID, TransactionType.TRANSFER,
                "Transfer A to B", OCCURRED_AT, List.of(
                        Entry.debit(ACCOUNT_A, brl("100.00")),
                        Entry.credit(ACCOUNT_B, brl("100.00"))));
    }
}
