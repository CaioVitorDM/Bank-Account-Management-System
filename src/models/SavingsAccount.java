package models;

import models.enums.AccountType;
import models.enums.CustomerType;
import models.exceptions.InsufficientfundsException;
import models.exceptions.InvalidAmountException;
import models.exceptions.OverdraftExceededException;

public class SavingsAccount extends Account{
    private double interestRate; //@ in modeledInterestRate;
    private double minimumBalance; //@ in modeledMinimumBalance;

    //@ public model double modeledInterestRate;
    //@ private represents modeledInterestRate = interestRate;
    //@ public model double modeledMinimumBalance;
    //@ private represents modeledMinimumBalance = minimumBalance;
    //@ public initially modeledInterestRate == 0.035;
    //@ public initially modeledMinimumBalance == 500.0;

    /*@ public behavior
      @ requires initialDeposit >= 0;
      @ requires accountCounter < Integer.MAX_VALUE;
      @ requires \invariant_for(accountHolder);
      @ assignable \everything;
      @ ensures this.accountNumber == accountNumber;
      @ ensures this.customer == accountHolder;
      @ ensures this.balance == initialDeposit;
      @ ensures accountCounter == \old(accountCounter) + 1;
      @ ensures modeledInterestRate == 0.035;
      @ ensures modeledMinimumBalance == 500.0;
      @ also
      @ public exceptional_behavior
      @ requires Double.isNaN(initialDeposit) || initialDeposit == Double.POSITIVE_INFINITY
      @       || initialDeposit == Double.NEGATIVE_INFINITY;
      @ assignable \nothing;
      @ signals_only IllegalArgumentException;
      @*/
    public SavingsAccount(String accountNumber, Customer accountHolder, double initialDeposit) {
        super(accountNumber, AccountType.SAVINGS, accountHolder, requireFiniteInitialDeposit(initialDeposit));
        this.interestRate = 0.035; // 3.5%
        this.minimumBalance = 500.0;
    }

    /*@ private normal_behavior
      @ requires !Double.isNaN(value) && value != Double.POSITIVE_INFINITY
      @       && value != Double.NEGATIVE_INFINITY;
      @ assignable \nothing;
      @ ensures \result == value;
      @ also
      @ private exceptional_behavior
      @ requires Double.isNaN(value) || value == Double.POSITIVE_INFINITY
      @       || value == Double.NEGATIVE_INFINITY;
      @ assignable \nothing;
      @ signals_only IllegalArgumentException;
      @*/
    private static /*@ pure @*/ double requireFiniteInitialDeposit(double value) {
        if (Double.isNaN(value) || value == Double.POSITIVE_INFINITY
                || value == Double.NEGATIVE_INFINITY) {
            throw new IllegalArgumentException("Initial deposit must be finite.");
        }
        return value;
    }
    
    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == modeledInterestRate || (Double.isNaN(\result) && Double.isNaN(modeledInterestRate));
      @*/
    public /*@ pure @*/ double getInterestRate() {
        return interestRate;
    }
    
    /*@ public normal_behavior
      @ assignable modeledInterestRate;
      @ ensures modeledInterestRate == interestRate || (Double.isNaN(modeledInterestRate) && Double.isNaN(interestRate));
      @*/
    public void setInterestRate(double interestRate) {
        this.interestRate = interestRate;
    }
    
    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == modeledMinimumBalance || (Double.isNaN(\result) && Double.isNaN(modeledMinimumBalance));
      @*/
    public /*@ pure @*/ double getMinimumBalance() {
        return minimumBalance;
    }
    
    /*@ public normal_behavior
      @ assignable modeledMinimumBalance;
      @ ensures modeledMinimumBalance == minimumBalance || (Double.isNaN(modeledMinimumBalance) && Double.isNaN(minimumBalance));
      @*/
    public void setMinimumBalance(double minimumBalance) {
        this.minimumBalance = minimumBalance;
    }

    /*@ also
      @ public normal_behavior
      @ assignable \nothing;
      @ ensures \result.equals("Savings");
      @*/
    @Override
    public /*@ pure @*/ String getAccountType() {
        return "Savings";
    }
    
    @Override
    public void displayAccountDetails() {
        System.out.println(getAccountDetails());
    }

    @Override
    public String getCreationMessage(){
        String creationMessage = super.getCreationMessage();
        // Account's formatting contract is not yet specified.
        //@ assume java.util.Locale.getDefault() != null;
        return creationMessage +
                "\n   Interest Rate: " + String.format(java.util.Locale.US, "%.1f%%", interestRate * 100) +
                "\n   Minimum Balance: $" + String.format(java.util.Locale.US, "%.2f", minimumBalance);
    }

    /*@ also
      @ public behavior
      @ assignable balance;
      @ ensures amount > 0.0 && !Double.isNaN(amount)
      @      && amount != Double.POSITIVE_INFINITY && amount != Double.NEGATIVE_INFINITY;
      @ ensures balance == \old(balance) + amount;
      @ signals (InvalidAmountException exception) balance == \old(balance);
      @ signals_only InvalidAmountException, RuntimeException;
      @ also
      @ public exceptional_behavior
      @ requires Double.isNaN(amount) || amount == Double.POSITIVE_INFINITY
      @       || amount == Double.NEGATIVE_INFINITY || amount <= 0.0;
      @ assignable \nothing;
      @ signals_only InvalidAmountException;
      @*/
    @Override
    public  void deposit(double amount) throws InvalidAmountException {
        synchronized (this){
            if (Double.isNaN(amount) || amount == Double.POSITIVE_INFINITY
                    || amount == Double.NEGATIVE_INFINITY || amount <= 0) {
                throw new InvalidAmountException("Deposit amount must be positive.");
            }
            checkTransactionLimit(amount);
            double newBalance = getBalance() + amount;
            if (Double.isNaN(newBalance) || newBalance == Double.POSITIVE_INFINITY
                    || newBalance == Double.NEGATIVE_INFINITY) {
                throw new InvalidAmountException("Deposit would result in a non-finite balance.");
            }
            setBalance(newBalance);
        }
    }

