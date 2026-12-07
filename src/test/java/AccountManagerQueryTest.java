package test.java;

import java.util.*;
import java.util.function.Predicate;
import models.*;
import services.AccountManager;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AccountManagerQueryTest {
    private Account make(String key, double balance, boolean checking, boolean premium) {
        Customer customer = premium ? new PremiumCustomer("Ana", 30, "Rua", "1234567")
                : new RegularCustomer("Bia", 30, "Rua", "1234567");
        Account account = checking ? new CheckingAccount(key, customer, 0)
                : new SavingsAccount(key, customer, 0);
        account.setBalance(balance);
        return account;
    }
    private IdentityHashMap<Account, Integer> counts(Collection<Account> accounts) {
        IdentityHashMap<Account, Integer> counts = new IdentityHashMap<>();
        for (Account a : accounts) counts.merge(a, 1, Integer::sum);
        return counts;
    }
    private List<Account> matching(Collection<Account> accounts, Predicate<Account> predicate) {
        List<Account> result = new ArrayList<>();
        for (Account a : accounts) if (predicate.test(a)) result.add(a);
        return result;
    }
    private void assertSameContents(Collection<Account> expected, Collection<Account> actual) {
        assertEquals(counts(expected), counts(actual));
    }

    @Test void emptyQueriesHaveDefinedResults() {
        AccountManager manager = new AccountManager();
        assertEquals(0, manager.getTotalBalance());
        assertEquals(0, manager.getAverageBalance());
        assertNull(manager.getAccountWithHighestBalance());
        assertNull(manager.getAccountWithLowestBalance());
        assertTrue(manager.getAllAccounts().isEmpty());
        assertTrue(manager.filterAccountsByType("Savings").isEmpty());
        assertTrue(manager.filterAccountsByCustomerType("REGULAR").isEmpty());
        assertTrue(manager.filterAccountsByBalanceRange(-100, 100).isEmpty());
    }

    @Test void totalsAndAverageIncludeNegativeAndZeroBalances() {
        AccountManager manager = new AccountManager();
        manager.addAccount(make("A", -100, true, false), false);
        manager.addAccount(make("B", 0, false, true), false);
        manager.addAccount(make("C", 400, false, false), false);
        assertEquals(300, manager.getTotalBalance());
        assertEquals(100, manager.getAverageBalance());
    }

    @Test void aliasesAndReplacementAreCountedPerRegisteredKey() {
        AccountManager manager = new AccountManager();
        Account shared = make("A", 100, false, false);
        manager.addAccount(shared, false);
        shared.setAccountNumber("B");
        manager.addAccount(shared, false);
        assertSameContents(List.of(shared, shared), manager.getAllAccounts());
        assertSameContents(List.of(shared, shared), manager.filterAccountsByType("sAvInGs"));
        assertEquals(200, manager.getTotalBalance());
        assertEquals(100, manager.getAverageBalance());
        Account replacement = make("A", 300, true, true);
        manager.addAccount(replacement, false);
        assertSameContents(List.of(shared, replacement), manager.getAllAccounts());
        assertEquals(400, manager.getTotalBalance());
        assertEquals(200, manager.getAverageBalance());
    }

    @Test void filtersAreCompleteAndKeepTheirExistingOrder() {
        AccountManager manager = new AccountManager();
        SortedMap<String, Account> expected = new TreeMap<>();
        Random random = new Random(42);
        for (int i = 0; i < 60; i++) {
            String key = "A" + random.nextInt(30);
            Account a = make(key, random.nextInt(11) * 100 - 200, random.nextBoolean(), random.nextBoolean());
            manager.addAccount(a, false);
            expected.put(key, a);
        }
        for (String type : List.of("savings", "CHECKING", "unknown")) {
            List<Account> wanted = matching(expected.values(), a -> a.getAccountType().equalsIgnoreCase(type));
            assertEquals(wanted, manager.filterAccountsByType(type));
        }
        for (String type : List.of("regular", "PREMIUM", "MANAGER", "unknown")) {
            List<Account> wanted = matching(expected.values(), a -> a.getCustomer().getCustomerType().toString().equalsIgnoreCase(type));
            assertEquals(wanted, manager.filterAccountsByCustomerType(type));
        }
        List<Account> range = manager.filterAccountsByBalanceRange(0, 500);
        assertSameContents(matching(expected.values(), a -> a.getBalance() >= 0 && a.getBalance() <= 500), range);
        for (int i = 1; i < range.size(); i++) assertTrue(range.get(i-1).getBalance() >= range.get(i).getBalance());
        assertSameContents(expected.values(), manager.getAllAccounts());
    }

    @Test void rangeIsInclusiveAndHandlesInvalidIntervals() {
        AccountManager manager = new AccountManager();
        Account lower = make("A", 100, false, false);
        Account upper = make("B", 200, false, false);
        manager.addAccount(lower, false);
        manager.addAccount(upper, false);
        assertEquals(List.of(upper, lower), manager.filterAccountsByBalanceRange(100, 200));
        assertEquals(List.of(lower), manager.filterAccountsByBalanceRange(100, 100));
        assertTrue(manager.filterAccountsByBalanceRange(200, 100).isEmpty());
        assertTrue(manager.filterAccountsByBalanceRange(Double.NaN, 200).isEmpty());
        assertTrue(manager.filterAccountsByBalanceRange(0, Double.NaN).isEmpty());
    }

    @Test void extremesBelongToTheRegistryIncludingTiesAndInfinity() {
        AccountManager manager = new AccountManager();
        Account a = make("A", -100, true, false);
        Account b = make("B", 100, false, true);
        Account c = make("C", 100, true, false);
        for (Account account : List.of(a, b, c)) manager.addAccount(account, false);
        assertSame(a, manager.getAccountWithLowestBalance());
        assertTrue(Set.of(b, c).contains(manager.getAccountWithHighestBalance()));
        c.setBalance(Double.POSITIVE_INFINITY);
        assertSame(c, manager.getAccountWithHighestBalance());
        assertEquals(Double.POSITIVE_INFINITY, manager.getTotalBalance());
        assertEquals(Double.POSITIVE_INFINITY, manager.getAverageBalance());
    }

    @Test void resultListsAreIndependentButContainOriginalAccounts() {
        AccountManager manager = new AccountManager();
        Account a = make("A", 100, false, false);
        manager.addAccount(a, false);
        for (List<Account> copy : List.of(manager.getAllAccounts(), manager.filterAccountsByType("Savings"),
                manager.filterAccountsByCustomerType("REGULAR"), manager.filterAccountsByBalanceRange(0, 200))) {
            assertSame(a, copy.get(0));
            copy.clear();
            assertEquals(1, manager.getAccountCount());
            assertSame(a, manager.findAccount("A"));
        }
    }

    @Test void totalUsesSequentialDoubleAdditionIncludingOverflow() {
        AccountManager manager = new AccountManager();
        for (Account a : List.of(make("A", -Double.MAX_VALUE, true, false),
                make("B", -Double.MAX_VALUE, true, false), make("C", Double.POSITIVE_INFINITY, false, false))) {
            manager.addAccount(a, false);
        }
        double expected = 0;
        for (Account a : manager.getAllAccounts()) expected += a.getBalance();
        assertEquals(Double.doubleToLongBits(expected), Double.doubleToLongBits(manager.getTotalBalance()));
        assertEquals(Double.doubleToLongBits(expected / 3), Double.doubleToLongBits(manager.getAverageBalance()));

        AccountManager rounded = new AccountManager();
        rounded.addAccount(make("A", 1e16, true, false), false);
        rounded.addAccount(make("B", 1, true, false), false);
        rounded.addAccount(make("C", -1e16, true, false), false);
        double sequential = 0;
        for (Account a : rounded.getAllAccounts()) sequential += a.getBalance();
        assertEquals(Double.doubleToLongBits(sequential), Double.doubleToLongBits(rounded.getTotalBalance()));
        assertEquals(Double.doubleToLongBits(sequential / 3), Double.doubleToLongBits(rounded.getAverageBalance()));
    }
}
