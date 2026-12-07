package test.java;

import models.*;
import models.exceptions.*;
import services.AccountManager;
import utils.FileOperations;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TransferContractTest {
    private Customer regular() { return new RegularCustomer("Ana", 30, "Rua A", "1234567"); }
    private Customer premium() { return new PremiumCustomer("Bia", 30, "Rua B", "1234567"); }
    private void register(AccountManager manager, Account from, Account to) {
        manager.addAccount(from, false);
        manager.addAccount(to, false);
    }
    private void sameBits(double expected, double actual) {
        assertEquals(Double.doubleToRawLongBits(expected), Double.doubleToRawLongBits(actual));
    }

    @Test void successDebitsCreditsAndPreservesOtherAccounts() throws Exception {
        try (MockedConstruction<FileOperations> io = mockConstruction(FileOperations.class)) {
            AccountManager manager = new AccountManager();
            Account from = new SavingsAccount("A", regular(), 1200);
            Account to = new SavingsAccount("B", regular(), 800);
            Account other = new SavingsAccount("C", regular(), 900);
            register(manager, from, to);
            manager.addAccount(other, false);
            manager.transfer("A", "B", 200);
            assertEquals(1000, from.getBalance());
            assertEquals(1000, to.getBalance());
            assertEquals(900, other.getBalance());
            assertEquals(3, manager.getAccountCount());
            verify(io.constructed().get(0)).updateAccountBalance(from);
            verify(io.constructed().get(0)).updateAccountBalance(to);
        }
    }

    @Test void invalidAmountsMissingAccountsAndSelfTransferPreserveBalances() {
        try (MockedConstruction<FileOperations> io = mockConstruction(FileOperations.class)) {
            AccountManager manager = new AccountManager();
            Account from = new SavingsAccount("A", regular(), 1200);
            Account to = new SavingsAccount("B", regular(), 800);
            register(manager, from, to);
            for (double amount : new double[]{0, -1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
                assertThrows(InvalidAmountException.class, () -> manager.transfer("A", "B", amount));
            }
            assertThrows(IllegalArgumentException.class, () -> manager.transfer("missing", "B", 1));
            assertThrows(IllegalArgumentException.class, () -> manager.transfer("A", "missing", 1));
            assertThrows(IllegalArgumentException.class, () -> manager.transfer("A", "A", 1));
            from.setAccountNumber("alias");
            manager.addAccount(from, false);
            assertThrows(IllegalArgumentException.class, () -> manager.transfer("A", "alias", 1));
            assertEquals(1200, from.getBalance());
            assertEquals(800, to.getBalance());
            verifyNoInteractions(io.constructed().get(0));
        }
    }

    @Test void refusedWithdrawalPreservesBothBalances() {
        try (MockedConstruction<FileOperations> io = mockConstruction(FileOperations.class)) {
            AccountManager manager = new AccountManager();
            Account from = new SavingsAccount("A", regular(), 500);
            Account to = new SavingsAccount("B", regular(), 800);
            register(manager, from, to);
            assertThrows(InsufficientfundsException.class, () -> manager.transfer("A", "B", 1));
            assertEquals(500, from.getBalance());
            assertEquals(800, to.getBalance());
            verifyNoInteractions(io.constructed().get(0));
        }
    }

    @Test void overdraftRefusalPreservesBothBalances() {
        try (MockedConstruction<FileOperations> io = mockConstruction(FileOperations.class)) {
            AccountManager manager = new AccountManager();
            Account from = new CheckingAccount("A", regular(), 0);
            Account to = new SavingsAccount("B", regular(), 800);
            register(manager, from, to);
            assertThrows(OverdraftExceededException.class, () -> manager.transfer("A", "B", 1001));
            sameBits(0, from.getBalance());
            sameBits(800, to.getBalance());
            verifyNoInteractions(io.constructed().get(0));
        }
    }

    @Test void withdrawalRuntimeFailureAfterMutationRestoresBothSnapshots() throws Exception {
        try (MockedConstruction<FileOperations> io = mockConstruction(FileOperations.class)) {
            AccountManager manager = new AccountManager();
            Account from = spy(new SavingsAccount("A", regular(), 1200));
            Account to = new SavingsAccount("B", regular(), 800);
            register(manager, from, to);
            doAnswer(call -> {
                from.setBalance(999);
                throw new IllegalStateException("withdrawal failed after mutation");
            }).when(from).withdraw(100);
            assertThrows(IllegalStateException.class, () -> manager.transfer("A", "B", 100));
            sameBits(1200, from.getBalance());
            sameBits(800, to.getBalance());
            verifyNoInteractions(io.constructed().get(0));
        }
    }

    @Test void failedDepositRestoresExactDoubleInsteadOfInverseArithmetic() {
        try (MockedConstruction<FileOperations> io = mockConstruction(FileOperations.class)) {
            for (double original : new double[]{0.1, -0.0}) {
                AccountManager manager = new AccountManager();
                CheckingAccount from = new CheckingAccount("A", premium(), original);
                from.setOverdraftLimit(20000);
                Account to = new SavingsAccount("B", regular(), 800);
                register(manager, from, to);
                double amount = 10000.1; // Accepted by premium source, rejected by regular destination.
                assertNotEquals(Double.doubleToRawLongBits(original),
                        Double.doubleToRawLongBits((original - amount) + amount));
                assertThrows(InvalidAmountException.class, () -> manager.transfer("A", "B", amount));
                sameBits(original, from.getBalance());
                sameBits(800, to.getBalance());
            }
            io.constructed().forEach(file -> verifyNoInteractions(file));
        }
    }

    @Test void runtimeFailureAfterDestinationMutationRestoresBothSnapshots() throws Exception {
        try (MockedConstruction<FileOperations> io = mockConstruction(FileOperations.class)) {
            AccountManager manager = new AccountManager();
            Account from = new SavingsAccount("A", regular(), 1200);
            Account to = spy(new SavingsAccount("B", regular(), 800));
            register(manager, from, to);
            doAnswer(call -> {
                to.setBalance(999);
                throw new IllegalStateException("deposit failed after mutation");
            }).when(to).deposit(100);
            assertThrows(IllegalStateException.class, () -> manager.transfer("A", "B", 100));
            sameBits(1200, from.getBalance());
            sameBits(800, to.getBalance());
            verifyNoInteractions(io.constructed().get(0));
        }
    }

    @Test void persistenceRuntimeFailureRestoresMemory() {
        try (MockedConstruction<FileOperations> io = mockConstruction(FileOperations.class)) {
            AccountManager manager = new AccountManager();
            Account from = new SavingsAccount("A", regular(), 1200);
            Account to = new SavingsAccount("B", regular(), 800);
            register(manager, from, to);
            FileOperations file = io.constructed().get(0);
            doThrow(new IllegalStateException("second write failed")).when(file).updateAccountBalance(to);
            assertThrows(IllegalStateException.class, () -> manager.transfer("A", "B", 100));
            sameBits(1200, from.getBalance());
            sameBits(800, to.getBalance());
            verify(file).updateAccountBalance(from);
            verify(file).updateAccountBalance(to);
        }
    }
}
