package services;

import models.Transaction;
import models.enums.TransactionType;
import utils.FileOperations;

import java.util.*;

public class TransactionManager {
//    private Transaction[] transactions;

    private final /*@ spec_public @*/ Map<String, List<Transaction>> transactionsMap;
    private /*@ spec_public @*/ int transactionCount;
    private final FileOperations fileOps = new FileOperations();

    /*@ public invariant transactionsMap != null;
      @ initially transactionsMap != null && transactionCount == 0;
      @*/

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures transactionsMap.isEmpty();
      @ ensures transactionsMap != null;
      @ ensures transactionCount == 0;
      @*/
    public TransactionManager() {
        this.transactionsMap = new HashMap<>();
        this.transactionCount = 0;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures currentCount == Integer.MAX_VALUE
      @      ==> \result == Integer.MIN_VALUE;
      @ ensures currentCount != Integer.MAX_VALUE
      @      ==> \result == currentCount + 1;
      @*/
    private /*@ spec_public spec_pure @*/ int nextTransactionCount(int currentCount) {
        if (currentCount == Integer.MAX_VALUE) {
            return Integer.MIN_VALUE;
        }
        return currentCount + 1;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result != null && \result.startsWith("TXN");
      @*/
    public /*@ pure @*/ String generateTransactionId() {
        int nextCount = nextTransactionCount(transactionCount);
        String sequence = Integer.toString(nextCount);
        if (nextCount < 0 && sequence.length() == 2) {
            return "TXN-0" + sequence.charAt(1);
        }
        if (sequence.length() == 1) {
            return "TXN00" + sequence;
        }
        if (sequence.length() == 2) {
            return "TXN0" + sequence;
        }
        return "TXN" + sequence;
    }

    /*@ public normal_behavior
      @ ensures \result <==> after.length == before.length + 1
      @     && after[before.length] == transaction
      @     && (\forall int k; 0 <= k && k < before.length; after[k] == before[k]);
      @ model public static no_state boolean isAppend(\seq<Transaction> before, \seq<Transaction> after, Transaction transaction);
      @*/

    /*@ public behavior
      @ requires transaction != null && transaction.account != null;
      @ requires \invariant_for(transaction.account);
      @ assignable transactionsMap.objectState, transactionCount, System.out.outputText;
      @ ensures transactionCount == nextTransactionCount(\old(transactionCount));
      @ ensures transactionsMap.get(transaction.account.accountNumber) != null;
      @ ensures isAppend(\old(transactionsMap.get(transaction.account.accountNumber)) == null
      @       ? \seq.<Transaction>empty() : \old(transactionsMap.get(transaction.account.accountNumber).values),
      @       transactionsMap.get(transaction.account.accountNumber).values, transaction);
      @ ensures transactionsMap.get(transaction.account.accountNumber) != null && transactionsMap.modelMap == \old(transactionsMap.modelMap).put(transaction.account.accountNumber.uniqueHash, transactionsMap.get(transaction.account.accountNumber));
      @ ensures transactionsMap.keys == \old(transactionsMap.keys).add(transaction.account.accountNumber.uniqueHash);
      @ signals (RuntimeException e) transactionCount == nextTransactionCount(\old(transactionCount))
      @     && transactionsMap.get(transaction.account.accountNumber) != null
      @     && isAppend(\old(transactionsMap.get(transaction.account.accountNumber)) == null
      @       ? \seq.<Transaction>empty() : \old(transactionsMap.get(transaction.account.accountNumber).values),
      @       transactionsMap.get(transaction.account.accountNumber).values, transaction);
      @ signals (RuntimeException e) transactionsMap.get(transaction.account.accountNumber) != null && transactionsMap.modelMap == \old(transactionsMap.modelMap).put(transaction.account.accountNumber.uniqueHash, transactionsMap.get(transaction.account.accountNumber))
      @     && transactionsMap.keys == \old(transactionsMap.keys).add(transaction.account.accountNumber.uniqueHash);
      @ signals_only RuntimeException;
      @ also public exceptional_behavior
      @ requires transaction == null || transaction.account == null;
      @ assignable \nothing;
      @ signals_only IllegalArgumentException;
      @*/
    public void addTransaction(/*@ nullable @*/ Transaction transaction) {
        addTransaction(transaction, true);
    }

    /*@ public behavior
      @ requires transaction != null && transaction.account != null;
      @ requires \invariant_for(transaction.account);
      @ assignable transactionsMap.objectState, transactionCount, System.out.outputText;
      @ ensures transactionCount == nextTransactionCount(\old(transactionCount));
      @ ensures transactionsMap.get(transaction.account.accountNumber) != null;
      @ ensures isAppend(\old(transactionsMap.get(transaction.account.accountNumber)) == null
      @       ? \seq.<Transaction>empty() : \old(transactionsMap.get(transaction.account.accountNumber).values),
      @       transactionsMap.get(transaction.account.accountNumber).values, transaction);
      @ ensures transactionsMap.get(transaction.account.accountNumber) != null && transactionsMap.modelMap == \old(transactionsMap.modelMap).put(transaction.account.accountNumber.uniqueHash, transactionsMap.get(transaction.account.accountNumber));
      @ ensures transactionsMap.keys == \old(transactionsMap.keys).add(transaction.account.accountNumber.uniqueHash);
      @ signals (RuntimeException e) transactionCount == nextTransactionCount(\old(transactionCount))
      @     && transactionsMap.get(transaction.account.accountNumber) != null
      @     && isAppend(\old(transactionsMap.get(transaction.account.accountNumber)) == null
      @       ? \seq.<Transaction>empty() : \old(transactionsMap.get(transaction.account.accountNumber).values),
      @       transactionsMap.get(transaction.account.accountNumber).values, transaction);
      @ signals (RuntimeException e) transactionsMap.get(transaction.account.accountNumber) != null && transactionsMap.modelMap == \old(transactionsMap.modelMap).put(transaction.account.accountNumber.uniqueHash, transactionsMap.get(transaction.account.accountNumber))
      @     && transactionsMap.keys == \old(transactionsMap.keys).add(transaction.account.accountNumber.uniqueHash);
      @ signals_only RuntimeException;
      @ also public exceptional_behavior
      @ requires transaction == null || transaction.account == null;
      @ assignable \nothing;
      @ signals_only IllegalArgumentException;
      @*/
    public void addTransaction(/*@ nullable @*/ Transaction transaction, boolean writeToFile) {
        if (transaction == null || transaction.getAccount() == null)
            throw new IllegalArgumentException("A registered transaction must have an account.");
        String accountNumber = transaction.getAccount().getAccountNumber();
        /*@ nullable @*/ List<Transaction> previous = transactionsMap.get(accountNumber);
        List<Transaction> updated = previous == null ? new ArrayList<>() : new ArrayList<>(previous);
        updated.add(transaction);
        transactionsMap.put(accountNumber, updated);
        transactionCount = nextTransactionCount(transactionCount);
        // Registration commits in memory before optional persistence. A persistence
        // exception preserves this committed occurrence and the incremented count.
        if (writeToFile) fileOps.writeTransactionToFile(transaction);
    }

//    public void resizeArray() {
//        Transaction[] newTransactions = new Transaction[transactions.length * 2];
//        System.arraycopy(transactions, 0, newTransactions, 0, transactions.length);
//        transactions = newTransactions;
//    }

    /*@ public behavior
      @ assignable \everything;
      @ ensures true;
      @ signals (RuntimeException e) true;
      @ signals_only RuntimeException;
      @*/
    public void viewAllTransactions() {
        if (transactionCount == 0) {
            System.out.println("No transactions found.");
            return;
        }

        System.out.println("\nTRANSACTION HISTORY");
        System.out.println("─".repeat(100));
        System.out.printf("%-15s | %-10s | %-10s | %-15s | %-15s | %-10s%n",
                "TRANSACTION ID", "TYPE", "AMOUNT", "ACCOUNT NO", "DATE", "STATUS");
        System.out.println("─".repeat(100));

        /*@ loop_invariant transactionsMap != null;
          @ loop_writes \everything;
          @*/
        for (List<Transaction> accountTransactions : transactionsMap.values()) {
            if (accountTransactions == null) {
                throw new NullPointerException();
            }
            int transactionSize = accountTransactions.size();
            if (transactionSize < 0) {
                throw new IllegalStateException("Negative transaction list size.");
            }
            /*@ loop_invariant 0 <= transactionIndex && transactionIndex <= transactionSize;
              @ decreases transactionSize - transactionIndex;
              @ loop_writes \everything;
              @*/
            for (int transactionIndex = 0; transactionIndex < transactionSize; transactionIndex++) {
                printTransactionLine(accountTransactions.get(transactionIndex));
            }
        }
        System.out.println("─".repeat(100));
        System.out.println("\nTotal Transactions: " + transactionCount);
    }

    /*@ private behavior
      @ requires transaction != null;
      @ assignable \everything;
      @ ensures true;
      @ signals (RuntimeException e) true;
      @ signals_only RuntimeException;
      @*/
    private void printTransactionLine(Transaction transaction) {
        //@ assert java.util.Locale.getDefault() != null;
        System.out.printf(java.util.Locale.US, "%-15s | %-10s | $%-9.2f | ",
                transaction.getTransactionId(),
                transaction.getTransactionType(),
                transaction.getAmount());
        String accountNumber = transaction.getAccount().getAccountNumber();
        System.out.printf("%-15s | %-15s | %-10s%n",
                accountNumber,
                transaction.getDate(),
                transaction.getStatus());
    }


    /*@ public behavior
      @ assignable \everything;
      @ ensures true;
      @ signals (RuntimeException e) true;
      @ signals_only RuntimeException;
      @*/
    public void viewTransactionsByAccount(/*@ nullable @*/ String accountNumber) {
            /*@ nullable @*/ List<Transaction> accountTransactions = transactionsMap.get(accountNumber);

            if (accountTransactions == null || accountTransactions.isEmpty()) {
                System.out.println("No transactions found for this account.");
                return;
            }

            System.out.println("\nTRANSACTION HISTORY FOR ACCOUNT: " + accountNumber);
            System.out.println("─".repeat(100));
            System.out.printf("%-15s | %-10s | %-10s | %-15s | %-10s%n",
                    "TRANSACTION ID", "TYPE", "AMOUNT", "DATE", "STATUS");
            System.out.println("─".repeat(100));

            int transactionSize = accountTransactions.size();
            if (transactionSize < 0) {
                throw new IllegalStateException("Negative transaction list size.");
            }
            /*@ loop_invariant 0 <= transactionIndex && transactionIndex <= transactionSize;
              @ decreases transactionSize - transactionIndex;
              @ loop_writes \everything;
              @*/
            for (int transactionIndex = 0; transactionIndex < transactionSize; transactionIndex++) {
                printTransactionLineForAccount(accountTransactions.get(transactionIndex));
            }
            System.out.println("─".repeat(100));
        }

    /*@ private behavior
      @ requires transaction != null;
      @ assignable \everything;
      @ ensures true;
      @ signals (RuntimeException e) true;
      @ signals_only RuntimeException;
      @*/
    private void printTransactionLineForAccount(Transaction transaction) {
        System.out.printf(java.util.Locale.US, "%-15s | %-10s | $%-9.2f | %-15s | %-10s%n",
                transaction.getTransactionId(),
                transaction.getTransactionType(),
                transaction.getAmount(),
                transaction.getDate(),
                transaction.getStatus());
    }


    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result instanceof TransactionQueryResult && \fresh(\result);
      @ ensures transactionsMap.get(accountNumber) == null ==>
      @     ((TransactionQueryResult)\result).input.length == 0;
      @ ensures transactionsMap.get(accountNumber) != null ==>
      @     ((TransactionQueryResult)\result).input == \old(transactionsMap.get(accountNumber).values);
      @ ensures ((TransactionQueryResult)\result).matches(
      @     ((TransactionQueryResult)\result).input.length, 0, null, 0.0, 0.0);
      @ ensures \result.size() == ((TransactionQueryResult)\result).input.length;
      @ ensures (\forall int k; 0 <= k && k < \result.size()-1;
      @     \result.values[k] != null && \result.values[k+1] != null
      @     && precedes(\result.values[k], \result.values[k+1], false));
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    public /*@ pure @*/ List<Transaction> getTransactionsByAccount(/*@ nullable @*/ String accountNumber) {
        /*@ nullable @*/ List<Transaction> stored = transactionsMap.get(accountNumber);
        if (stored == null) stored = new ArrayList<>();
        return selectAndSort(stored, 0, null, 0.0, 0.0, false);
    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result instanceof TransactionQueryResult && \fresh(\result);
      @ ensures transactionsMap.get(accountNumber) == null ==>
      @     ((TransactionQueryResult)\result).input.length == 0;
      @ ensures transactionsMap.get(accountNumber) != null ==>
      @     ((TransactionQueryResult)\result).input == \old(transactionsMap.get(accountNumber).values);
      @ ensures ((TransactionQueryResult)\result).matches(
      @     ((TransactionQueryResult)\result).input.length, 0, null, 0.0, 0.0);
      @ ensures \result.size() == ((TransactionQueryResult)\result).input.length;
      @ ensures (\forall int k; 0 <= k && k < \result.size()-1;
      @     \result.values[k] != null && \result.values[k+1] != null
      @     && precedes(\result.values[k], \result.values[k+1], true));
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    public /*@ pure @*/ List<Transaction> getTransactionsByAccountSortedByAmount(/*@ nullable @*/ String accountNumber) {
        /*@ nullable @*/ List<Transaction> stored = transactionsMap.get(accountNumber);
        if (stored == null) stored = new ArrayList<>();
        return selectAndSort(stored, 0, null, 0.0, 0.0, true);
    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result instanceof TransactionQueryResult && \fresh(\result);
      @ ensures transactionsMap.get(accountNumber) == null ==>
      @     ((TransactionQueryResult)\result).input.length == 0;
      @ ensures transactionsMap.get(accountNumber) != null ==>
      @     ((TransactionQueryResult)\result).input == \old(transactionsMap.get(accountNumber).values);
      @ ensures ((TransactionQueryResult)\result).matches(
      @     ((TransactionQueryResult)\result).input.length, 1, type, 0.0, 0.0);
      @ ensures (\forall int k; 0 <= k && k < \result.size()-1;
      @     \result.values[k] != null && \result.values[k+1] != null
      @     && precedes(\result.values[k], \result.values[k+1], false));
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    public /*@ pure @*/ List<Transaction> filterTransactionsByType(/*@ nullable @*/ String accountNumber, /*@ nullable @*/ TransactionType type) {
        /*@ nullable @*/ List<Transaction> stored = transactionsMap.get(accountNumber);
        if (stored == null) stored = new ArrayList<>();
        return selectAndSort(stored, 1, type, 0.0, 0.0, false);
    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result instanceof TransactionQueryResult && \fresh(\result);
      @ ensures transactionsMap.get(accountNumber) == null ==>
      @     ((TransactionQueryResult)\result).input.length == 0;
      @ ensures transactionsMap.get(accountNumber) != null ==>
      @     ((TransactionQueryResult)\result).input == \old(transactionsMap.get(accountNumber).values);
      @ ensures ((TransactionQueryResult)\result).matches(
      @     ((TransactionQueryResult)\result).input.length, 2, null, minAmount, maxAmount);
      @ ensures (\forall int k; 0 <= k && k < \result.size()-1;
      @     \result.values[k] != null && \result.values[k+1] != null
      @     && precedes(\result.values[k], \result.values[k+1], false));
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    public /*@ pure @*/ List<Transaction> filterTransactionsByAmountRange(/*@ nullable @*/ String accountNumber, double minAmount, double maxAmount) {
        /*@ nullable @*/ List<Transaction> stored = transactionsMap.get(accountNumber);
        if (stored == null) stored = new ArrayList<>();
        return selectAndSort(stored, 2, null, minAmount, maxAmount, false);
    }

    /*@ private behavior
      @ requires 0 <= mode && mode <= 2;
      @ assignable \nothing;
      @ ensures \result != null && \fresh(\result);
      @ ensures \result.input == \old(source.values);
      @ ensures 0 <= \result.input.length && \result.input.length <= Integer.MAX_VALUE;
      @ ensures \result.matches(\result.input.length, mode, type, min, max);
      @ ensures mode == 0 ==> \result.size() == source.size();
      @ ensures (\forall int k; 0 <= k && k < source.size(); source.values[k] != null);
      @ ensures (\forall int k; 0 <= k && k < \result.size()-1;
      @     \result.values[k] != null && \result.values[k+1] != null
      @     && precedes(\result.values[k], \result.values[k+1], byAmount));
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    private /*@ pure @*/ TransactionQueryResult selectAndSort(List<Transaction> source, int mode,
            /*@ nullable @*/ TransactionType type, double min, double max, boolean byAmount) {
        int n = source.size();
        if (n < 0) throw new IllegalStateException("Negative transaction list size.");
        TransactionQueryResult result = new TransactionQueryResult();
        //@ set result.input = source.values;
        //@ set result.sourceIndex = new int[n];
        //@ set result.resultIndex = new int[n];
        int i = 0;
        /*@ loop_invariant 0 <= i && i <= n;
          @ loop_invariant result.matches(i, mode, type, min, max);
          @ loop_invariant mode == 0 ==> result.size() == i;
          @ loop_invariant (\forall int k; 0 <= k && k < i; source.values[k] != null && \invariant_for(source.values[k]));
          @ loop_writes i, result.values, result.sourceIndex[*], result.resultIndex[*];
          @ decreases n-i;
          @*/
        while (i < n) {
            /*@ nullable @*/ Transaction t = source.get(i);
            if (t == null) throw new NullPointerException("Null transaction.");
            //@ assert \invariant_for(t);
            //@ set result.resultIndex[i] = -1;
            if (mode == 0 || (mode == 1 && t.getTransactionType() == type)
                    || (mode == 2 && t.getAmount() >= min && t.getAmount() <= max)) {
                //@ ghost int output = result.size();
                result.add(t);
                //@ set result.sourceIndex[output] = i;
                //@ set result.resultIndex[i] = output;
            }
            i++;
        }
        sortSelected(result, mode, type, min, max, byAmount);
        return result;
    }

    /*@ public normal_behavior
      @ ensures \result == (Double.isNaN(left) || (!Double.isNaN(right)
      @     && (left > right || (left == right && (left != 0.0 || 1.0/left >= 1.0/right)))));
      @*/
    private static /*@ spec_public no_state @*/ boolean amountOrder(double left, double right) {
        return Double.isNaN(left) || (!Double.isNaN(right)
            && (left > right || (left == right && (left != 0.0 || 1.0/left >= 1.0/right))));
    }

    /*@ public normal_behavior
      @ reads left.amount, right.amount, left.dateOrder, right.dateOrder;
      @ ensures \result == (byAmount ? amountOrder(left.amount, right.amount) : left.dateOrder >= right.dateOrder);
      @*/
    private static /*@ spec_public spec_pure @*/ boolean precedes(Transaction left, Transaction right, boolean byAmount) {
        return byAmount ? amountOrder(left.getAmount(), right.getAmount()) : left.getDateOrder() >= right.getDateOrder();
    }

    /*@ private normal_behavior
      @ assignable \nothing;
      @ ensures precedes(left, right, byAmount) || precedes(right, left, byAmount);
      @*/
    private static /*@ pure @*/ boolean orderingIsTotal(Transaction left, Transaction right, boolean byAmount) {
        return true;
    }

    /*@ private behavior
      @ requires 0 <= list.input.length && list.input.length <= Integer.MAX_VALUE;
      @ requires list.matches(list.input.length, mode, type, min, max);
      @ requires (\forall int k; 0 <= k && k < list.input.length; list.input[k] != null ==> \invariant_for(list.input[k]));
      @ assignable list.objectState, list.sourceIndex[*], list.resultIndex[*];
      @ ensures list.matches(list.input.length, mode, type, min, max);
      @ ensures list.size() == \old(list.size());
      @ ensures (\forall int k; 0 <= k && k < list.size()-1;
      @     list.values[k] != null && list.values[k+1] != null
      @     && precedes(list.values[k], list.values[k+1], byAmount));
      @ signals_only NullPointerException;
      @*/
    private static void sortSelected(TransactionQueryResult list, int mode,
            /*@ nullable @*/ TransactionType type, double min, double max, boolean byAmount) {
        int n = list.size();
        // The previous date sorter rejected null dates only when comparing two entries.
        int checked = 0;
        /*@ loop_invariant 0 <= checked && checked <= n;
          @ loop_writes checked;
          @ decreases n-checked;
          @*/
        while (checked < n) {
            if (!byAmount && n > 1 && list.get(checked).getDate() == null)
                throw new NullPointerException("Null transaction date.");
            checked++;
        }
        int i = 1;
        /*@ loop_invariant 1 <= i && i-1 <= n;
          @ loop_invariant list.size() == n;
          @ loop_invariant list.matches(list.input.length, mode, type, min, max);
          @ loop_invariant (\forall int k; 0 <= k && k < i-1;
          @     precedes(list.values[k], list.values[k+1], byAmount));
          @ loop_writes i, list.objectState, list.sourceIndex[*], list.resultIndex[*];
          @ decreases n-(i-1);
          @*/
        while (i < n) {
            insertAt(list, i, mode, type, min, max, byAmount);
            i++;
        }
    }

    /*@ private normal_behavior
      @ requires 0 <= list.input.length && list.input.length <= Integer.MAX_VALUE;
      @ requires list.matches(list.input.length, mode, type, min, max);
      @ requires (\forall int k; 0 <= k && k < list.input.length; list.input[k] != null ==> \invariant_for(list.input[k]));
      @ requires 0 <= i && i < list.size();
      @ requires (\forall int k; 0 <= k && k < i-1;
      @     precedes(list.values[k], list.values[k+1], byAmount));
      @ assignable list.objectState, list.sourceIndex[*], list.resultIndex[*];
      @ ensures list.matches(list.input.length, mode, type, min, max);
      @ ensures list.size() == \old(list.size());
      @ ensures (\forall int k; 0 <= k && k < i;
      @     precedes(list.values[k], list.values[k+1], byAmount));
      @*/
    private static void insertAt(TransactionQueryResult list, int i, int mode,
            /*@ nullable @*/ TransactionType type, double min, double max, boolean byAmount) {
        int n = list.size(), j = i;
        /*@ loop_invariant 0 <= j && j <= i;
          @ loop_invariant list.size() == n;
          @ loop_invariant list.matches(list.input.length, mode, type, min, max);
          @ loop_invariant (\forall int k; 0 <= k && k < i && k != j-1;
          @     precedes(list.values[k], list.values[k+1], byAmount));
          @ loop_invariant 0 < j && j < i ==>
          @     precedes(list.values[j-1], list.values[j+1], byAmount);
          @ loop_writes j, list.objectState, list.sourceIndex[*], list.resultIndex[*];
          @ decreases j;
          @*/
        while (j > 0) {
            Transaction left = list.get(j-1), right = list.get(j);
            if (precedes(left, right, byAmount)) break;
            //@ ghost boolean totalOrder = orderingIsTotal(left, right, byAmount);
            //@ assert precedes(right, left, byAmount);
            swapOccurrences(list, j-1, j, mode, type, min, max);
            j--;
        }
    }

    /*@ private normal_behavior
      @ requires 0 <= list.input.length && list.input.length <= Integer.MAX_VALUE;
      @ requires list.matches(list.input.length, mode, type, min, max);
      @ requires 0 <= a && a < b && b < list.size();
      @ assignable list.objectState, list.sourceIndex[*], list.resultIndex[*];
      @ ensures list.matches(list.input.length, mode, type, min, max);
      @ ensures list.size() == \old(list.size());
      @ ensures list.values[a] == \old(list.values[b]);
      @ ensures list.values[b] == \old(list.values[a]);
      @ ensures (\forall int k; 0 <= k && k < list.size() && k != a && k != b;
      @     list.values[k] == \old(list.values[k]));
      @*/
    private static void swapOccurrences(TransactionQueryResult list, int a, int b, int mode,
            /*@ nullable @*/ TransactionType type, double min, double max) {
        Transaction left = list.get(a), right = list.get(b);
        //@ ghost int leftSource = list.sourceIndex[a];
        //@ ghost int rightSource = list.sourceIndex[b];
        //@ assert 0 <= leftSource && leftSource < list.input.length;
        //@ assert 0 <= rightSource && rightSource < list.input.length;
        //@ assert leftSource != rightSource;
        list.set(a, right);
        list.set(b, left);
        //@ set list.sourceIndex[a] = rightSource;
        //@ set list.sourceIndex[b] = leftSource;
        //@ set list.resultIndex[rightSource] = a;
        //@ set list.resultIndex[leftSource] = b;
    }

    /*@ public normal_behavior
      @ ensures \result == (a == b || (Double.isNaN(a) && Double.isNaN(b)));
      @*/
    private static /*@ spec_public no_state @*/ boolean sameNumber(double a, double b) {
        return a == b || (Double.isNaN(a) && Double.isNaN(b));
    }

    /*@ public normal_behavior
      @ reads partials[*], entries[0 .. entries.length-1].amount,
      @     entries[0 .. entries.length-1].transactionType;
      @ ensures \result <==> partials.length == entries.length
      @     && (\forall int k; 0 <= k && k < partials.length;
      @         entries[k] != null && sameNumber(partials[k], entries[k].transactionType == type
      @             ? (k == 0 ? 0.0 : partials[k-1]) + entries[k].amount
      @             : (k == 0 ? 0.0 : partials[k-1])))
      @     && sameNumber(total, partials.length == 0 ? 0.0 : partials[partials.length-1]);
      @ model public static spec_pure boolean isAccumulation(\seq<Transaction> entries,
      @     nullable TransactionType type, double total, double[] partials);
      @*/

    /*@ public behavior
      @ assignable \nothing;
      @ ensures transactionsMap.get(accountNumber) == null ==> \result == 0.0;
      @ ensures transactionsMap.get(accountNumber) != null ==>
      @     (\exists double[] partials; partials != null;
      @         isAccumulation(transactionsMap.get(accountNumber).values, type, \result, partials));
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    public /*@ pure @*/ double calculateTotalByType(
            /*@ nullable @*/ String accountNumber, /*@ nullable @*/ TransactionType type) {
        /*@ nullable @*/ List<Transaction> stored = transactionsMap.get(accountNumber);
        if (stored == null) return 0.0;
        return sumSelected(stored, type);
    }

    /*@ private behavior
      @ assignable \nothing;
      @ ensures (\exists double[] partials; partials != null;
      @     isAccumulation(stored.values, type, \result, partials));
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    private static /*@ pure @*/ double sumSelected(List<Transaction> stored, /*@ nullable @*/ TransactionType type) {
        int n = stored.size();
        if (n < 0) throw new IllegalStateException("Negative transaction list size.");
        //@ ghost double[] partials = new double[n];
        double total = 0.0;
        int i = 0;
        /*@ loop_invariant 0 <= i && i <= n;
          @ loop_invariant sameNumber(total, i == 0 ? 0.0 : partials[i-1]);
          @ loop_invariant (\forall int k; 0 <= k && k < i;
          @     stored.values[k] != null && sameNumber(partials[k], stored.values[k].transactionType == type
          @         ? (k == 0 ? 0.0 : partials[k-1]) + stored.values[k].amount
          @         : (k == 0 ? 0.0 : partials[k-1])));
          @ loop_writes total, i, partials[*];
          @ decreases n-i;
          @*/
        while (i < n) {
            Transaction t = stored.get(i);
            /*@ nullable @*/ TransactionType transactionType = t.getTransactionType();
            double amount = t.getAmount();
            if (transactionType == type) total += amount;
            //@ set partials[i] = total;
            i++;
        }
        //@ assert isAccumulation(stored.values, type, total, partials);
        return total;
    }
}
