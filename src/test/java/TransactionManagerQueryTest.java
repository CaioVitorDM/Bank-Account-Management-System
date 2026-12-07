package test.java;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Predicate;
import models.*;
import models.enums.TransactionType;
import org.junit.jupiter.api.Test;
import services.TransactionManager;
import static org.junit.jupiter.api.Assertions.*;

class TransactionManagerQueryTest {
    private Account account(String number) {
        return new CheckingAccount(number, new RegularCustomer("Ana", 30, "Rua", "1234567"), 1000);
    }
    private Transaction transaction(Account account, double amount, TransactionType type, LocalDate date) {
        return new Transaction(account, amount, type, "same-id", date, account.getBalance());
    }
    private void register(TransactionManager manager, Transaction... transactions) {
        for (Transaction t : transactions) manager.addTransaction(t, false);
    }
    private IdentityHashMap<Transaction, Integer> occurrences(List<Transaction> values) {
        IdentityHashMap<Transaction, Integer> result = new IdentityHashMap<>();
        for (Transaction t : values) result.merge(t, 1, Integer::sum);
        return result;
    }
    private List<Transaction> expected(List<Transaction> input, Predicate<Transaction> predicate, boolean amount) {
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : input) if (predicate.test(t)) result.add(t);
        if (amount) result.sort(Comparator.comparingDouble(Transaction::getAmount).reversed());
        else result.sort(Comparator.comparing(Transaction::getDate).reversed());
        return result;
    }
    private void assertContentsAndOrder(List<Transaction> expected, List<Transaction> actual) {
        assertEquals(occurrences(expected), occurrences(actual), "identity and multiplicity");
        assertEquals(expected, actual, "order and stable ties");
    }
    private void assertTotal(double expected, double actual) {
        assertEquals(Double.doubleToLongBits(expected), Double.doubleToLongBits(actual));
    }

    @Test void absentAccountsHaveEmptyQueriesAndZeroTotals() {
        TransactionManager manager = new TransactionManager();
        for (String number : new String[] {"missing", null}) {
            assertTrue(manager.getTransactionsByAccount(number).isEmpty());
            assertTrue(manager.getTransactionsByAccountSortedByAmount(number).isEmpty());
            assertTrue(manager.filterTransactionsByType(number, null).isEmpty());
            assertTrue(manager.filterTransactionsByAmountRange(number, -1, 1).isEmpty());
            assertTotal(0.0, manager.calculateTotalByType(number, null));
        }
    }

    @Test void queriesPreserveEachOccurrenceAndSeparateAccounts() {
        TransactionManager manager = new TransactionManager();
        Account a = account("A"), b = account("B");
        LocalDate date = LocalDate.of(2024, 1, 1);
        Transaction shared = transaction(a, 100, TransactionType.DEPOSIT, date);
        Transaction equalFields = transaction(a, 100, TransactionType.DEPOSIT, date);
        Transaction other = transaction(b, 900, TransactionType.DEPOSIT, date);
        register(manager, shared, other, equalFields, shared, shared);
        List<Transaction> wanted = List.of(shared, equalFields, shared, shared);
        assertContentsAndOrder(wanted, manager.getTransactionsByAccount("A"));
        assertContentsAndOrder(wanted, manager.getTransactionsByAccountSortedByAmount("A"));
        assertContentsAndOrder(wanted, manager.filterTransactionsByType("A", TransactionType.DEPOSIT));
        assertContentsAndOrder(wanted, manager.filterTransactionsByAmountRange("A", 100, 100));
        assertEquals(List.of(other), manager.getTransactionsByAccount("B"));
        assertTotal(400, manager.calculateTotalByType("A", TransactionType.DEPOSIT));
    }

    @Test void randomHistoriesAgreeWithIndependentStableSortsAndFilters() {
        TransactionManager manager = new TransactionManager();
        Account account = account("A");
        Random random = new Random(3721);
        double[] amounts = {Double.NaN, Double.NEGATIVE_INFINITY, -200, -0.0, 0.0, 1, 100, Double.POSITIVE_INFINITY};
        List<Transaction> pool = new ArrayList<>(), input = new ArrayList<>();
        for (int i = 0; i < 30; i++) pool.add(transaction(account, amounts[random.nextInt(amounts.length)],
                TransactionType.values()[random.nextInt(3)], LocalDate.of(2024, 1, 1).plusDays(random.nextInt(8))));
        for (int i = 0; i < 80; i++) {
            Transaction t = pool.get(random.nextInt(pool.size()));
            input.add(t);
            register(manager, t);
        }
        assertContentsAndOrder(expected(input, t -> true, false), manager.getTransactionsByAccount("A"));
        assertContentsAndOrder(expected(input, t -> true, true), manager.getTransactionsByAccountSortedByAmount("A"));
        for (TransactionType type : TransactionType.values()) {
            assertContentsAndOrder(expected(input, t -> t.getTransactionType() == type, false),
                    manager.filterTransactionsByType("A", type));
            double sum = 0;
            for (Transaction t : input) if (t.getTransactionType() == type) sum += t.getAmount();
            assertTotal(sum, manager.calculateTotalByType("A", type));
        }
        assertContentsAndOrder(expected(input, t -> t.getAmount() >= -0.0 && t.getAmount() <= 100, false),
                manager.filterTransactionsByAmountRange("A", -0.0, 100));
    }

    @Test void amountOrderIncludesNaNInfinitiesAndSignedZero() {
        TransactionManager manager = new TransactionManager();
        Account a = account("A");
        LocalDate d = LocalDate.of(2024, 1, 1);
        List<Transaction> input = new ArrayList<>();
        for (double amount : new double[] {-0.0, -10, Double.NEGATIVE_INFINITY, Double.NaN, 0.0,
                Double.POSITIVE_INFINITY, 10, Double.NaN}) {
            Transaction t = transaction(a, amount, TransactionType.TRANSFER, d);
            input.add(t);
            register(manager, t);
        }
        assertContentsAndOrder(expected(input, t -> true, true), manager.getTransactionsByAccountSortedByAmount("A"));
    }

    @Test void rangesAreInclusiveAndInvalidIntervalsSelectNothing() {
        TransactionManager manager = new TransactionManager();
        Account a = account("A");
        LocalDate d = LocalDate.of(2024, 1, 1);
        Transaction lower = transaction(a, 100, TransactionType.DEPOSIT, d);
        Transaction upper = transaction(a, 200, TransactionType.WITHDRAW, d.plusDays(1));
        register(manager, lower, upper, lower, transaction(a, Double.NaN, TransactionType.DEPOSIT, d));
        assertEquals(List.of(upper, lower, lower), manager.filterTransactionsByAmountRange("A", 100, 200));
        assertEquals(List.of(lower, lower), manager.filterTransactionsByAmountRange("A", 100, 100));
        assertTrue(manager.filterTransactionsByAmountRange("A", 200, 100).isEmpty());
        assertTrue(manager.filterTransactionsByAmountRange("A", Double.NaN, 200).isEmpty());
        assertTrue(manager.filterTransactionsByAmountRange("A", 100, Double.NaN).isEmpty());
    }

    @Test void datesCoverEpochBoundariesAndExtremes() {
        TransactionManager manager = new TransactionManager();
        Account a = account("A");
        List<Transaction> input = new ArrayList<>();
        for (LocalDate date : List.of(LocalDate.MIN, LocalDate.of(1969, 12, 31), LocalDate.MAX,
                LocalDate.of(1970, 1, 1), LocalDate.of(2024, 2, 29))) {
            Transaction t = transaction(a, 1, TransactionType.DEPOSIT, date);
            input.add(t);
            register(manager, t);
        }
        assertContentsAndOrder(expected(input, t -> true, false), manager.getTransactionsByAccount("A"));
    }

    @Test void nullTypeAndNullDateKeepExistingQueryBehavior() {
        TransactionManager manager = new TransactionManager();
        Account a = account("A");
        Transaction missingDate = transaction(a, 3, null, null);
        register(manager, missingDate);
        assertEquals(List.of(missingDate), manager.getTransactionsByAccount("A"));
        assertEquals(List.of(missingDate), manager.filterTransactionsByType("A", null));
        assertTotal(3, manager.calculateTotalByType("A", null));
        Transaction dated = transaction(a, 5, TransactionType.DEPOSIT, LocalDate.of(2024, 1, 1));
        register(manager, dated);
        assertThrows(NullPointerException.class, () -> manager.getTransactionsByAccount("A"));
        assertEquals(List.of(dated, missingDate), manager.getTransactionsByAccountSortedByAmount("A"));
        assertEquals(List.of(missingDate), manager.filterTransactionsByType("A", null));
        assertEquals(List.of(dated), manager.filterTransactionsByAmountRange("A", 4, 6));
    }

    @Test void totalsUseRegistrationOrderAndHandleOverflowAndNaN() {
        Account a = account("A");
        for (double[] amounts : new double[][] {{1e16, 1, -1e16},
                {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE},
                {Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}, {Double.NaN, 1}}) {
            TransactionManager manager = new TransactionManager();
            double sum = 0;
            for (int i = 0; i < amounts.length; i++) {
                register(manager, transaction(a, amounts[i], TransactionType.DEPOSIT, LocalDate.of(2024, 1, 1).plusDays(i)));
                register(manager, transaction(a, 123, TransactionType.WITHDRAW, LocalDate.of(2024, 1, 1)));
                sum += amounts[i];
            }
            assertTotal(sum, manager.calculateTotalByType("A", TransactionType.DEPOSIT));
            assertTotal(0, manager.calculateTotalByType("A", TransactionType.TRANSFER));
        }
    }

    @Test void returnedListsAreIndependentAndQueriesLeaveModelsUntouched() {
        TransactionManager manager = new TransactionManager();
        Account a = account("A");
        Transaction first = transaction(a, 100, TransactionType.DEPOSIT, LocalDate.of(2024, 1, 1));
        register(manager, first);
        List<Transaction> earlier = manager.getTransactionsByAccount("A");
        for (List<Transaction> result : List.of(manager.getTransactionsByAccount("A"),
                manager.getTransactionsByAccountSortedByAmount("A"),
                manager.filterTransactionsByType("A", TransactionType.DEPOSIT),
                manager.filterTransactionsByAmountRange("A", 0, 100))) result.clear();
        assertEquals(List.of(first), manager.getTransactionsByAccount("A"));
        register(manager, first);
        assertEquals(List.of(first), earlier);
        assertEquals(List.of(first, first), manager.getTransactionsByAccount("A"));
        assertEquals(1000, a.getBalance());
        assertEquals(Transaction.TransactionStatus.PENDING, first.getStatus());
    }
}