    /*@ also
      @ public behavior
      @ assignable \everything;
      @ ensures amount > 0.0 && !Double.isNaN(amount)
      @      && amount != Double.POSITIVE_INFINITY && amount != Double.NEGATIVE_INFINITY;
      @ ensures balance == \old(balance) - amount;
      @ signals_only InvalidAmountException, InsufficientfundsException, RuntimeException;
      @ also
      @ public exceptional_behavior
      @ requires Double.isNaN(amount) || amount == Double.POSITIVE_INFINITY
      @       || amount == Double.NEGATIVE_INFINITY || amount <= 0.0;
      @ assignable \nothing;
      @ signals_only InvalidAmountException;
      @*/
    @Override
    public synchronized void withdraw(double amount) throws InsufficientfundsException, InvalidAmountException, OverdraftExceededException {
        if (Double.isNaN(amount) || amount == Double.POSITIVE_INFINITY
                || amount == Double.NEGATIVE_INFINITY || amount <= 0) {
            throw new InvalidAmountException("Withdrawal amount must be positive.");
        }

        checkTransactionLimit(amount);

        double currentBalance = getBalance();
        if (Double.isNaN(currentBalance) || currentBalance == Double.POSITIVE_INFINITY
                || currentBalance == Double.NEGATIVE_INFINITY) {
            throw new InvalidAmountException("Cannot withdraw from a non-finite balance.");
        }

        // Account methods do not yet specify their effect on Locale.
        //@ assume java.util.Locale.getDefault() != null;
        String message = "Insufficient funds! Available balance: $" + String.format(java.util.Locale.US, "%.2f", currentBalance) +
                ", Requested: $" + String.format(java.util.Locale.US, "%.2f", amount);
        if (getAccountHolder().getCustomerType() == CustomerType.PREMIUM) {
            if (amount > currentBalance) {
                throw new InsufficientfundsException(
                        message
                );
            }
            setBalance(currentBalance - amount);
        } else {
            double balanceAfterWithdrawal = getBalanceAfterWithdrawal(amount, currentBalance,message);
            if (Double.isNaN(balanceAfterWithdrawal) || balanceAfterWithdrawal == Double.POSITIVE_INFINITY
                    || balanceAfterWithdrawal == Double.NEGATIVE_INFINITY) {
                throw new InvalidAmountException("Withdrawal would result in a non-finite balance.");
            }
            setBalance(balanceAfterWithdrawal);
        }
    }

    /*@ private normal_behavior
      @ requires !(currentBalance - amount < minimumBalance);
      @ assignable \nothing;
      @ ensures !(\result < minimumBalance);
      @ ensures \result == currentBalance - amount
      @      || (Double.isNaN(\result) && Double.isNaN(currentBalance - amount));
      @ also
      @ private exceptional_behavior
      @ requires currentBalance - amount < minimumBalance;
      @ assignable \nothing;
      @ signals_only InsufficientfundsException;
      @*/
    private double getBalanceAfterWithdrawal(double amount, double currentBalance, String message) throws InsufficientfundsException {
        double balanceAfterWithdrawal = currentBalance - amount;

        if (balanceAfterWithdrawal < minimumBalance) {
            if (amount > currentBalance) {
                throw new InsufficientfundsException(
                        message
                );
            } else {
                throw new InsufficientfundsException(
                    "Cannot withdraw: Would fall below minimum balance of $" + String.format(java.util.Locale.US, "%.2f", minimumBalance) +
                    ". Maximum withdrawal allowed: $" + String.format(java.util.Locale.US, "%.2f", currentBalance - minimumBalance)
                );
            }
        }
        return balanceAfterWithdrawal;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == balance * (modeledInterestRate / 12.0)
      @      || (Double.isNaN(\result)
      @          && Double.isNaN(balance * (modeledInterestRate / 12.0)));
      @*/
    public /*@ pure @*/ double calculateInterest() {
        return getBalance() * (interestRate / 12);
    }
    
    /*@ public behavior
      @ assignable \everything;
      @ ensures balance == \old(balance)
      @      || balance == \old(balance) + \old(calculateInterest());
      @ signals_only RuntimeException;
      @*/
    public void applyMonthlyInterest() {
        double monthlyInterest = calculateInterest();
        try {
            deposit(monthlyInterest);
            // Account methods do not yet specify their effect on Locale.
            //@ assume java.util.Locale.getDefault() != null;
            System.out.println("✓ Monthly interest applied: $" + String.format(java.util.Locale.US, "%.2f", monthlyInterest));
        } catch (InvalidAmountException e) {
            System.err.println("Failed to apply monthly interest: " + e.getMessage());
        }
    }

    @Override
    public String getAccountDetails(){
        CustomerType customerType = getAccountHolder().getCustomerType();
        // Customer methods do not yet specify their effect on Locale.
        //@ assume java.util.Locale.getDefault() != null;
        String minBalanceInfo = (customerType == CustomerType.PREMIUM)
            ? "None (Premium Customer)" 
            : "$" + String.format(java.util.Locale.US, "%,.2f", minimumBalance);
        String accountDetails = super.getAccountDetails();
        // Account's formatting contract is not yet specified.
        //@ assume java.util.Locale.getDefault() != null;
        return accountDetails +
               "\n  Interest Rate: " + String.format(java.util.Locale.US, "%.1f%%", interestRate * 100) + " annual" +
               "\n  Minimum Balance: " + minBalanceInfo;
    }
}
