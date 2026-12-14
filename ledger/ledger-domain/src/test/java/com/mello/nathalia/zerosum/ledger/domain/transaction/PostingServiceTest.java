package com.mello.nathalia.zerosum.ledger.domain.transaction;

import com.mello.nathalia.zerosum.ledger.domain.account.Account;
import com.mello.nathalia.zerosum.ledger.domain.account.AccountId;
import com.mello.nathalia.zerosum.ledger.domain.account.enums.AccountType;
import com.mello.nathalia.zerosum.ledger.domain.money.Money;
import com.mello.nathalia.zerosum.ledger.domain.money.enums.CurrencyCode;
import com.mello.nathalia.zerosum.ledger.domain.transaction.enuns.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

class PostingServiceTest {

    private static final AccountId CASH =
            new AccountId(UUID.fromString("00000000-0000-0000-0000-0000000000ca"));
    private static final AccountId CUSTOMER =
            new AccountId(UUID.fromString("00000000-0000-0000-0000-0000000000c1"));
    private static final AccountId BLOCKED =
            new AccountId(UUID.fromString("00000000-0000-0000-0000-0000000000c2"));
    private static final AccountId OTHER_CUSTOMER =
            new AccountId(UUID.fromString("00000000-0000-0000-0000-0000000000c3"));
    private static final AccountId LIMITED =
            new AccountId(UUID.fromString("00000000-0000-0000-0000-0000000000c4"));
    private static final AccountId UNKNOWN_ACCOUNT =
            new AccountId(UUID.fromString("00000000-0000-0000-0000-0000000000c5"));
    private static final AccountId CLOSED_ACCOUNT =
            new AccountId(UUID.fromString("00000000-0000-0000-0000-0000000000c6"));

    private static final Instant OCCURRED_AT = Instant.parse("2026-12-13T10:00:00Z");

    private InMemoryAccountRepository accounts;
    private InMemoryTransactionRepository transactions;
    private PostingService service;



