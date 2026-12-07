package models;

import models.enums.AccountType;
import models.exceptions.InsufficientfundsException;
import models.exceptions.InvalidAmountException;
import models.exceptions.OverdraftExceededException;

public abstract class Account { 
  //@ spec_public
  private String accountNumber;
  //@ spec_public
  private Customer customer;
  //@ spec_public
  private double balance;
  //@ spec_public
  private String status;
  //@ spec_public
  private static int accountCounter = 0;

  //@ public invariant accountNumber != null;
  //@ public invariant customer != null;
  //@ public invariant balance > Double.NEGATIVE_INFINITY;
  //@ public invariant status != null;
  //@ public static invariant accountCounter >= 0;
  //@ public invariant !Double.isNaN(balance);
  //@ public invariant \invariant_for(customer);
  
  /*@ public normal_behavior
    @ requires accountNumber != null && accountType != null && accountHolder != null;
    @ requires initialDeposit >= 0;
    @ requires accountCounter < Integer.MAX_VALUE;
    @ requires \invariant_for(accountHolder);
    @ assignable accountCounter;
    @ ensures this.accountNumber == accountNumber;
    @ ensures this.customer == accountHolder;
    @ ensures this.balance == initialDeposit;
    @ ensures this.status.equals("Active");
    @ ensures accountCounter == \old(accountCounter) + 1;
  @*/
  public Account(String accountNumber, AccountType accountType, Customer accountHolder, double initialDeposit) {
    this.accountNumber = accountNumber;
    this.customer = accountHolder;
    this.balance = initialDeposit;
    this.status = "Active";
    accountCounter++;
  }

  /*@ public normal_behavior
  @   ensures \result == accountNumber;
  @ spec_pure
  @*/
  public String getAccountNumber() {
    return accountNumber;
  }

  //@ requires accountNumber != null;
  //@ assignable this.accountNumber;
  //@ ensures this.accountNumber == accountNumber;
  public void setAccountNumber(String accountNumber) {
    this.accountNumber = accountNumber;
  }

  /*@ public normal_behavior
  @   ensures \result == customer;
  @ reads customer;
  @ spec_pure
  @*/
  public Customer getCustomer() {
    return customer;
  }

  /*@ public normal_behavior
  @   requires customer != null && \invariant_for(customer);
  @   assignable this.customer;
  @   ensures this.customer == customer;
  @*/
  public void setCustomer(Customer customer) {
    this.customer = customer;
  }

  /*@ public normal_behavior
  @ ensures \result == balance;
  @ ensures balance == 0.0 ==> 1.0/\result == 1.0/balance;
  @ reads balance;
  @ strictly_pure
  @*/
  public double getBalance() {
    return balance;
  }

  /*@ public normal_behavior
  @   requires balance > Double.NEGATIVE_INFINITY;
  @   assignable this.balance;
  @   ensures this.balance == balance;
  @*/
  public void setBalance(double balance) {
    this.balance = balance;
  }


    /*@ public normal_behavior
    @   requires customer != null;
    @   ensures \result == (amount <= customer.getTransactionLimit());
    @   assignable \nothing;
    @ pure
    @*/
    public boolean isWithinTransactionLimit(double amount) {
        return amount <= customer.getTransactionLimit();
    }

    /*@
    @ protected normal_behavior
    @   requires customer != null;
    @   requires !Double.isNaN(amount);
    @   requires isWithinTransactionLimit(amount);
    @   assignable \nothing;
    @
    @ also
    @
    @ protected exceptional_behavior
    @   requires customer != null;
    @   requires !Double.isNaN(amount);
    @   requires !isWithinTransactionLimit(amount);
    @   assignable \nothing;
    @   signals_only InvalidAmountException;
    @*/
    protected void checkTransactionLimit(double amount)
            throws InvalidAmountException {

        double limit = customer.getTransactionLimit();

        if (amount > limit) {
            throw new InvalidAmountException(
                "Transaction amount exceeds customer transaction limit."
            );
        }
    }

  /*@ public normal_behavior
  @   ensures \result == status;
  @ pure
  @*/
  public String getStatus() {
    return status;
  }

  //@ requires status != null;
  //@ assignable this.status;
  //@ ensures this.status == status;
  public void setStatus(String status) {
    this.status = status;
  }

  /*@ public normal_behavior
  @   ensures \result == accountCounter;
  @ pure
  @*/
  public static int getAccountCounter() {
    return accountCounter;
  }

    /*@ public normal_behavior
    @   ensures \result == customer;
    @ pure
    @*/
    public Customer getAccountHolder() {
        return customer;
    }


  //@ skipesc
  @Override
  public String toString() {
    return "Account{" +
        "accountNumber='" + accountNumber + '\'' +
        ", customer=" + customer.getName() +
        ", balance=$" + String.format(java.util.Locale.US, "%.2f", balance) +
        ", status='" + status + '\'' +
        '}';
  }

  //@ assignable System.out.outputText;
  public abstract void displayAccountDetails();

  /*@ public normal_behavior
  @   ensures \result != null;
  @ reads \nothing;
  @ no_state
    @*/
  public abstract String getAccountType();

  //@ requires amount > 0;
  //@ requires !Double.isNaN(amount);
  //@ assignable this.balance;
  //@ ensures this.balance == \old(this.balance) + amount;
  //@ signals_only InvalidAmountException;
    public abstract void deposit(double amount) throws InvalidAmountException;

  //@ requires amount > 0;
  //@ assignable this.balance, System.out.outputText;
  //@ ensures this.balance == \old(this.balance) - amount;
  //@ signals_only InsufficientfundsException, InvalidAmountException, OverdraftExceededException;
  public abstract void withdraw(double amount)
      throws InsufficientfundsException, InvalidAmountException, OverdraftExceededException;



  //@ ensures \result != null;
  //@ pure
  public String getCreationMessage() {
    return "\n✓ Account created successfully!" +
        "\n   Account Number: " + accountNumber +
        "\n   Customer: " + customer.getName() + " (" + customer.getCustomerType() + ")" +
        "\n   Account Type: " + getAccountType() +
        "\n   Initial Balance: $" + String.format(java.util.Locale.US, "%.2f", balance) +
        "\n   Status: " + status;
  }


  //@ ensures \result != null;
  //@ pure
  public String getAccountSummary() {
    return String.format("%-10s | %-20s | %-10s | $%-13s | %s",
        accountNumber.substring(0, Math.min(6, accountNumber.length())),
        customer.getName().length() > 20 ? customer.getName().substring(0, 17) + "..." : customer.getName(),
        getAccountType(),
        String.format(java.util.Locale.US, "%.2f", balance),
        status);
  }

  //@ ensures \result != null;
  //@ pure
  public String getAccountDetails() {
    return "  Account Number: " + accountNumber +
        "\n  Account Type: " + getAccountType() +
        "\n  Account Holder: " + customer.getName() +
        "\n  Customer Type: " + customer.getCustomerType() +
        "\n  Customer ID: " + customer.getCustomerId() +
        "\n  Current Balance: $" + String.format(java.util.Locale.US, "%,.2f", balance) +
        "\n  Status: " + status;
  }
}
