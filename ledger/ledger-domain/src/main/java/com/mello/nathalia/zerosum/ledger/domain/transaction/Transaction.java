package com.mello.nathalia.zerosum.ledger.domain.transaction;

import com.mello.nathalia.zerosum.ledger.domain.money.Money;
import com.mello.nathalia.zerosum.ledger.domain.transaction.enuns.EntryType;
import com.mello.nathalia.zerosum.ledger.domain.transaction.enuns.TransactionType;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;


public class Transaction {
    private final TransactionId id;
    private final TransactionType type;
    private final String description;
    private final Instant occurredAt;
    private final List<Entry> entries;
    private final TransactionId reversalOf;

    public static Transaction register(TransactionId id, TransactionType type, String description,
                                       Instant occurredAt, List<Entry> entries) {
        return new Transaction(id, type, description, occurredAt, entries, null);
    }

    public Transaction reverse(TransactionId reversalId, Instant occurredAt) {
        if (type == TransactionType.REVERSAL) {
            throw new IllegalStateException("A reversal cannot be reversed");
        }
        var mirrored = entries.stream()
                .map(entry -> new Entry(entry.accountId(), entry.type().opposite(), entry.amount()))
                .toList();

        return new Transaction(reversalId, TransactionType.REVERSAL,
                "Reversal of: " + description, occurredAt, mirrored, id);
    }

    public Optional<TransactionId> getReversalOf() {
        return Optional.ofNullable(reversalOf);
    }

    private Transaction(TransactionId id, TransactionType type, String description,
                        Instant occurredAt, List<Entry> entries, TransactionId reversalOf) {
        this.id = Objects.requireNonNull(id, "Transaction id is required");
        this.type = Objects.requireNonNull(type, "Transaction type is required");
        this.description = validateDescription(description);
        this.occurredAt = Objects.requireNonNull(occurredAt, "Transaction occurrence time is required");
        this.entries = validateEntries(
                List.copyOf(Objects.requireNonNull(entries, "Transaction entries are required")));
        if ((type == TransactionType.REVERSAL) != (reversalOf != null)) {
            throw new IllegalArgumentException(
                    "Only a reversal references another transaction, and every reversal must");
        }
        this.reversalOf = reversalOf;
    }

    private static String validateDescription(String description) {
        Objects.requireNonNull(description, "Transaction description is required");
        if (description.isBlank()) {
            throw new IllegalArgumentException("Transaction description must not be blank");
        }
        return description;
    }

    private static List<Entry> validateEntries(List<Entry> entries) {
        if (entries.size() < 2) {
            throw new IllegalArgumentException("Transaction must have at least two entries");
        }
        if (!areEntriesInSameCurrency(entries)) {
            throw new IllegalArgumentException("Transaction entries must be in the same currency");
        }
        if (!hasNoRepeatedAccounts(entries)) {
            throw new IllegalArgumentException("Each account can appear only once in a transaction");
        }
        if (!isBalanced(entries)) {
            throw new IllegalArgumentException("Transaction entries must have equal debits and credits");
        }
        return entries;
    }

    private static boolean isBalanced(List<Entry> entries) {
        return sumOf(entries, EntryType.DEBIT).equals(sumOf(entries, EntryType.CREDIT));
    }

    private static Money sumOf(List<Entry> entries, EntryType type) {
        var currency = entries.getFirst().amount().currencyCode();
        return entries.stream()
                .filter(entry -> entry.type() == type)
                .map(Entry::amount)
                .reduce(Money.of("0", currency), Money::add);
    }

    private static boolean areEntriesInSameCurrency(List<Entry> entries) {
        var currency = entries.getFirst().amount().currencyCode();
        return entries.stream()
                .allMatch(entry -> entry.amount().currencyCode().equals(currency));
    }

    private static boolean hasNoRepeatedAccounts(List<Entry> entries) {
        return entries.stream()
                .map(Entry::accountId)
                .distinct()
                .count() == entries.size();
    }

    public TransactionId getId() {
        return id;
    }

    public TransactionType getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public List<Entry> getEntries() {
        return entries;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Transaction that = (Transaction) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}