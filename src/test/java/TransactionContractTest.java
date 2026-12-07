package test.java;

import java.time.LocalDate;
import models.*;
import models.enums.TransactionType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TransactionContractTest {
    @Test void constructorPreservesAccountCustomerAndCounters() {
        Customer customer = new RegularCustomer("Ana", 30, "Rua A", "1234567");
        Account account = new SavingsAccount("S001", customer, 1200);
        int accounts = Account.getAccountCounter();
        int customers = Customer.getCustomerCount();
        String customerId = customer.getCustomerId();
        LocalDate[] dates = {null, LocalDate.of(1969, 12, 31), LocalDate.of(1970, 1, 1),
                LocalDate.of(1970, 1, 2), LocalDate.of(2000, 2, 29), LocalDate.MIN, LocalDate.MAX};
        long[] epochDays = {0, -1, 0, 1, 11016, -365243219162L, 365241780471L};
        for (int i = 0; i < dates.length; i++) {
            Transaction transaction = new Transaction(account, 25, TransactionType.DEPOSIT,
                    "T" + i, dates[i], 1225);
            assertSame(account, transaction.getAccount());
            assertSame(dates[i], transaction.getDate());
            assertEquals(epochDays[i], transaction.getDateOrder());
            assertEquals(Transaction.TransactionStatus.PENDING, transaction.getStatus());
            assertEquals(25, transaction.getAmount());
            assertEquals(1225, transaction.getBalanceAfter());
            assertEquals("T" + i, transaction.getTransactionId());
            assertEquals(TransactionType.DEPOSIT, transaction.getTransactionType());
            assertEquals(1200, account.getBalance());
            assertEquals("S001", account.getAccountNumber());
            assertEquals("Active", account.getStatus());
            assertSame(customer, account.getCustomer());
            assertEquals(customerId, customer.getCustomerId());
            assertEquals("Ana", customer.getName());
            assertEquals(30, customer.getAge());
            assertEquals("Rua A", customer.getAddress());
            assertEquals("1234567", customer.getContact());
            assertEquals(accounts, Account.getAccountCounter());
            assertEquals(customers, Customer.getCustomerCount());
        }
    }

    @Test void nullableInputsRemainSupported() {
        for (LocalDate date : new LocalDate[]{null, LocalDate.of(1970, 1, 2)}) {
            Transaction transaction = new Transaction(null, Double.NaN, null, null, date, Double.NaN);
            assertNull(transaction.getAccount());
            assertNull(transaction.getTransactionType());
            assertNull(transaction.getTransactionId());
            assertSame(date, transaction.getDate());
            assertEquals(date == null ? 0 : 1, transaction.getDateOrder());
            assertTrue(Double.isNaN(transaction.getAmount()));
            assertTrue(Double.isNaN(transaction.getBalanceAfter()));
        }
    }
}
