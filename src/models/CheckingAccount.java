package models;

import models.enums.AccountType;
import models.enums.CustomerType;
import models.exceptions.InsufficientfundsException;
import models.exceptions.InvalidAmountException;
import models.exceptions.OverdraftExceededException;

// import java.util.concurrent.locks.Lock;

public class CheckingAccount extends Account{
    private double overdraftLimit;
    private double monthlyFee;
    private final Object withdrawLock = new Object();
    private final Object depositLock = new Object();
//    private Lock lock = new ReentrantLock();


    public CheckingAccount(String accountNumber, Customer accountHolder, double initialDeposit) {
        super(accountNumber, AccountType.CHECKING, accountHolder, initialDeposit);
        this.overdraftLimit = 1000.0;
        this.monthlyFee = 10.0;
    }
    
    public double getOverdraftLimit() {
        return overdraftLimit;
    }
    
    public void setOverdraftLimit(double overdraftLimit) {
        this.overdraftLimit = overdraftLimit;
    }
    
    public double getMonthlyFee() {
        return monthlyFee;
    }
    
    public void setMonthlyFee(double monthlyFee) {
        this.monthlyFee = monthlyFee;
    }

    @Override
    public String getAccountType() {
        return "Checking";
    }
    
    @Override
    public void displayAccountDetails() {
        System.out.println(getAccountDetails());
    }

    @Override
    public String getCreationMessage() {
        return super.getCreationMessage() +
               "\n   Overdraft Limit: $" + String.format(java.util.Locale.US, "%.2f", overdraftLimit) +
               "\n   Monthly Fee: $" + String.format(java.util.Locale.US, "%.2f", monthlyFee);
    }

    @Override
    public void deposit(double amount) throws InvalidAmountException {
        synchronized (depositLock) {
            if (amount <= 0) {
                throw new InvalidAmountException("Deposit amount must be positive.");
            }
            checkTransactionLimit(amount);
            setBalance(getBalance() + amount);
        }
    }

    @Override
    public void withdraw(double amount) throws InvalidAmountException, InsufficientfundsException, OverdraftExceededException {
        synchronized (withdrawLock) {
            if (amount <= 0) {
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
    
    public void applyMonthlyFee() {
        // Premium customers have fees waived
        if (getAccountHolder().getCustomerType() == CustomerType.PREMIUM) {
            System.out.println("✓ Monthly fee waived for Premium customer");
            return;
        }
        
        setBalance(getBalance() - monthlyFee);
        System.out.println("✓ Monthly fee charged: $" + String.format(java.util.Locale.US, "%.2f", monthlyFee));
    }

    @Override
    public String getAccountDetails(){
        String feeInfo = (getAccountHolder().getCustomerType() == CustomerType.PREMIUM) 
            ? "Waived (Premium Customer)" 
            : "$" + String.format(java.util.Locale.US, "%.2f", monthlyFee);
        return super.getAccountDetails() +
               "\n  Overdraft Limit: $" + String.format(java.util.Locale.US, "%,.2f", overdraftLimit) +
               "\n  Monthly Fee: " + feeInfo;
    }
}
