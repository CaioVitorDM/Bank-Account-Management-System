package models;

import java.time.LocalDate;

import models.enums.TransactionType;

public class Transaction {
    private /*@ spec_public nullable @*/ Account account;
    private /*@ spec_public @*/ double amount;
    private /*@ spec_public nullable @*/ TransactionType transactionType;
    private /*@ spec_public nullable @*/ String transactionId;
    private /*@ spec_public nullable @*/ LocalDate date;
    private final /*@ spec_public @*/ long dateOrder;
    private /*@ spec_public @*/ double balanceAfter;
    public enum TransactionStatus {
        PENDING,
        COMPLETED,
        FAILED
    }
    private /*@ spec_public @*/ TransactionStatus status;

    //@ public invariant status != null;

    //@ public initially status == TransactionStatus.PENDING;
    //@ public constraint account == \old(account) && transactionType == \old(transactionType);
    //@ public constraint transactionId == \old(transactionId) && date == \old(date);
    //@ public constraint \old(status) != TransactionStatus.PENDING ==> status == \old(status);

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures this.account == account;
      @ ensures this.amount == amount || (Double.isNaN(this.amount) && Double.isNaN(amount));
      @ ensures this.transactionType == transactionType;
      @ ensures this.transactionId == transactionId;
      @ ensures this.date == date;
      @ ensures date == null ==> dateOrder == 0L;
      @ ensures date != null ==> dateOrder == \old(date.toEpochDay());
      @ ensures balanceAfter == balance || (Double.isNaN(balanceAfter) && Double.isNaN(balance));
      @ ensures status == TransactionStatus.PENDING;
      @*/
    public Transaction(/*@ nullable @*/ Account account, double amount,
                       /*@ nullable @*/ TransactionType transactionType,
                       /*@ nullable @*/ String transactionId,
                       /*@ nullable @*/ LocalDate date, double balance) {
        long calculatedDateOrder = date == null ? 0L : date.toEpochDay();
        this.account = account;
        this.amount = amount;
        this.transactionType = transactionType;
        this.transactionId = transactionId;
        this.date = date;
        this.dateOrder = calculatedDateOrder;
        this.balanceAfter = balance;
        this.status = TransactionStatus.PENDING;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ reads amount;
      @ ensures \result == amount || (Double.isNaN(\result) && Double.isNaN(amount));
      @ ensures amount == 0.0 ==> 1.0/\result == 1.0/amount;
      @*/
    public /*@ strictly_pure @*/ double getAmount() {
        return amount;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ reads transactionType;
      @ ensures \result == transactionType;
      @*/
    public /*@ strictly_pure @*/ /*@ nullable @*/ TransactionType getTransactionType() {
        return transactionType;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == transactionId;
      @*/
    public /*@ pure @*/ /*@ nullable @*/ String getTransactionId() {
        return transactionId;
    }
    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == account;
      @*/
    public /*@ spec_pure @*/ /*@ nullable @*/ Account getAccount() {
        return account;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == balanceAfter || (Double.isNaN(\result) && Double.isNaN(balanceAfter));
      @*/
    public /*@ pure @*/ double getBalanceAfter() {
        return balanceAfter;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == date;
      @*/
    public /*@ pure @*/ /*@ nullable @*/ LocalDate getDate() {
        return date;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ reads dateOrder;
      @ ensures \result == dateOrder;
      @*/
    public /*@ strictly_pure @*/ long getDateOrder() {
        return dateOrder;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == status;
      @*/
    public /*@ pure @*/ TransactionStatus getStatus() {
        return status;
    }

    /*@ public normal_behavior
      @ requires this.status == TransactionStatus.PENDING && status != null;
      @ assignable this.status;
      @ ensures this.status == status;
      @ also
      @ public exceptional_behavior
      @ requires this.status != TransactionStatus.PENDING;
      @ assignable \nothing;
      @ signals_only IllegalStateException;
      @ also public exceptional_behavior
      @ requires this.status == TransactionStatus.PENDING && status == null;
      @ assignable \nothing;
      @ signals_only IllegalArgumentException;
      @*/
    public void setStatus(/*@ nullable @*/ TransactionStatus status) {
        if (this.status != TransactionStatus.PENDING) {
            throw new IllegalStateException(
                    "A terminal transaction cannot change status.");
        }
        if (status == null) throw new IllegalArgumentException("Transaction status must not be null.");
        this.status = status;
    }

}
