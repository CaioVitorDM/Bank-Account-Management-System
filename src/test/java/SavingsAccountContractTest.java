package test.java;

import models.*;
import models.exceptions.*;
import org.junit.jupiter.api.Test;
import java.util.Locale;
import static org.junit.jupiter.api.Assertions.*;

class SavingsAccountContractTest {
    private SavingsAccount regular(double balance) {
        return new SavingsAccount("S001", new RegularCustomer("Ana", 30, "Rua A", "1234567"), balance);
    }

    @Test void rejectedDepositsPreserveBalance() {
        SavingsAccount account = regular(1000);
        for (double amount : new double[]{0, -1, Double.NaN, Double.POSITIVE_INFINITY, 10001}) {
            assertFalse(account.canDeposit(amount));
            assertThrows(InvalidAmountException.class, () -> account.deposit(amount));
            assertEquals(1000, account.getBalance());
        }
    }

    @Test void withdrawalAtMinimumAndRefusalBelowIt() throws Exception {
        SavingsAccount account = regular(1000);
        account.withdraw(500);
        assertEquals(500, account.getBalance());
        assertThrows(InsufficientfundsException.class, () -> account.withdraw(1));
        assertEquals(500, account.getBalance());
        assertThrows(InvalidAmountException.class, () -> account.withdraw(Double.NaN));
        assertEquals(500, account.getBalance());
    }

    @Test void premiumMayWithdrawEntireBalance() throws Exception {
        SavingsAccount account = new SavingsAccount("P001",
                new PremiumCustomer("Ana", 30, "Rua A", "1234567"), 1000);
        account.withdraw(1000);
        assertEquals(0, account.getBalance());
        assertThrows(InsufficientfundsException.class, () -> account.withdraw(1));
        assertEquals(0, account.getBalance());
    }

    @Test void interestIsCreditedOnlyWhenDepositIsAccepted() {
        SavingsAccount account = regular(1200);
        double expected = account.getBalance() + account.calculateInterest();
        account.applyMonthlyInterest();
        assertEquals(expected, account.getBalance());
        for (double rate : new double[]{0, -1, Double.NaN, Double.POSITIVE_INFINITY, 1000}) {
            account.setInterestRate(rate);
            double before = account.getBalance();
            account.applyMonthlyInterest();
            assertEquals(before, account.getBalance());
        }
    }

    @Test void infiniteBalanceRejectsDepositAndWithdrawal() {
        SavingsAccount account = regular(1000);
        account.setBalance(Double.POSITIVE_INFINITY);
        assertFalse(account.canDeposit(1));
        assertThrows(InvalidAmountException.class, () -> account.deposit(1));
        assertThrows(InvalidAmountException.class, () -> account.withdraw(1));
        assertEquals(Double.POSITIVE_INFINITY, account.getBalance());
    }

    @Test void formattingUsesUsLocaleForSavingsFields() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.GERMANY);
            SavingsAccount account = regular(1200);
            assertTrue(account.getCreationMessage().contains("Interest Rate: 3.5%"));
            assertTrue(account.getAccountDetails().contains("Minimum Balance: $500.00"));
        } finally {
            Locale.setDefault(previous);
        }
    }
}
