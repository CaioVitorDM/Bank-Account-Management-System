package services;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import models.Account;
import models.exceptions.InsufficientfundsException;
import models.exceptions.InvalidAmountException;
import models.exceptions.OverdraftExceededException;
import utils.FileOperations;

public class AccountManager {
    //@ spec_public
    private final Map<String, Account> accountsMap;
     //@ spec_public
    private final FileOperations fileOps = new FileOperations();

    //@ public invariant accountsMap != null;

    /*@ public normal_behavior
    @   ensures this.accountsMap.isEmpty();
    @*/
    public AccountManager() {
        this.accountsMap = new HashMap<>();
    }

    /*@ public normal_behavior
    @   requires accountsMap.size() < Integer.MAX_VALUE;
    @   ensures \result != null;
    @   ensures \result.startsWith("ACC");
    @   pure
    @*/
    public String generateAccountNumber() {
        return "ACC" + String.format("%03d", accountsMap.size() + 1);
    }
    
    /*@ public normal_behavior
    @   requires account != null;
    @   requires \invariant_for(account);
    @   assignable accountsMap.objectState, System.out.outputText;
    @   ensures accountsMap.containsKey(account.getAccountNumber());
    @*/
    public void addAccount(Account account) {
        addAccount(account, true);
    }

    /**
     * Add account with optional file write
     * @param account Account to add
     * @param writeToFile Whether to write to file (false when loading from file)
     */
    /*@ public normal_behavior
    @   requires account != null;
    @   requires \invariant_for(account);
    @   assignable accountsMap.objectState, System.out.outputText;
    @   ensures accountsMap.containsKey(account.getAccountNumber());
    @   ensures accountsMap.get(account.getAccountNumber()) == account;
    @*/
    public void addAccount(Account account, boolean writeToFile) {
        accountsMap.put(account.getAccountNumber(), account);
        if (writeToFile) {
            fileOps.writeAccountToFile(account);
        }
    }
    
    /*@ public normal_behavior
    @   requires accountNumber != null;
    @   ensures \result == accountsMap.get(accountNumber);
    @   ensures \result != null ==> \invariant_for(\result);
    @   pure
    @*/
    /*@ nullable */
    public Account findAccount(String accountNumber) {
        return accountsMap.get(accountNumber);
    }
    
    /*@ public normal_behavior
    @   ensures \result == accountsMap.size();
    @   pure
    @*/
    public int getAccountCount() {
        return accountsMap.size();
    }
    
    /*@ public normal_behavior
    @   requires true;
    @   ensures index >= 0 && index < accountsMap.size()
    @           ==> \result != null;
    @   ensures index < 0 || index >= accountsMap.size()
    @           ==> \result == null;
    @*/
    /*@ nullable */
    public Account getAccountByIndex(int index) {
        List<Account> accountsList = new ArrayList<>(accountsMap.values());
        if (index >= 0 && index < accountsList.size()) {
            return accountsList.get(index);
        }
        return null;
    }
    
    //@ assignable \everything;
    public void viewAllAccounts() {
        if (accountsMap.isEmpty()) {
            System.out.println("No accounts found.");
            return;
        }

        System.out.println("\nACCOUNT LISTING");
        System.out.println("─".repeat(85));
        System.out.printf("%-10s | %-20s | %-10s | %-15s | %-10s%n",
                "ACC NO", "CUSTOMER NAME", "TYPE", "BALANCE", "STATUS");
        System.out.println("─".repeat(85));

        List<String> sortedKeys = new ArrayList<>(accountsMap.keySet());
        sortedKeys.sort(Comparator.naturalOrder());
        /*@ loop_invariant true;
          @ loop_writes \everything;
          @*/
        for (String key : sortedKeys) {
            /*@ nullable */
            Account account = accountsMap.get(key);
            if (account != null) {
                System.out.println(account.getAccountSummary());
                System.out.println("─".repeat(85));
            }
        }

        System.out.println("\nTotal Accounts: " + accountsMap.size());
        System.out.println("Total Bank Balance: $" + String.format("%,.2f", getTotalBalance()));
    }
    
