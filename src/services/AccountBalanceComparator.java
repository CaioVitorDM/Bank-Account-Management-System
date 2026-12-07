package services;

import java.util.Comparator;
import models.Account;

/** Read-only ordering used by the balance-range query. */
public final class AccountBalanceComparator implements Comparator<Account> {
    /*@ public normal_behavior
      @ assignable \nothing;
      @*/
    public /*@ pure @*/ AccountBalanceComparator() {}

    /*@ also public normal_behavior
      @ assignable \nothing;
      @*/
    @Override
    public /*@ pure @*/ int compare(Account left, Account right) {
        return Double.compare(right.getBalance(), left.getBalance());
    }
}
