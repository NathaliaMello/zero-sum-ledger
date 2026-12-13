package com.mello.nathalia.zerosum.ledger.domain.account;

import com.mello.nathalia.zerosum.ledger.domain.account.enums.AccountStatus;
import com.mello.nathalia.zerosum.ledger.domain.account.enums.AccountType;
import com.mello.nathalia.zerosum.ledger.domain.money.Money;
import com.mello.nathalia.zerosum.ledger.domain.money.enums.CurrencyCode;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

class AccountTest {

    private static final AccountId ID =
            new AccountId(UUID.fromString("00000000-0000-0000-0000-000000000001"));

    private static final AccountId OTHER_ID =
            new AccountId(UUID.fromString("00000000-0000-0000-0000-000000000002"));

    private static Money brl(String amount) {
        return Money.of(amount, CurrencyCode.BRL);
    }

    @Test
    void openAccountWithStatusOpen() {
        var account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("100.00"));

        assertThat(account.getId()).isEqualTo(ID);
        assertThat(account.getDescription()).isEqualTo("Judicial deposit");
        assertThat(account.getAccountType()).isEqualTo(AccountType.LIABILITY);
        assertThat(account.getCurrencyCode()).isEqualTo(CurrencyCode.BRL);
        assertThat(account.getLimit()).isEqualTo(Money.of("100.00", CurrencyCode.BRL));
        assertThat(account.getAccountStatus()).isEqualTo(AccountStatus.OPEN);
    }

    @Test
    void openAccountWithZeroLimit() {
        var account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));

        assertThat(account.getLimit()).isEqualTo(brl("0.00"));
    }

    @Test
    void accountsWithSameIdAreEqualEvenWithDifferentData() {
        var account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        var sameAccount = Account.open(ID, "Judicial deposit", AccountType.ASSET,
                CurrencyCode.USD, Money.of("0.00", CurrencyCode.USD));

        assertThat(account).isEqualTo(sameAccount);
        assertThat(account).hasSameHashCodeAs(sameAccount);
    }

    @Test
    void accountsWithDifferentIdsAreNotEqualEvenWithSameData() {
        var account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        var differentAccount = Account.open(OTHER_ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));

        assertThat(account).isNotEqualTo(differentAccount);
    }

    @Test
    void closingWithoutBalanceIsRejected() {
        var account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        assertThatThrownBy(() -> account.close(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Current balance is required");
    }

    @Test
    void closesAnOpenAccountWithZeroBalance() {
        var account = Account.open(ID, "Judicial deposit", AccountType.ASSET,
                CurrencyCode.BRL, brl("0.00"));
        account.close(brl("0.00"));

        assertThat(account.getAccountStatus()).isEqualTo(AccountStatus.CLOSED);
    }

    @Test
    void closesABlockedAccountWithZeroBalance() {
        var account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        account.block();
        account.close(brl("0.00"));

        assertThat(account.getAccountStatus()).isEqualTo(AccountStatus.CLOSED);
    }

    @Test
    void closingAnOpenAccountWithPositiveBalanceIsRejected() {
        var account = Account.open(ID, "Judicial deposit", AccountType.ASSET,
                CurrencyCode.BRL, brl("0.00"));

        assertThatThrownBy(() -> account.close(brl("100.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Only an account with zero balance can be closed. Current balance: 100.00");
    }

    @Test
    void closingABlockedAccountWithPositiveBalanceIsRejected() {
        var account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        account.block();

        assertThatThrownBy(() -> account.close(brl("100.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Only an account with zero balance can be closed. Current balance: 100.00");
    }

    @Test
    void closingAnOpenAccountWithNegativeBalanceIsRejected() {
        var account = Account.open(ID, "Judicial deposit", AccountType.ASSET,
                CurrencyCode.BRL, brl("200.00"));

        assertThatThrownBy(() -> account.close(brl("-100.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Only an account with zero balance can be closed. Current balance: -100.00");
    }

    @Test
    void closingABlockedAccountWithNegativeBalanceIsRejected() {
        var account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("200.00"));
        account.block();

        assertThatThrownBy(() -> account.close(brl("-100.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Only an account with zero balance can be closed. Current balance: -100.00");
    }

    @Test
    void blockingAClosedAccountIsRejected() {
        var account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        account.close(brl("0.00"));

        assertThatThrownBy(account::block)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Only an open account can be blocked. Current status: CLOSED");
    }

    @Test
    void unblockingAClosedAccountIsRejected() {
        var account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        account.close(brl("0.00"));

        assertThatThrownBy(account::unblock)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Only a blocked account can be unblocked. Current status: CLOSED");
    }

    @Test
    void closingAClosedAccountIsRejected() {
        var account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        account.close(brl("0.00"));

        assertThatThrownBy(() -> account.close(brl("0.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Only an open or blocked account can be closed. Current status: CLOSED");
    }

    @Test
    void rejectedCloseKeepsTheStatus() {
        var account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("200.00"));

        assertThatThrownBy(() -> account.close(brl("-100.00")))
                .isInstanceOf(IllegalStateException.class);

        assertThat(account.getAccountStatus()).isEqualTo(AccountStatus.OPEN);
    }

    @Test
    void accountWithNegativeLimitIsRejected() {
        assertThatThrownBy(() -> Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("-100.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Account limit must not be negative");
    }

    @Test
    void accountIdMissingIdIsRejected() {
        assertThatThrownBy(() -> new AccountId(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Account id value is required");
    }

    @Test
    void accountWithLimitInDifferentCurrencyIsRejected() {
        assertThatThrownBy(() -> Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.USD, brl("100.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Account limit currency must be the same as account currency");
    }

    @Test
    void accountMissingIdIsRejected() {
        assertThatThrownBy(() -> Account.open(null, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00")))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Account id is required");
    }

    @Test
    void accountMissingDescriptionIsRejected() {
        assertThatThrownBy(() -> Account.open(ID, null, AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00")))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Account description is required");
    }

    @Test
    void accountWithEmptyDescriptionIsRejected() {
        assertThatThrownBy(() -> Account.open(ID, "", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Account description must not be blank");
    }

    @Test
    void accountWithBlankDescriptionIsRejected() {
        assertThatThrownBy(() -> Account.open(ID, "   ", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Account description must not be blank");
    }

    @Test
    void accountMissingTypeIsRejected() {
        assertThatThrownBy(() -> Account.open(ID, "Judicial deposit", null,
                CurrencyCode.BRL, brl("0.00")))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Account type is required");
    }

    @Test
    void accountMissingCurrencyIsRejected() {
        assertThatThrownBy(() -> Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                null, brl("0.00")))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Currency is required");
    }

    @Test
    void accountMissingLimitIsRejected() {
        assertThatThrownBy(() -> Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("Account limit amount is required");
    }

    @Test
    void blockAccountWhenAccountIsOpen() {
        Account account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        account.block();
        assertThat(account.getAccountStatus()).isEqualTo(AccountStatus.BLOCKED);
    }

    @Test
    void blockAccountWhenAccountIsAlreadyBlockedIsRejected() {
        Account account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        account.block();
        assertThatThrownBy(account::block)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Only an open account can be blocked. Current status: BLOCKED");
    }

    @Test
    void unblockAccountWhenAccountIsBlocked() {
        Account account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));
        account.block();
        account.unblock();
        assertThat(account.getAccountStatus()).isEqualTo(AccountStatus.OPEN);
    }

    @Test
    void unblockAccountWhenAccountIsAlreadyUnblockedIsRejected() {
        Account account = Account.open(ID, "Judicial deposit", AccountType.LIABILITY,
                CurrencyCode.BRL, brl("0.00"));

        assertThatThrownBy(account::unblock)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Only a blocked account can be unblocked. Current status: OPEN");
    }

    private static Account openAccount(AccountType type) {
        return Account.open(ID, "Judicial deposit", type,
                CurrencyCode.BRL, brl("0.00"));
    }

}