    /*@ public normal_behavior
    @   assignable \nothing;
    @   pure
    @*/
    public double getTotalBalance() {
        double total = 0.0;

        for (String key : accountsMap.keySet()) {
             /*@ nullable */
            Account account = accountsMap.get(key);

            if (account != null) {
                total += account.getBalance();
            }
        }

        return total;
    }
    
    /**
     * Transfer funds from one account to another
     * @param fromAccountNumber Source account number
     * @param toAccountNumber Destination account number
     * @param amount Amount to transfer
     * @throws InvalidAmountException If amount is invalid
     * @throws InsufficientfundsException If source account has insufficient funds
     * @throws OverdraftExceededException If withdrawal would exceed overdraft limit
     * @throws IllegalArgumentException If either account is not found or if attempting self-transfer
     */
    /*@ public behavior
    @   requires fromAccountNumber != null && toAccountNumber != null;
    @   assignable \everything;
    @   signals_only InvalidAmountException, IllegalArgumentException, InsufficientfundsException, OverdraftExceededException;
    @*/
    public void transfer(String fromAccountNumber, String toAccountNumber, double amount)
            throws InvalidAmountException, OverdraftExceededException, InsufficientfundsException {

        // Validate amount
        if (amount <= 0 || Double.isNaN(amount)) {
            throw new InvalidAmountException("Transfer amount must be positive.");
        }

        // Validate accounts
        if (fromAccountNumber.equals(toAccountNumber)) {
            throw new IllegalArgumentException("Cannot transfer to the same account.");
        }

        /*@ nullable */
        Account fromAccount = findAccount(fromAccountNumber);
        /*@ nullable */
        Account toAccount = findAccount(toAccountNumber);

        if (fromAccount == null) {
            throw new IllegalArgumentException("Source account not found: " + fromAccountNumber);
        }

        if (toAccount == null) {
            throw new IllegalArgumentException("Destination account not found: " + toAccountNumber);
        }

        if (fromAccount == toAccount) {
            throw new IllegalArgumentException("Cannot transfer to the same account.");
        }

        Account first = fromAccountNumber.compareTo(toAccountNumber) < 0 ? fromAccount : toAccount;
        Account second = first == fromAccount ? toAccount : fromAccount;

        synchronized (first) {
            synchronized (second) {
                fromAccount.withdraw(amount);
                try {
                    toAccount.deposit(amount);
                } catch (InvalidAmountException | RuntimeException e) {
                    fromAccount.setBalance(fromAccount.getBalance() + amount);
                    throw e;
                }
            }
        }

        fileOps.updateAccountBalance(fromAccount);
        fileOps.updateAccountBalance(toAccount);
    }

    /*@ public normal_behavior
    @   requires accountType != null;
    @   ensures \result != null;
    @   assignable \nothing;
    @ pure
    @*/
    public List<Account> filterAccountsByType(String accountType) {
        List<Account> result = new ArrayList<>();
        List<String> sortedKeys = new ArrayList<>(accountsMap.keySet());
        sortedKeys.sort(Comparator.naturalOrder());
        /*@ loop_invariant result != null;
          @ loop_writes \everything;
          @*/
        for (String key : sortedKeys) {
            /*@ nullable */
            Account account = accountsMap.get(key);
            if (account != null && account.getAccountType().equalsIgnoreCase(accountType)) {
                result.add(account);
            }
        }
        return result;
    }

    //@ ensures \result != null;
    //@ assignable \everything;
    public List<Account> filterAccountsByBalanceRange(double minBalance, double maxBalance) {
        List<Account> result = new ArrayList<>();
        /*@ loop_invariant result != null;
          @ loop_writes \everything;
          @*/
        for (String key : accountsMap.keySet()) {
            /*@ nullable */
            Account account = accountsMap.get(key);
            if (account != null && account.getBalance() >= minBalance && account.getBalance() <= maxBalance) {
                result.add(account);
            }
        }
        result.sort(Comparator.comparingDouble(Account::getBalance).reversed());
        return result;
    }

