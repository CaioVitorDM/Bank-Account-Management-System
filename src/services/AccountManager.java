package services;

import java.util.ArrayList;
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
    //@ public invariant accountsMap instanceof HashMap;
     //@ spec_public
    private final FileOperations fileOps = new FileOperations();

    //@ public invariant accountsMap != null;
    //@ public invariant ((HashMap<String, Account>)accountsMap).entryValues.length == accountsMap._size && 0 <= accountsMap._size;
    //@ public invariant !accountsMap.nullPresent;
    /*@ public invariant (\forall \bigint i; 0 <= i && i < ((HashMap<String, Account>)accountsMap).entryValues.length;
      @     ((HashMap<String, Account>)accountsMap).entryValues[i] != null && ((HashMap<String, Account>)accountsMap).entryValues[i].customer != null
      @     && \invariant_for(((HashMap<String, Account>)accountsMap).entryValues[i]));
      @*/

    /*@ public normal_behavior
      @ requires 0 <= n && n <= entries.length;
      @ reads entries[0 .. n-1].balance;
      @ ensures n == 0 ==> \result == 0.0;
      @ ensures n > 0 && entries[n-1] == null ==>
      @     (\result == balancePrefix(entries, n-1)
      @      || (Double.isNaN(\result) && Double.isNaN(balancePrefix(entries, n-1))));
      @ ensures n > 0 && entries[n-1] != null ==>
      @     (\result == balancePrefix(entries, n-1) + entries[n-1].balance
      @      || (Double.isNaN(\result)
      @          && Double.isNaN(balancePrefix(entries, n-1) + entries[n-1].balance)));
      @ measured_by n;
      @ model public static spec_pure double balancePrefix(\seq<Account> entries, int n);
      @*/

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
    @   ensures accountsMap.get(account.accountNumber) == account;
    @   ensures accountsMap.modelMap == \old(accountsMap.modelMap).put(account.accountNumber.uniqueHash, account);
    @   ensures accountsMap.keys == \old(accountsMap.keys).add(account.accountNumber.uniqueHash);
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
    @   ensures accountsMap.get(account.accountNumber) == account;
    @   ensures accountsMap.modelMap == \old(accountsMap.modelMap).put(account.accountNumber.uniqueHash, account);
    @   ensures accountsMap.keys == \old(accountsMap.keys).add(account.accountNumber.uniqueHash);
    @   ensures accountsMap.get(account.getAccountNumber()) == account;
    @*/
    public void addAccount(Account account, boolean writeToFile) {
        ((HashMap<String, Account>)accountsMap).put(account.getAccountNumber(), account);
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
    @           ==> \result == ((HashMap<String, Account>)accountsMap).entryValues[index];
    @   assignable \nothing;
    @   ensures index < 0 || index >= accountsMap.size()
    @           ==> \result == null;
    @*/
    /*@ nullable */
    public Account getAccountByIndex(int index) {
        List<Account> accountsList = new ArrayList<>(((HashMap<String, Account>)accountsMap).values());
        if (index >= 0 && index < accountsList.size()) {
            return accountsList.get(index);
        }
        return null;
    }
    
    /*@ private behavior
      @ assignable \nothing;
      @ ensures \result != null && \fresh(\result) && \result.size() >= 0;
      @*/
    private /*@ pure @*/ List<String> getSortedAccountKeys() {
        ArrayList<String> keys = new ArrayList<>(((HashMap<String, Account>)accountsMap).keySet());
        keys.sort(new AccountKeyComparator());
        return keys;
    }

    //@ assignable System.out.outputText, System.out.endsInNewLine;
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

        List<String> sortedKeys = getSortedAccountKeys();
        int i = 0;
        /*@ loop_invariant 0 <= i && i <= sortedKeys.size();
          @ loop_writes i, System.out.outputText, System.out.endsInNewLine;
          @ decreases sortedKeys.size() - i;
          @*/
        while (i < sortedKeys.size()) {
            String key = sortedKeys.get(i);
            /*@ nullable */
            Account account = accountsMap.get(key);
            if (account != null) {
                System.out.println(account.getAccountSummary());
                System.out.println("─".repeat(85));
            }
            i++;
        }

        System.out.println("\nTotal Accounts: " + accountsMap.size());
        System.out.println("Total Bank Balance: $" + String.format("%,.2f", getTotalBalance()));
    }
    
    /*@ public normal_behavior
    @   assignable \nothing;
    @   ensures \result == balancePrefix(((HashMap<String, Account>)accountsMap).entryValues, accountsMap.size())
    @       || (Double.isNaN(\result)
    @           && Double.isNaN(balancePrefix(((HashMap<String, Account>)accountsMap).entryValues, accountsMap.size())));
    @ pure
    @*/
    public double getTotalBalance() {
        List<Account> accounts = getAllAccounts();
        double total = 0.0;
        int i = 0;
        /*@ loop_invariant 0 <= i && i <= accounts.size();
          @ loop_invariant total == balancePrefix(((HashMap<String, Account>)accountsMap).entryValues, i)
          @     || (Double.isNaN(total) && Double.isNaN(balancePrefix(((HashMap<String, Account>)accountsMap).entryValues, i)));
          @ loop_writes i, total;
          @ decreases accounts.size() - i;
          @*/
        while (i < accounts.size()) {
            /*@ nullable @*/ Account account = accounts.get(i);
            if (account != null) total += account.getBalance();
            i++;
        }
        //@ assert accounts.values == ((HashMap<String, Account>)accountsMap).entryValues;
        //@ assert accounts.size() == accountsMap.size();
        return total;
    }

    /**
     * Transfer funds from one account to another.
     * On a checked banking exception or RuntimeException, both in-memory balances
     * are restored from snapshots. File writes are not transactional: an I/O
     * failure can leave persistence out of sync (FileOperations also swallows
     * IOException). The JML proof covers sequential in-memory behavior only.
     * @param fromAccountNumber Source account number
     * @param toAccountNumber Destination account number
     * @param amount Amount to transfer
     * @throws InvalidAmountException If amount is invalid
     * @throws InsufficientfundsException If source account has insufficient funds
     * @throws OverdraftExceededException If withdrawal would exceed overdraft limit
     * @throws IllegalArgumentException If either account is not found or if attempting self-transfer
     */
    /*@ public exceptional_behavior
    @   requires fromAccountNumber != null && toAccountNumber != null;
    @   requires !Double.isFinite(amount) || amount <= 0;
    @   assignable \nothing;
    @   signals_only InvalidAmountException;
    @ also
    @ public exceptional_behavior
    @   requires fromAccountNumber != null && toAccountNumber != null;
    @   requires Double.isFinite(amount) && amount > 0;
    @   requires accountsMap.get(fromAccountNumber) == null
    @       || accountsMap.get(toAccountNumber) == null
    @       || accountsMap.get(fromAccountNumber) == accountsMap.get(toAccountNumber);
    @   assignable \nothing;
    @   signals_only IllegalArgumentException;
    @ also
    @ public behavior
    @   requires fromAccountNumber != null && toAccountNumber != null;
    @   requires Double.isFinite(amount) && amount > 0;
    @   requires accountsMap.get(fromAccountNumber) != null;
    @   requires accountsMap.get(toAccountNumber) != null;
    @   requires accountsMap.get(fromAccountNumber) != accountsMap.get(toAccountNumber);
    @   assignable accountsMap.get(fromAccountNumber).balance,
    @       accountsMap.get(toAccountNumber).balance, System.out.outputText;
    @   ensures accountsMap.get(fromAccountNumber).balance
    @       == \old(accountsMap.get(fromAccountNumber).balance) - amount;
    @   ensures accountsMap.get(toAccountNumber).balance
    @       == \old(accountsMap.get(toAccountNumber).balance) + amount;
    @   signals (Exception e)
    @       accountsMap.get(fromAccountNumber).balance
    @           == \old(accountsMap.get(fromAccountNumber).balance)
    @       && accountsMap.get(toAccountNumber).balance
    @           == \old(accountsMap.get(toAccountNumber).balance);
    @   signals_only InvalidAmountException, InsufficientfundsException,
    @       OverdraftExceededException, RuntimeException;
    @*/
    public void transfer(String fromAccountNumber, String toAccountNumber, double amount)
            throws InvalidAmountException, OverdraftExceededException, InsufficientfundsException {

        // Validate amount
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new InvalidAmountException("Transfer amount must be positive and finite.");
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
                // Restore snapshots, never the inverse arithmetic operation:
                // (balance - amount) + amount need not equal balance for double.
                double sourceBalance = fromAccount.getBalance();
                double destinationBalance = toAccount.getBalance();
                try {
                    fromAccount.withdraw(amount);
                    toAccount.deposit(amount);
                    fileOps.updateAccountBalance(fromAccount);
                    fileOps.updateAccountBalance(toAccount);
                } catch (InvalidAmountException | InsufficientfundsException
                         | OverdraftExceededException | RuntimeException e) {
                    fromAccount.setBalance(sourceBalance);
                    toAccount.setBalance(destinationBalance);
                    throw e;
                }
            }
        }

    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result instanceof AccountQueryResult && \fresh(\result);
      @ ensures ((AccountQueryResult)\result).input == \old(((HashMap<String, Account>)accountsMap).entryValues);
      @ ensures (\forall int k; 0 <= k && k < ((AccountQueryResult)\result).input.length;
      @     ((AccountQueryResult)\result).inputKeys[k] != null
      @     && accountsMap.get(((AccountQueryResult)\result).inputKeys[k]) == ((AccountQueryResult)\result).input[k]);
      @ ensures (\forall int i, j; 0 <= i && i < j && j < ((AccountQueryResult)\result).inputKeys.length;
      @     !((AccountQueryResult)\result).inputKeys[i].equals(((AccountQueryResult)\result).inputKeys[j]));
      @ ensures ((AccountQueryResult)\result).matches(((AccountQueryResult)\result).input.length);
      @ ensures (\forall int k; 0 <= k && k < ((AccountQueryResult)\result).input.length;
      @     ((AccountQueryResult)\result).accepted[k] == AccountQueryResult.selected(
      @         ((AccountQueryResult)\result).input[k], 1, accountType, 0, 0));
      @ ensures (\forall int k; 0 <= k && k < \result.size()-1;
      @     AccountQueryResult.precedes(\result.values[k], ((AccountQueryResult)\result).registeredKeys[k],
      @         \result.values[k+1], ((AccountQueryResult)\result).registeredKeys[k+1], 1));
      @ signals_only RuntimeException;
      @*/
    public /*@ pure @*/ List<Account> filterAccountsByType(String accountType) {
        return AccountQueryResult.select((HashMap<String, Account>)accountsMap, 1, accountType, 0, 0);
    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result instanceof AccountQueryResult && \fresh(\result);
      @ ensures ((AccountQueryResult)\result).input == \old(((HashMap<String, Account>)accountsMap).entryValues);
      @ ensures (\forall int k; 0 <= k && k < ((AccountQueryResult)\result).input.length;
      @     ((AccountQueryResult)\result).inputKeys[k] != null
      @     && accountsMap.get(((AccountQueryResult)\result).inputKeys[k]) == ((AccountQueryResult)\result).input[k]);
      @ ensures (\forall int i, j; 0 <= i && i < j && j < ((AccountQueryResult)\result).inputKeys.length;
      @     !((AccountQueryResult)\result).inputKeys[i].equals(((AccountQueryResult)\result).inputKeys[j]));
      @ ensures ((AccountQueryResult)\result).matches(((AccountQueryResult)\result).input.length);
      @ ensures (\forall int k; 0 <= k && k < ((AccountQueryResult)\result).input.length;
      @     ((AccountQueryResult)\result).accepted[k] == AccountQueryResult.selected(
      @         ((AccountQueryResult)\result).input[k], 2, "", minBalance, maxBalance));
      @ ensures (\forall int k; 0 <= k && k < \result.size()-1;
      @     AccountQueryResult.precedes(\result.values[k], ((AccountQueryResult)\result).registeredKeys[k],
      @         \result.values[k+1], ((AccountQueryResult)\result).registeredKeys[k+1], 2));
      @ signals_only RuntimeException;
      @*/
    public /*@ pure @*/ List<Account> filterAccountsByBalanceRange(double minBalance, double maxBalance) {
        return AccountQueryResult.select((HashMap<String, Account>)accountsMap, 2, "", minBalance, maxBalance);
    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result instanceof AccountQueryResult && \fresh(\result);
      @ ensures ((AccountQueryResult)\result).input == \old(((HashMap<String, Account>)accountsMap).entryValues);
      @ ensures (\forall int k; 0 <= k && k < ((AccountQueryResult)\result).input.length;
      @     ((AccountQueryResult)\result).inputKeys[k] != null
      @     && accountsMap.get(((AccountQueryResult)\result).inputKeys[k]) == ((AccountQueryResult)\result).input[k]);
      @ ensures (\forall int i, j; 0 <= i && i < j && j < ((AccountQueryResult)\result).inputKeys.length;
      @     !((AccountQueryResult)\result).inputKeys[i].equals(((AccountQueryResult)\result).inputKeys[j]));
      @ ensures ((AccountQueryResult)\result).matches(((AccountQueryResult)\result).input.length);
      @ ensures (\forall int k; 0 <= k && k < ((AccountQueryResult)\result).input.length;
      @     ((AccountQueryResult)\result).accepted[k] == AccountQueryResult.selected(
      @         ((AccountQueryResult)\result).input[k], 3, customerType, 0, 0));
      @ ensures (\forall int k; 0 <= k && k < \result.size()-1;
      @     AccountQueryResult.precedes(\result.values[k], ((AccountQueryResult)\result).registeredKeys[k],
      @         \result.values[k+1], ((AccountQueryResult)\result).registeredKeys[k+1], 3));
      @ signals_only RuntimeException;
      @*/
    public /*@ pure @*/ List<Account> filterAccountsByCustomerType(String customerType) {
        return AccountQueryResult.select((HashMap<String, Account>)accountsMap, 3, customerType, 0, 0);
    }

    /*@ public normal_behavior
    @   assignable \nothing;
    @   ensures accountsMap.size() == 0 ==> \result == 0.0;
    @   ensures accountsMap.size() > 0 ==> (\result == getTotalBalance() / accountsMap.size()
    @       || (Double.isNaN(\result) && Double.isNaN(getTotalBalance() / accountsMap.size())));
    @ pure
    @*/
    public double getAverageBalance() {
        int count = accountsMap.size();
        return count == 0 ? 0.0 : getTotalBalance() / count;
    }

    /*@ public normal_behavior
      @ requires 0 <= n && n <= entries.length;
      @ ensures 0 <= \result && \result <= n;
      @ ensures n == 0 ==> \result == 0;
      @ ensures n > 0 ==> \result == typeCount(entries, n-1, type)
      @     + (entries[n-1] != null && entries[n-1].getAccountType().equalsIgnoreCase(type) ? 1L : 0L);
      @ measured_by n;
      @ model public static spec_pure long typeCount(\seq<Account> entries, int n, String type);
      @*/

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == typeCount(((HashMap<String, Account>)accountsMap).entryValues, accountsMap.size(), accountType);
      @*/
    public /*@ pure @*/ long countAccountsByType(String accountType) {
        List<Account> accounts = getAllAccounts();
        long count = 0;
        int i = 0;
        /*@ loop_invariant 0 <= i && i <= accounts.size();
          @ loop_invariant 0 <= count && count <= i;
          @ loop_invariant count == typeCount(((HashMap<String, Account>)accountsMap).entryValues, i, accountType);
          @ loop_writes i, count;
          @ decreases accounts.size()-i;
          @*/
        while (i < accounts.size()) {
            if (accounts.get(i).getAccountType().equalsIgnoreCase(accountType)) count++;
            i++;
        }
        return count;
    }

    /*@ public normal_behavior
    @   assignable \nothing;
    @   ensures (\result == null) <==> (\forall int i;
    @       0 <= i && i < ((HashMap<String, Account>)accountsMap).entryValues.length; ((HashMap<String, Account>)accountsMap).entryValues[i] == null);
    @   ensures \result != null ==> ((HashMap<String, Account>)accountsMap).entryValues.contains(\result);
    @   ensures \result != null ==> (\forall int i;
    @       0 <= i && i < ((HashMap<String, Account>)accountsMap).entryValues.length && ((HashMap<String, Account>)accountsMap).entryValues[i] != null;
    @       \result.balance >= ((HashMap<String, Account>)accountsMap).entryValues[i].balance);
    @ pure
    @*/
    public /*@ nullable @*/ Account getAccountWithHighestBalance() {
        List<Account> accounts = getAllAccounts();
        int best = -1;
        int i = 0;
        /*@ loop_invariant 0 <= i && i <= accounts.size();
          @ loop_invariant -1 <= best && best < i;
          @ loop_invariant (best == -1) <==> i == 0;
          @ loop_invariant best >= 0 ==> (\forall int j; 0 <= j && j < i;
          @     accounts.values[best].balance >= accounts.values[j].balance);
          @ loop_writes i, best;
          @ decreases accounts.size() - i;
          @*/
        while (i < accounts.size()) {
            Account account = accounts.get(i);
            if (best == -1 || account.getBalance() > accounts.get(best).getBalance()) best = i;
            i++;
        }
        return best == -1 ? null : accounts.get(best);
    }

    /*@ public normal_behavior
    @   assignable \nothing;
    @   ensures (\result == null) <==> (\forall int i;
    @       0 <= i && i < ((HashMap<String, Account>)accountsMap).entryValues.length; ((HashMap<String, Account>)accountsMap).entryValues[i] == null);
    @   ensures \result != null ==> ((HashMap<String, Account>)accountsMap).entryValues.contains(\result);
    @   ensures \result != null ==> (\forall int i;
    @       0 <= i && i < ((HashMap<String, Account>)accountsMap).entryValues.length && ((HashMap<String, Account>)accountsMap).entryValues[i] != null;
    @       \result.balance <= ((HashMap<String, Account>)accountsMap).entryValues[i].balance);
    @ pure
    @*/
    public /*@ nullable @*/ Account getAccountWithLowestBalance() {
        List<Account> accounts = getAllAccounts();
        int best = -1;
        int i = 0;
        /*@ loop_invariant 0 <= i && i <= accounts.size();
          @ loop_invariant -1 <= best && best < i;
          @ loop_invariant (best == -1) <==> i == 0;
          @ loop_invariant best >= 0 ==> (\forall int j; 0 <= j && j < i;
          @     accounts.values[best].balance <= accounts.values[j].balance);
          @ loop_writes i, best;
          @ decreases accounts.size() - i;
          @*/
        while (i < accounts.size()) {
            Account account = accounts.get(i);
            if (best == -1 || account.getBalance() < accounts.get(best).getBalance()) best = i;
            i++;
        }
        return best == -1 ? null : accounts.get(best);
    }

    /*@ public normal_behavior
    @   assignable \nothing;
    @   ensures \result != null && \fresh(\result);
    @   ensures \result.size() == accountsMap.size() && \result.size() >= 0;
    @   ensures \result.values == \old(((HashMap<String, Account>)accountsMap).entryValues);
    @   ensures (\forall int i; 0 <= i && i < \result.size();
    @       \result.values[i] != null && \result.values[i].customer != null
    @       && \invariant_for(\result.values[i]));
    @ pure
    @*/
    public List<Account> getAllAccounts() {
        return new ArrayList<>(((HashMap<String, Account>)accountsMap).values());
    }
}