    @BeforeEach
    void setUp() {
        accounts = new InMemoryAccountRepository();
        transactions = new InMemoryTransactionRepository();
        service = new PostingService(accounts, transactions);

        accounts.add(Account.open(CASH, "Agency cash", AccountType.ASSET,
                CurrencyCode.BRL, brl("0.00")));
        accounts.add(Account.open(CUSTOMER, "Customer account", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00")));
        accounts.add(Account.open(OTHER_CUSTOMER, "Other customer", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00")));
    }

    @Test
    void postingAValidTransactionChangesTheBalances() {
        service.post(deposit(CUSTOMER, "100.00"));

        assertThat(balanceOf(CASH)).isEqualTo(brl("100.00"));
        assertThat(balanceOf(CUSTOMER)).isEqualTo(brl("100.00"));
    }

    @Test
    void accountCanGoNegativeWithinItsLimit() {
        openLimitedAccount();
        service.post(deposit(LIMITED, "50.00"));

        service.post(transfer(LIMITED, OTHER_CUSTOMER, "120.00"));

        assertThat(balanceOf(LIMITED)).isEqualTo(brl("-70.00"));
    }

    @Test
    void accountCanReachExactlyItsLimit() {
        openLimitedAccount();
        service.post(deposit(LIMITED, "50.00"));

        service.post(transfer(LIMITED, OTHER_CUSTOMER, "150.00"));

        assertThat(balanceOf(LIMITED)).isEqualTo(brl("-100.00"));
    }

    @Test
    void blockedRejectionChangesNoBalance() {
        var blocked = Account.open(BLOCKED, "Blocked account", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        blocked.block();
        accounts.add(blocked);

        var transaction = Transaction.register(TransactionId.generate(), TransactionType.DEPOSIT,
                "Deposit to blocked account", OCCURRED_AT,
                List.of(Entry.debit(CASH, brl("100.00")),          // passes every check
                        Entry.credit(BLOCKED, brl("100.00")))); // fails: blocked

        assertThatThrownBy(() -> service.post(transaction))
                .isInstanceOf(IllegalStateException.class);

        assertThat(balanceOf(CASH)).isEqualTo(brl("0.00"));
        assertThat(transactions.entriesOf(CASH)).isEmpty();
    }

    @Test
    void limitRejectionChangesNoBalance() {
        openLimitedAccount();
        service.post(deposit(LIMITED, "50.00"));

        assertThatThrownBy(() -> service.post(transfer(LIMITED, OTHER_CUSTOMER, "200.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Limit exceeded");

        assertThat(balanceOf(LIMITED)).isEqualTo(brl("50.00"));
        assertThat(balanceOf(OTHER_CUSTOMER)).isEqualTo(brl("0.00"));
    }

    @Test
    void blockedAccountRejectsCredits() {
        var blocked = Account.open(BLOCKED, "Blocked account", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        blocked.block();
        accounts.add(blocked);

        var transaction = Transaction.register(TransactionId.generate(), TransactionType.DEPOSIT,
                "Deposit to blocked account", OCCURRED_AT,
                List.of(Entry.debit(CASH, brl("100.00")),
                        Entry.credit(BLOCKED, brl("100.00"))));
        assertThatThrownBy(() -> service.post(transaction))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BLOCKED");
    }

    @Test
    void blockedAccountRejectsDebits() {
        var blocked = Account.open(BLOCKED, "Blocked account", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        blocked.block();
        accounts.add(blocked);

        var transaction = Transaction.register(TransactionId.generate(), TransactionType.DEPOSIT,
                "Deposit to blocked account", OCCURRED_AT,
                List.of(Entry.debit(BLOCKED, brl("100.00")),
                        Entry.credit(CASH, brl("100.00"))));
        assertThatThrownBy(() -> service.post(transaction))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BLOCKED");
    }

    @Test
    void postingInADifferentCurrencyFromTheAccountIsRejected() {
        var transaction = Transaction.register(TransactionId.generate(), TransactionType.DEPOSIT,
                "Deposit in dollars", OCCURRED_AT,
                List.of(Entry.debit(CASH, usd("100.00")),
                        Entry.credit(CUSTOMER, usd("100.00"))));

        assertThatThrownBy(() -> service.post(transaction))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("USD");
    }

    @Test
    void accountWithZeroLimitCannotGoNegative() {
        service.post(deposit(CUSTOMER, "50.00"));

        assertThatThrownBy(() -> service.post(transfer(CUSTOMER, OTHER_CUSTOMER, "80.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Limit exceeded");
    }

    @Test
    void accountCannotGoBeyondItsLimit() {
        openLimitedAccount();
        service.post(deposit(LIMITED, "50.00"));

        assertThatThrownBy(() -> service.post(transfer(LIMITED, OTHER_CUSTOMER, "200.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Limit exceeded");
    }

    @Test
    void postingToAnUnknownAccountIsRejected() {
        var transaction = Transaction.register(TransactionId.generate(), TransactionType.DEPOSIT,
                "Deposit to non-existing account", OCCURRED_AT,
                List.of(Entry.debit(CASH, brl("100.00")),
                        Entry.credit(UNKNOWN_ACCOUNT, brl("100.00"))));
        assertThatThrownBy(() -> service.post(transaction))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Account not found: ");
    }

    @Test
    void postingNullTransactionIsRejected() {
        assertThatThrownBy(() -> service.post(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Transaction is required");
    }

    @Test
    void postingToClosedAccountIsRejected() {
        var closed = Account.open(CLOSED_ACCOUNT, "Closed account", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        closed.close(brl("0.00"));
        accounts.add(closed);

        assertThatThrownBy(() -> service.post(deposit(CLOSED_ACCOUNT, "100.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Only opened accounts can post transactions. This account is currently CLOSED");

        assertThat(balanceOf(CASH)).isEqualTo(brl("0.00"));
    }

    @Test
    void postingAReversalRestoresTheBalances() {
        var deposit = deposit(CUSTOMER, "100.00");
        service.post(deposit);

        service.post(deposit.reverse(TransactionId.generate(), OCCURRED_AT));

        assertThat(balanceOf(CASH)).isEqualTo(brl("0.00"));
        assertThat(balanceOf(CUSTOMER)).isEqualTo(brl("0.00"));
        assertThat(transactions.findById(deposit.getId())).isPresent();
    }

    @Test
    void reversingATransactionThatWasNeverPostedIsRejected() {
        var deposit = deposit(CUSTOMER, "100.00");

        assertThatThrownBy(() -> service.post(deposit.reverse(TransactionId.generate(), OCCURRED_AT)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Original transaction not found");
    }

    @Test
    void reversingTheSameTransactionTwiceIsRejected() {
        var deposit = deposit(CUSTOMER, "100.00");
        service.post(deposit);
        service.post(deposit.reverse(TransactionId.generate(), OCCURRED_AT));

        assertThatThrownBy(() -> service.post(deposit.reverse(TransactionId.generate(), OCCURRED_AT)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already reversed");

        assertThat(balanceOf(CUSTOMER)).isEqualTo(brl("0.00"));
    }

    @Test
    void reversalThatWouldExceedTheLimitIsRejectedAndTheOriginalStays() {
        var deposit = deposit(CUSTOMER, "100.00");
        service.post(deposit);
        service.post(transfer(CUSTOMER, OTHER_CUSTOMER, "100.00"));   // the money is gone

        assertThatThrownBy(() -> service.post(deposit.reverse(TransactionId.generate(), OCCURRED_AT)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Limit exceeded");

        assertThat(balanceOf(CUSTOMER)).isEqualTo(brl("0.00"));
        assertThat(balanceOf(CASH)).isEqualTo(brl("100.00"));
        assertThat(transactions.hasReversalOf(deposit.getId())).isFalse();
    }

    private Money balanceOf(AccountId id) {
        var account = accounts.findById(id).orElseThrow();
        return BalanceCalculator.balanceOf(account, transactions.entriesOf(id));
    }

    private static Transaction deposit(AccountId to, String amount) {
        return Transaction.register(TransactionId.generate(), TransactionType.DEPOSIT,
                "Cash deposit", OCCURRED_AT,
                List.of(Entry.debit(CASH, brl(amount)), Entry.credit(to, brl(amount))));
    }

    private static Transaction transfer(AccountId from, AccountId to, String amount) {
        return Transaction.register(TransactionId.generate(), TransactionType.TRANSFER,
                "Transfer", OCCURRED_AT,
                List.of(Entry.debit(from, brl(amount)), Entry.credit(to, brl(amount))));
    }

    private void openLimitedAccount() {
        accounts.add(Account.open(LIMITED, "Account with limit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("100.00")));
    }

    private static Money brl(String amount) {
        return Money.of(amount, CurrencyCode.BRL);
    }

    private static Money usd(String amount) {
        return Money.of(amount, CurrencyCode.USD);
    }
}