    /*@ public normal_behavior
    @   requires customerType != null;
    @   ensures \result != null;
    @   assignable \nothing;
    @ pure
    @*/
    public List<Account> filterAccountsByCustomerType(String customerType) {
        List<Account> result = new ArrayList<>();
        List<String> sortedKeys = new ArrayList<>(accountsMap.keySet());
        sortedKeys.sort(Comparator.naturalOrder());
        /*@ loop_invariant result != null;
          @ loop_writes \everything;
          @*/
        for (String key : sortedKeys) {
            /*@ nullable */
            Account account = accountsMap.get(key);
            if (account != null && account.getCustomer().getCustomerType().toString().equalsIgnoreCase(customerType)) {
                result.add(account);
            }
        }
        return result;
    }

    /*@ public normal_behavior
    @   requires accountsMap != null;
    @   ensures accountsMap.isEmpty() ==> \result == 0.0;
    @   pure
    @*/
    public double getAverageBalance() {
        if (accountsMap.isEmpty()) {
            return 0.0;
        }

        double total = 0.0;
        int count = 0;

        //@ loop_invariant 0 <= count && count <= \index;
        for (String key : accountsMap.keySet()) {
            /*@ nullable */
            Account account = accountsMap.get(key);
            if (account != null) {
                total += account.getBalance();
                count++;
            }
        }

        return count == 0 ? 0.0 : total / count;
    }

    /*@ public normal_behavior
    @   requires accountType != null;
    @   ensures \result >= 0;
    @   assignable \nothing;
    @ pure
    @*/
    public long countAccountsByType(String accountType) {
        long count = 0;
        /*@ loop_invariant count >= 0 && count <= \count;
          @ loop_writes count;
          @*/
        for (String key : accountsMap.keySet()) {
            /*@ nullable */
            Account account = accountsMap.get(key);
            if (account != null && account.getAccountType().equalsIgnoreCase(accountType)) {
                count++;
            }
        }
        return count;
    }

    /*@ public normal_behavior
    @   assignable \nothing;
    @   ensures \result != null ==> \invariant_for(\result);
    @ pure
    @*/
    /*@ nullable */
    public Account getAccountWithHighestBalance() {
        /*@ nullable */
        String bestKey = null;
        double bestBalance = Double.NEGATIVE_INFINITY;
        /*@ loop_invariant true;
          @ loop_writes bestKey, bestBalance;
          @*/
        for (String key : accountsMap.keySet()) {
            /*@ nullable */
            Account account = accountsMap.get(key);
            if (account != null && (bestKey == null || account.getBalance() > bestBalance)) {
                bestKey = key;
                bestBalance = account.getBalance();
            }
        }
        return bestKey == null ? null : accountsMap.get(bestKey);
    }

    /*@ public normal_behavior
    @   assignable \nothing;
    @   ensures \result != null ==> \invariant_for(\result);
    @ pure
    @*/
    /*@ nullable */
    public Account getAccountWithLowestBalance() {
        /*@ nullable */
        String bestKey = null;
        double bestBalance = Double.POSITIVE_INFINITY;
        /*@ loop_invariant true;
          @ loop_writes bestKey, bestBalance;
          @*/
        for (String key : accountsMap.keySet()) {
            /*@ nullable */
            Account account = accountsMap.get(key);
            if (account != null && (bestKey == null || account.getBalance() < bestBalance)) {
                bestKey = key;
                bestBalance = account.getBalance();
            }
        }
        return bestKey == null ? null : accountsMap.get(bestKey);
    }

    /*@ public normal_behavior
    @   ensures \result != null;
    @   assignable \nothing;
    @ pure
    @*/
    public List<Account> getAllAccounts() {
        return new ArrayList<>(accountsMap.values());
    }
}
