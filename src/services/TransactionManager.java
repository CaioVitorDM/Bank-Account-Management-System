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
      @ assignable \everything;
      @ ensures transactionsMap != null;
      @ ensures transactionCount == 0;
      @*/
    public TransactionManager() {
        this.transactionsMap = new HashMap<>();
        this.transactionCount = 0;
    }

    /*@ private normal_behavior
      @ assignable \nothing;
      @ ensures currentCount == Integer.MAX_VALUE
      @      ==> \result == Integer.MIN_VALUE;
      @ ensures currentCount != Integer.MAX_VALUE
      @      ==> \result == currentCount + 1;
      @*/
    private /*@ pure @*/ int nextTransactionCount(int currentCount) {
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

    /*@ public behavior
      @ requires transaction != null;
      @ assignable \everything;
      @ ensures \old(transactionCount) == Integer.MAX_VALUE
      @      ==> transactionCount == Integer.MIN_VALUE;
      @ ensures \old(transactionCount) != Integer.MAX_VALUE
      @      ==> transactionCount == \old(transactionCount) + 1;
      @ signals (Exception e) true;
      @ signals_only Exception;
      @*/
    public void addTransaction(Transaction transaction) {
        addTransaction(transaction, true);
    }
    
    /**
     * Add transaction with optional file write
     * @param transaction Transaction to add
     * @param writeToFile Whether to write to file (false when loading from file)
     */
    /*@ public behavior
      @ requires transaction != null;
      @ assignable \everything;
      @ ensures \old(transactionCount) == Integer.MAX_VALUE
      @      ==> transactionCount == Integer.MIN_VALUE;
      @ ensures \old(transactionCount) != Integer.MAX_VALUE
      @      ==> transactionCount == \old(transactionCount) + 1;
      @ signals (Exception e) true;
      @ signals_only Exception;
      @*/
    public void addTransaction(Transaction transaction, boolean writeToFile) {
        int previousTransactionCount = transactionCount;
        String accountNumber = transaction.getAccount().getAccountNumber();
        int nextCount = nextTransactionCount(previousTransactionCount);

        List<Transaction> accountTransactions = transactionsMap.getOrDefault(accountNumber, new ArrayList<>());
        accountTransactions.add(transaction);
        transactionsMap.put(accountNumber, accountTransactions);
        if (writeToFile) {
            try {
                fileOps.writeTransactionToFile(transaction);
            } catch (RuntimeException | Error exception) {
                transactionCount = nextCount;
                throw exception;
            }
        }
        transactionCount = nextCount;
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
      @ ensures \result != null && \fresh(\result);
      @ ensures transactionsMap.get(accountNumber) == null ==> \result.isEmpty();
      @ ensures transactionsMap.get(accountNumber) != null
      @      ==> \result.size() == transactionsMap.get(accountNumber).size();
      @ signals (NullPointerException e) true;
      @ signals (IllegalStateException e) true;
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    public /*@ pure @*/ List<Transaction> getTransactionsByAccount(
            /*@ nullable @*/ String accountNumber) {
        /*@ nullable @*/ List<Transaction> stored = transactionsMap.get(accountNumber);
        if (stored == null) {
            stored = new ArrayList<>();
        }
        return sortTransactionsByDate(new ArrayList<>(stored));
    }

    /*@ private behavior
      @ requires source != null;
      @ assignable \nothing;
      @ ensures \result != null && \fresh(\result);
      @ ensures \result.size() == source.size();
      @ signals (NullPointerException e) true;
      @ signals (IllegalStateException e) true;
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    private /*@ pure @*/ List<Transaction> sortTransactionsByDate(List<Transaction> source) {
        int resultSize = source.size();
        if (resultSize < 0) {
            throw new IllegalStateException("Negative transaction list size.");
        }
        Transaction[] ordered = new Transaction[resultSize];
        int copyIndex = 0;
        //@ loop_invariant 0 <= copyIndex && copyIndex <= resultSize;
        //@ decreases resultSize - copyIndex;
        //@ loop_writes ordered[*], copyIndex;
        while (copyIndex < resultSize) {
            ordered[copyIndex] = source.get(copyIndex);
            copyIndex++;
        }
        int sortIndex = 1;
        int insertionIndex = 0;
        /*@ nullable @*/ Transaction current = null;
        //@ loop_invariant 1 <= sortIndex && sortIndex - 1 <= resultSize;
        //@ decreases resultSize - (sortIndex - 1);
        //@ loop_writes ordered[*], sortIndex, insertionIndex, current;
        while (sortIndex < resultSize) {
            current = ordered[sortIndex];
            insertionIndex = sortIndex;
            //@ loop_invariant 0 <= insertionIndex && insertionIndex <= sortIndex;
            //@ decreases insertionIndex;
            //@ loop_writes ordered[*], insertionIndex;
            while (insertionIndex > 0) {
                /*@ nullable @*/ Transaction previous = ordered[insertionIndex - 1];
                if (previous == null || current == null) {
                    throw new NullPointerException();
                }
                if (previous.getDate() == null || current.getDate() == null) {
                    throw new NullPointerException();
                }
                if (previous.getDateOrder() >= current.getDateOrder()) {
                    break;
                }
                ordered[insertionIndex] = previous;
                insertionIndex--;
            }
            ordered[insertionIndex] = current;
            sortIndex++;
        }
        List<Transaction> sortedResult = new ArrayList<>();
        int outputIndex = 0;
        //@ loop_invariant 0 <= outputIndex && outputIndex <= resultSize;
        //@ loop_invariant sortedResult.size() == outputIndex;
        //@ decreases resultSize - outputIndex;
        //@ loop_writes sortedResult.*, outputIndex;
        while (outputIndex < resultSize) {
            sortedResult.add(ordered[outputIndex]);
            outputIndex++;
        }
        return sortedResult;
    }

    /*@ private behavior
      @ requires source != null;
      @ assignable \nothing;
      @ ensures \result != null && \fresh(\result);
      @ ensures \result.size() == source.size();
      @ signals (NullPointerException e) true;
      @ signals (IllegalStateException e) true;
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    private /*@ pure @*/ List<Transaction> sortTransactionsByAmount(List<Transaction> source) {
        int resultSize = source.size();
        if (resultSize < 0) {
            throw new IllegalStateException("Negative transaction list size.");
        }
        Transaction[] ordered = new Transaction[resultSize];
        int copyIndex = 0;
        //@ loop_invariant 0 <= copyIndex && copyIndex <= resultSize;
        //@ decreases resultSize - copyIndex;
        //@ loop_writes ordered[*], copyIndex;
        while (copyIndex < resultSize) {
            ordered[copyIndex] = source.get(copyIndex);
            copyIndex++;
        }
        int sortIndex = 1;
        int insertionIndex = 0;
        /*@ nullable @*/ Transaction current = null;
        //@ loop_invariant 1 <= sortIndex && sortIndex - 1 <= resultSize;
        //@ decreases resultSize - (sortIndex - 1);
        //@ loop_writes ordered[*], sortIndex, insertionIndex, current;
        while (sortIndex < resultSize) {
            current = ordered[sortIndex];
            insertionIndex = sortIndex;
            //@ loop_invariant 0 <= insertionIndex && insertionIndex <= sortIndex;
            //@ decreases insertionIndex;
            //@ loop_writes ordered[*], insertionIndex;
            while (insertionIndex > 0) {
                /*@ nullable @*/ Transaction previous = ordered[insertionIndex - 1];
                if (previous == null || current == null) {
                    throw new NullPointerException();
                }
                double previousAmount = previous.getAmount();
                double currentAmount = current.getAmount();
                boolean previousIsLessThanCurrent;
                if (previousAmount != previousAmount) {
                    previousIsLessThanCurrent = false;
                } else if (currentAmount != currentAmount) {
                    previousIsLessThanCurrent = true;
                } else if (previousAmount == currentAmount) {
                    previousIsLessThanCurrent = previousAmount == 0.0
                            && 1.0 / previousAmount < 0.0
                            && 1.0 / currentAmount > 0.0;
                } else {
                    previousIsLessThanCurrent = previousAmount < currentAmount;
                }
                if (!previousIsLessThanCurrent) {
                    break;
                }
                ordered[insertionIndex] = previous;
                insertionIndex--;
            }
            ordered[insertionIndex] = current;
            sortIndex++;
        }
        List<Transaction> sortedResult = new ArrayList<>();
        int outputIndex = 0;
        //@ loop_invariant 0 <= outputIndex && outputIndex <= resultSize;
        //@ loop_invariant sortedResult.size() == outputIndex;
        //@ decreases resultSize - outputIndex;
        //@ loop_writes sortedResult.*, outputIndex;
        while (outputIndex < resultSize) {
            sortedResult.add(ordered[outputIndex]);
            outputIndex++;
        }
        return sortedResult;
    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result != null && \fresh(\result);
      @ ensures transactionsMap.get(accountNumber) == null ==> \result.isEmpty();
      @ ensures transactionsMap.get(accountNumber) != null
      @      ==> \result.size() == transactionsMap.get(accountNumber).size();
      @ signals (NullPointerException e) true;
      @ signals (IllegalStateException e) true;
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    public /*@ pure @*/ List<Transaction> getTransactionsByAccountSortedByAmount(
            /*@ nullable @*/ String accountNumber) {
        /*@ nullable @*/ List<Transaction> stored = transactionsMap.get(accountNumber);
        if (stored == null) {
            stored = new ArrayList<>();
        }
        return sortTransactionsByAmount(new ArrayList<>(stored));
    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result != null && \fresh(\result);
      @ ensures transactionsMap.get(accountNumber) == null ==> \result.isEmpty();
      @ ensures transactionsMap.get(accountNumber) != null
      @      ==> \result.size() <= transactionsMap.get(accountNumber).size();
      @ signals (NullPointerException e) true;
      @ signals (IllegalStateException e) true;
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    public /*@ pure @*/ List<Transaction> filterTransactionsByType(
            /*@ nullable @*/ String accountNumber,
            /*@ nullable @*/ TransactionType type) {
        /*@ nullable @*/ List<Transaction> stored = transactionsMap.get(accountNumber);
        if (stored == null) {
            stored = new ArrayList<>();
        }
        int storedSize = stored.size();
        if (storedSize < 0) {
            throw new IllegalStateException("Negative transaction list size.");
        }
        List<Transaction> result = new ArrayList<>();
        int index = 0;
        //@ loop_invariant 0 <= index && index <= storedSize;
        //@ loop_invariant result.size() <= index;
        //@ decreases storedSize - index;
        //@ loop_writes result.*, index;
        while (index < storedSize) {
            Transaction transaction = stored.get(index);
            if (transaction.getTransactionType() == type) {
                result.add(transaction);
            }
            index++;
        }
        return sortTransactionsByDate(result);
    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result != null && \fresh(\result);
      @ ensures transactionsMap.get(accountNumber) == null ==> \result.isEmpty();
      @ ensures transactionsMap.get(accountNumber) != null
      @      ==> \result.size() <= transactionsMap.get(accountNumber).size();
      @ signals (NullPointerException e) true;
      @ signals (IllegalStateException e) true;
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    public /*@ pure @*/ List<Transaction> filterTransactionsByAmountRange(
            /*@ nullable @*/ String accountNumber, double minAmount, double maxAmount) {
        /*@ nullable @*/ List<Transaction> stored = transactionsMap.get(accountNumber);
        if (stored == null) {
            stored = new ArrayList<>();
        }
        int storedSize = stored.size();
        if (storedSize < 0) {
            throw new IllegalStateException("Negative transaction list size.");
        }
        List<Transaction> result = new ArrayList<>();
        int index = 0;
        //@ loop_invariant 0 <= index && index <= storedSize;
        //@ loop_invariant result.size() <= index;
        //@ decreases storedSize - index;
        //@ loop_writes result.*, index;
        while (index < storedSize) {
            Transaction transaction = stored.get(index);
            if (transaction.getAmount() >= minAmount && transaction.getAmount() <= maxAmount) {
                result.add(transaction);
            }
            index++;
        }
        return sortTransactionsByDate(result);
    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures transactionsMap.get(accountNumber) == null ==> \result == 0.0;
      @ signals (NullPointerException e) true;
      @ signals (IllegalStateException e) true;
      @ signals_only NullPointerException, IllegalStateException;
      @*/
    public /*@ pure @*/ double calculateTotalByType(
            /*@ nullable @*/ String accountNumber,
            /*@ nullable @*/ TransactionType type) {
        /*@ nullable @*/ List<Transaction> stored = transactionsMap.get(accountNumber);
        if (stored == null) {
            return 0.0;
        }
        int storedSize = stored.size();
        if (storedSize < 0) {
            throw new IllegalStateException("Negative transaction list size.");
        }
        double total = 0.0;
        int index = 0;
        //@ loop_invariant 0 <= index && index <= storedSize;
        //@ decreases storedSize - index;
        //@ loop_writes total, index;
        while (index < storedSize) {
            Transaction transaction = stored.get(index);
            if (transaction.getTransactionType() == type) {
                total += transaction.getAmount();
            }
            index++;
        }
        return total;
    }
}
