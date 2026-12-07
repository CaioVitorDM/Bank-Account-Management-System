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

    /*@ public normal_behavior
      @ requires initialDeposit >= 0 && Double.isFinite(initialDeposit);
      @ requires accountCounter < Integer.MAX_VALUE;
      @ requires \invariant_for(accountHolder);
      @ assignable accountCounter;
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
      @ ensures \result == "Savings";
      @ reads \nothing;
      @*/
    @Override
    public /*@ no_state @*/ String getAccountType() {
        return "Savings";
    }
    
    @Override
    public void displayAccountDetails() {
        System.out.println(getAccountDetails());
    }

    /*@ also
      @ public behavior
      @ assignable \nothing;
      @ ensures \result != null;
      @ signals_only RuntimeException;
      @*/
    @Override
    public /*@ pure @*/ String getCreationMessage(){
        String creationMessage = super.getCreationMessage();
        return creationMessage +
                "\n   Interest Rate: " + String.format(java.util.Locale.US, "%.1f%%", interestRate * 100) +
                "\n   Minimum Balance: $" + String.format(java.util.Locale.US, "%.2f", minimumBalance);
    }

    /** Whether a deposit can complete without changing any other account state. */
    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result <==> (Double.isFinite(amount) && amount > 0
      @     && amount <= customer.getTransactionLimit()
      @     && Double.isFinite(balance + amount));
      @*/
    public /*@ spec_pure @*/ boolean canDeposit(double amount) {
        return Double.isFinite(amount) && amount > 0
                && amount <= getCustomer().getTransactionLimit()
                && Double.isFinite(getBalance() + amount);
    }

    /*@ also
      @ public normal_behavior
      @ requires canDeposit(amount);
      @ assignable balance;
      @ ensures balance == \old(balance) + amount;
      @ also
      @ public exceptional_behavior
      @ requires !canDeposit(amount);
      @ assignable \nothing;
      @ signals (InvalidAmountException e) balance == \old(balance);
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
      @ public normal_behavior
      @ requires Double.isFinite(amount) && amount > 0;
      @ requires amount <= customer.getTransactionLimit() && Double.isFinite(balance);
      @ requires customer.getCustomerType() == CustomerType.PREMIUM
      @     ? amount <= balance
      @     : !(balance - amount < modeledMinimumBalance) && Double.isFinite(balance - amount);
      @ assignable balance;
      @ ensures balance == \old(balance) - amount;
      @ also
      @ public exceptional_behavior
      @ requires !Double.isFinite(amount) || amount <= 0
      @     || amount > customer.getTransactionLimit() || !Double.isFinite(balance)
      @     || (customer.getCustomerType() != CustomerType.PREMIUM
      @         && !(balance - amount < modeledMinimumBalance)
      @         && !Double.isFinite(balance - amount));
      @ assignable \nothing;
      @ signals_only InvalidAmountException;
      @ also
      @ public exceptional_behavior
      @ requires Double.isFinite(amount) && amount > 0;
      @ requires amount <= customer.getTransactionLimit() && Double.isFinite(balance);
      @ requires customer.getCustomerType() == CustomerType.PREMIUM
      @     ? amount > balance : balance - amount < modeledMinimumBalance;
      @ assignable \nothing;
      @ signals_only InsufficientfundsException;
      @*/
    @Override
    public synchronized void withdraw(double amount) throws InsufficientfundsException, InvalidAmountException, OverdraftExceededException {
        // Keep the withdrawal policy fixed across formatting/library calls.
        final CustomerType customerType = getAccountHolder().getCustomerType();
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

        String message = "Insufficient funds! Available balance: $" + String.format(java.util.Locale.US, "%.2f", currentBalance) +
                ", Requested: $" + String.format(java.util.Locale.US, "%.2f", amount);
        if (customerType == CustomerType.PREMIUM) {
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
    
    /*@ public normal_behavior
      @ assignable balance, System.out.outputText, System.err.outputText;
      @ ensures \old(canDeposit(calculateInterest()))
      @     ==> balance == \old(balance) + \old(calculateInterest());
      @ ensures !\old(canDeposit(calculateInterest())) ==> balance == \old(balance);
      @*/
    public void applyMonthlyInterest() {
        double monthlyInterest = calculateInterest();
        try {
            deposit(monthlyInterest);
            System.out.println("✓ Monthly interest applied: $" + String.format(java.util.Locale.US, "%.2f", monthlyInterest));
        } catch (InvalidAmountException e) {
            System.err.println("Failed to apply monthly interest: " + e.getMessage());
        }
    }

    /*@ also
      @ public behavior
      @ assignable \nothing;
      @ ensures \result != null;
      @ signals_only RuntimeException;
      @*/
    @Override
    public /*@ pure @*/ String getAccountDetails(){
        CustomerType customerType = getAccountHolder().getCustomerType();
        String minBalanceInfo = (customerType == CustomerType.PREMIUM)
            ? "None (Premium Customer)" 
            : "$" + String.format(java.util.Locale.US, "%,.2f", minimumBalance);
        String accountDetails = super.getAccountDetails();
        return accountDetails +
               "\n  Interest Rate: " + String.format(java.util.Locale.US, "%.1f%%", interestRate * 100) + " annual" +
               "\n  Minimum Balance: " + minBalanceInfo;
    }
}
