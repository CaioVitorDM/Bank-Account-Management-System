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
      @ assignable \everything;
      @ ensures modeledInterestRate == 0.035;
      @ ensures modeledMinimumBalance == 500.0;
      @*/
    public SavingsAccount(String accountNumber, Customer accountHolder, double initialDeposit) {
        super(accountNumber, AccountType.SAVINGS, accountHolder, initialDeposit);
        this.interestRate = 0.035; // 3.5%
        this.minimumBalance = 500.0;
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
      @ assignable \everything;
      @ ensures !(amount <= 0.0);
      @ signals_only InvalidAmountException, RuntimeException;
      @*/
    @Override
    public  void deposit(double amount) throws InvalidAmountException {
        synchronized (this){
            if (amount <= 0) {
                throw new InvalidAmountException("Deposit amount must be positive.");
            }
            checkTransactionLimit(amount);
            setBalance(getBalance() + amount);
        }
    }

    /*@ also
      @ public behavior
      @ assignable \everything;
      @ ensures !(amount <= 0.0);
      @ signals_only InvalidAmountException, InsufficientfundsException, RuntimeException;
      @*/
    @Override
    public synchronized void withdraw(double amount) throws InsufficientfundsException, InvalidAmountException, OverdraftExceededException {
        if (amount <= 0) {
            throw new InvalidAmountException("Withdrawal amount must be positive.");
        }

        checkTransactionLimit(amount);

        double currentBalance = getBalance();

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
            setBalance(balanceAfterWithdrawal);
        }
    }

    /*@ private behavior
      @ assignable \everything;
      @ ensures !(\result < minimumBalance);
      @ ensures \result == currentBalance - amount
      @      || (Double.isNaN(\result) && Double.isNaN(currentBalance - amount));
      @ signals_only InsufficientfundsException, RuntimeException;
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

    public double calculateInterest() {
        return getBalance() * (interestRate / 12);
    }
    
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
