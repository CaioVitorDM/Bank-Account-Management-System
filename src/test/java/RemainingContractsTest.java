package test.java;

import models.*;
import models.enums.*;
import models.exceptions.InvalidAmountException;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import services.*;
import utils.*;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RemainingContractsTest {
    private Customer customer() { return new RegularCustomer("Ana", 30, "Rua A", "1234567"); }
    private Transaction transaction(Account a, double value) {
        return new Transaction(a, value, TransactionType.DEPOSIT, "TXN001", LocalDate.of(2024, 1, 1), a.getBalance());
    }

    @Test void customerConstructorsCountOnlySuccessfulInstances() {
        int initial = Customer.getCustomerCount();
        Customer regular = new RegularCustomer("Ana", 18, "Rua A", "1234567");
        Customer premium = new PremiumCustomer("Bia", 120, "Rua B", "2345678");
        Customer manager = new ManagerCustomer("Caio", 40, "Rua C", "3456789");
        assertEquals(initial + 3, Customer.getCustomerCount());
        assertEquals(Role.CUSTOMER, regular.getRole());
        assertEquals(Role.CUSTOMER, premium.getRole());
        assertEquals(Role.MANAGER, manager.getRole());
        assertEquals(CustomerType.REGULAR, regular.getCustomerType());
        assertEquals(CustomerType.PREMIUM, premium.getCustomerType());
        assertEquals(CustomerType.MANAGER, manager.getCustomerType());
        for (int age : new int[]{Integer.MIN_VALUE, 17, 121, Integer.MAX_VALUE}) {
            assertThrows(IllegalArgumentException.class, () -> new RegularCustomer("A", age, "B", "C"));
            assertThrows(IllegalArgumentException.class, () -> new PremiumCustomer("A", age, "B", "C"));
            assertThrows(IllegalArgumentException.class, () -> new ManagerCustomer("A", age, "B", "C"));
        }
        assertEquals(initial + 3, Customer.getCustomerCount());
        assertEquals("Ana", regular.getName());
        assertEquals(18, regular.getAge());
        assertEquals("Rua A", regular.getAddress());
        assertEquals("1234567", regular.getContact());
    }

    @Test void transactionStatesRejectNullAndFreezeTerminalStates() {
        for (Transaction.TransactionStatus terminal : new Transaction.TransactionStatus[]{
                Transaction.TransactionStatus.COMPLETED, Transaction.TransactionStatus.FAILED}) {
            Transaction t = transaction(new CheckingAccount("A", customer(), 100), 10);
            assertThrows(IllegalArgumentException.class, () -> t.setStatus(null));
            assertEquals(Transaction.TransactionStatus.PENDING, t.getStatus());
            t.setStatus(Transaction.TransactionStatus.PENDING);
            t.setStatus(terminal);
            for (Transaction.TransactionStatus next : Transaction.TransactionStatus.values())
                assertThrows(IllegalStateException.class, () -> t.setStatus(next));
            assertThrows(IllegalStateException.class, () -> t.setStatus(null));
            assertEquals(terminal, t.getStatus());
        }
    }

    @Test void checkingRejectsNaNWithdrawalAndReportsExactConfiguration() {
        CheckingAccount a = new CheckingAccount("A", customer(), 100);
        a.setMonthlyFee(17.5);
        a.setOverdraftLimit(2345.5);
        assertEquals(17.5, a.getMonthlyFee());
        assertEquals(2345.5, a.getOverdraftLimit());
        assertFalse(a.isPremiumCustomer());
        assertThrows(InvalidAmountException.class, () -> a.withdraw(Double.NaN));
        assertEquals(100, a.getBalance());
        a.setCustomer(new PremiumCustomer("Bia", 30, "Rua B", "2345678"));
        assertTrue(a.isPremiumCustomer());
    }

    @Test void countsIndexAndReplacementMatchRegisteredOccurrences() {
        AccountManager manager = new AccountManager();
        Account a = new CheckingAccount("C", customer(), 100);
        Account b = new SavingsAccount("B", customer(), 1000);
        manager.addAccount(a, false);
        manager.addAccount(b, false);
        a.setAccountNumber("A");
        manager.addAccount(a, false);
        assertEquals(2, manager.countAccountsByType("cHeCkInG"));
        assertEquals(1, manager.countAccountsByType("Savings"));
        assertEquals(0, manager.countAccountsByType("missing"));
        List<Account> all = manager.getAllAccounts();
        for (int i = 0; i < all.size(); i++) assertSame(all.get(i), manager.getAccountByIndex(i));
        assertNull(manager.getAccountByIndex(-1));
        assertNull(manager.getAccountByIndex(all.size()));
        assertEquals(List.of(a, a), manager.filterAccountsByType("Checking"));
        assertEquals(List.of(a, b, a), manager.filterAccountsByCustomerType("REGULAR"));
        Account replacement = new SavingsAccount("B", customer(), 1500);
        manager.addAccount(replacement, false);
        assertSame(a, manager.findAccount("A"));
        assertSame(a, manager.findAccount("C"));
        assertSame(replacement, manager.findAccount("B"));
        assertEquals(3, manager.getAccountCount());
    }

    @Test void balanceFilterPreservesDoubleOrderForSignedZero() {
        AccountManager manager = new AccountManager();
        Account negative = new CheckingAccount("A", customer(), -0.0);
        Account positive = new CheckingAccount("B", customer(), +0.0);
        manager.addAccount(negative, false);
        manager.addAccount(positive, false);
        assertEquals(List.of(positive, negative), manager.filterAccountsByBalanceRange(-0.0, 0.0));
    }

    @Test void integerValidationMatchesJavaParserIncludingUnicodeAndOverflow() {
        String[] samples = {null, "", " ", "0", "-0", "+1", "2147483647", "-2147483648",
                "2147483648", "-2147483649", "00000000000000000000001", "12.0", "1e2", " 42 ",
                "１２３", "١٢٣", "\u00a01\u00a0", "+", "--1", "1 2"};
        for (String s : samples) {
            boolean expected;
            try { Integer.parseInt(s == null ? null : s.trim()); expected = true; }
            catch (NumberFormatException e) { expected = false; }
            assertEquals(expected, ValidationUtils.validateInput(s, ValidationUtils.InputType.Integer), String.valueOf(s));
        }
    }

    @Test void confirmationConsumesExactlyOneLineAndRecognizesOnlyY() {
        String[] answers = {"Y", "y", "  y  ", "yes", "N", "", " Y N "};
        boolean[] expected = {true, true, true, false, false, false, false};
        for (int i = 0; i < answers.length; i++) {
            try (Scanner input = new Scanner(answers[i] + "\nnext\n")) {
                assertEquals(expected[i], ValidationUtils.getConfirmation(input, "Confirm"));
                assertEquals("next", input.nextLine());
            }
        }
        try (Scanner empty = new Scanner("")) {
            assertThrows(NoSuchElementException.class, () -> ValidationUtils.getConfirmation(empty, "Confirm"));
        }
    }

    @Test void registrationFailureLeavesCommittedMemoryAndOtherHistoriesIntact() {
        try (MockedConstruction<FileOperations> io = mockConstruction(FileOperations.class)) {
            TransactionManager manager = new TransactionManager();
            Account a = new CheckingAccount("A", customer(), 100);
            Account b = new CheckingAccount("B", customer(), 200);
            Transaction first = transaction(a, 10), other = transaction(b, 20);
            manager.addTransaction(first, false);
            manager.addTransaction(other, false);
            doThrow(new IllegalStateException("Disk unavailable"))
                    .when(io.constructed().get(0)).writeTransactionToFile(first);
            assertThrows(IllegalStateException.class, () -> manager.addTransaction(first));
            assertEquals(List.of(first, first), manager.getTransactionsByAccount("A"));
            assertEquals(List.of(other), manager.getTransactionsByAccount("B"));
            assertEquals("TXN004", manager.generateTransactionId());
            assertEquals(100, a.getBalance());
            assertEquals(200, b.getBalance());
        }
    }

    @Test void invalidRegistrationDoesNotChangeHistoriesOrCounter() {
        TransactionManager manager = new TransactionManager();
        Transaction withoutAccount = new Transaction(null, Double.NaN, null, null, null, Double.NaN);
        assertThrows(IllegalArgumentException.class, () -> manager.addTransaction(null, false));
        assertThrows(IllegalArgumentException.class, () -> manager.addTransaction(withoutAccount, false));
        assertEquals("TXN001", manager.generateTransactionId());
        assertTrue(manager.getTransactionsByAccount("A").isEmpty());
    }
}
