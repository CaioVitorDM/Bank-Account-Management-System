package models;

import java.time.LocalDate;

import models.enums.TransactionType;

public class Transaction {
    private /*@ nullable @*/ Account account;
    private double amount;
    private /*@ nullable @*/ TransactionType transactionType;
    private /*@ nullable @*/ String transactionId;
    private /*@ nullable @*/ LocalDate date;
    private final /*@ spec_public @*/ long dateOrder;
    private double balanceAfter ;
    public enum TransactionStatus {
        PENDING,
        COMPLETED,
        FAILED
    }
    private /*@ nullable @*/ TransactionStatus status;

    public Transaction(Account account, double amount, TransactionType transactionType, String transactionId, LocalDate date, double balance) {
        this.account = account;
        this.amount = amount;
        this.transactionType = transactionType;
        this.transactionId = transactionId;
        this.date = date;
        this.dateOrder = date == null ? 0L : date.toEpochDay();
        this.balanceAfter = balance;
        this.status = TransactionStatus.PENDING;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @*/
    public /*@ pure @*/ double getAmount() {
        return amount;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @*/
    public /*@ pure @*/ /*@ nullable @*/ TransactionType getTransactionType() {
        return transactionType;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @*/
    public /*@ pure @*/ /*@ nullable @*/ String getTransactionId() {
        return transactionId;
    }
    /*@ public normal_behavior
      @ assignable \nothing;
      @*/
    public /*@ pure @*/ /*@ nullable @*/ Account getAccount() {
        return account;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @*/
    public /*@ pure @*/ double getBalanceAfter() {
        return balanceAfter;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @*/
    public /*@ pure @*/ /*@ nullable @*/ LocalDate getDate() {
        return date;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == dateOrder;
      @*/
    public /*@ pure @*/ long getDateOrder() {
        return dateOrder;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @*/
    public /*@ pure @*/ /*@ nullable @*/ TransactionStatus getStatus() {
        return status;
    }

    public void setStatus(TransactionStatus status) {
        if (this.status != TransactionStatus.PENDING) {
            throw new IllegalStateException(
                    "Transaction " + transactionId + " is already " + this.status +
                    " and cannot change to " + status);
        }
        this.status = status;
    }

}
