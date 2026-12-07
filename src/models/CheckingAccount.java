package models;

import models.enums.AccountType;
import models.enums.CustomerType;
import models.exceptions.InsufficientfundsException;
import models.exceptions.InvalidAmountException;
import models.exceptions.OverdraftExceededException;

// import java.util.concurrent.locks.Lock;

public class CheckingAccount extends Account{
    //@ spec_public
    private double overdraftLimit;
    //@ spec_public
    private double monthlyFee;
     //@ spec_public
    private final Object withdrawLock = new Object();
     //@ spec_public
    private final Object depositLock = new Object();

    //@public invariant overdraftLimit >= 0 && !Double.isNaN(overdraftLimit);
    //@public invariant monthlyFee >= 0 && !Double.isNaN(monthlyFee);


    /*@ public normal_behavior
    @   requires initialDeposit >= 0;
    @   requires Account.accountCounter < Integer.MAX_VALUE;
    @ requires \invariant_for(accountHolder);
    @   assignable Account.accountCounter;
    @   ensures this.accountNumber == accountNumber;
    @   ensures this.customer == accountHolder;
    @   ensures this.balance == initialDeposit;
    @   ensures this.status.equals("Active");
    @   ensures Account.accountCounter == \old(Account.accountCounter) + 1;
    @   ensures this.overdraftLimit == 1000.0;
    @   ensures this.monthlyFee == 10.0;
    @*/
    public CheckingAccount(String accountNumber, Customer accountHolder, double initialDeposit) {
        super(accountNumber, AccountType.CHECKING, accountHolder, initialDeposit);
        this.overdraftLimit = 1000.0;
        this.monthlyFee = 10.0;
    }
    
    /*@ normal_behavior
    @ ensures \result >=0 && !Double.isNaN(\result);
    @ ensures \result == overdraftLimit;
    @ pure
    @*/
    public double getOverdraftLimit() {
        return overdraftLimit;
    }
    
    /*@ normal_behavior
    @ requires overdraftLimit >= 0 && !Double.isNaN(overdraftLimit);
    @ assignable this.overdraftLimit;
    @ ensures this.overdraftLimit == overdraftLimit;
    @*/
    public void setOverdraftLimit(double overdraftLimit) {
        this.overdraftLimit = overdraftLimit;
    }
    
    /*@ normal_behavior
    @ ensures \result >=0 && !Double.isNaN(\result);
    @ ensures \result == monthlyFee;
    @ pure
    @*/
    public double getMonthlyFee() {
        return monthlyFee;
    }
    
    /*@ normal_behavior
    @ requires monthlyFee >= 0 && !Double.isNaN(monthlyFee);
    @ assignable this.monthlyFee;
    @ ensures this.monthlyFee == monthlyFee;
    @*/
    public void setMonthlyFee(double monthlyFee) {
        this.monthlyFee = monthlyFee;
    }

    /*@ also
    @ public normal_behavior
    @   ensures \result == "Checking";
    @ reads \nothing;
    @ no_state
    @*/
    @Override
    public String getAccountType() {
        return "Checking";
    }
    
    /*@ also
    @ assignable System.out.outputText;
    @*/
    @Override
    public void displayAccountDetails() {
        System.out.println(getAccountDetails());
    }


    /*@ also
    @ ensures \result != null;
    @*/
    @Override
    public String getCreationMessage() {
        return super.getCreationMessage() +
               "\n   Overdraft Limit: $" + String.format(java.util.Locale.US, "%.2f", overdraftLimit) +
               "\n   Monthly Fee: $" + String.format(java.util.Locale.US, "%.2f", monthlyFee);
    }

    /*@ also
    @ public normal_behavior
    @   requires !Double.isNaN(amount);
    @   requires amount > 0;
    @   requires isWithinTransactionLimit(amount);
    @   assignable balance;
    @   ensures balance == \old(balance) + amount;
    @ also
    @ public exceptional_behavior
    @   requires amount <= 0 || Double.isNaN(amount) || !isWithinTransactionLimit(amount);
    @   assignable \nothing;
    @   signals_only InvalidAmountException;
    @*/
    @Override
    public void deposit(double amount) throws InvalidAmountException {
        synchronized (depositLock) {
            if (Double.isNaN(amount) || amount <= 0) {
                throw new InvalidAmountException(
                    "Deposit amount must be positive."
                );
            }

            checkTransactionLimit(amount);

            setBalance(getBalance() + amount);
        }
    }

    /*@ also
    @ public normal_behavior
    @   requires !Double.isNaN(amount);
    @   requires amount > 0;
    @   requires isWithinTransactionLimit(amount);
    @   requires balance - amount >= -overdraftLimit;
    @   assignable balance, System.out.outputText;
    @   ensures balance == \old(balance) - amount;
    @ also
    @ public exceptional_behavior
    @   requires Double.isNaN(amount) || amount <= 0 || !isWithinTransactionLimit(amount) || balance - amount < -overdraftLimit;
    @   signals (Exception e) Double.isNaN(amount) ==> e instanceof InvalidAmountException;
    @   assignable \nothing;
    @   signals_only InvalidAmountException, InsufficientfundsException, OverdraftExceededException;
    @*/
    @Override
    public void withdraw(double amount) throws InvalidAmountException, InsufficientfundsException, OverdraftExceededException {
        synchronized (withdrawLock) {
            if (Double.isNaN(amount) || amount <= 0) {
                throw new InvalidAmountException("Withdrawal amount must be positive.");
            }

            checkTransactionLimit(amount);

            double newBalance = getBalance() - amount;

            if (newBalance < -overdraftLimit) {
                throw new OverdraftExceededException(
                        "Withdrawal of $" + String.format(java.util.Locale.US, "%.2f", amount) +
                                " would exceed overdraft limit of $" + String.format(java.util.Locale.US, "%.2f", overdraftLimit)
                );
            }

            setBalance(newBalance);

            if (newBalance < 0) {
                System.out.println("⚠ Account is now overdrawn. Overdraft used: $" +
                        String.format(java.util.Locale.US, "%.2f", Math.abs(newBalance)));
            }
        }
    }
    
    /*@ public normal_behavior
    @   assignable \nothing;
    @ ensures \result <==> customer.getCustomerType() == CustomerType.PREMIUM;
    @ pure
    @*/
    public boolean isPremiumCustomer() {
        return getAccountHolder().getCustomerType() == CustomerType.PREMIUM;
    }

    /*@ public normal_behavior
    @   requires !isPremiumCustomer() ==> monthlyFee != Double.POSITIVE_INFINITY
    @                                     && balance - monthlyFee > Double.NEGATIVE_INFINITY;
    @   assignable balance;
    @   ensures \old(isPremiumCustomer()) ==> balance == \old(balance);
    @   ensures !\old(isPremiumCustomer()) ==> balance == \old(balance) - \old(monthlyFee);
    @*/
    public void applyMonthlyFee() {
        if (isPremiumCustomer()) {
            return;
        }

        setBalance(getBalance() - monthlyFee);
    }

    /*@ also
    @   ensures \result != null;
    @ pure
    @*/
    @Override
    public String getAccountDetails(){
        String feeInfo = isPremiumCustomer()
            ? "Waived (Premium Customer)"
            : "$" + String.format(java.util.Locale.US, "%.2f", monthlyFee);
        return super.getAccountDetails() +
               "\n  Overdraft Limit: $" + String.format(java.util.Locale.US, "%,.2f", overdraftLimit) +
               "\n  Monthly Fee: " + feeInfo;
    }
}
