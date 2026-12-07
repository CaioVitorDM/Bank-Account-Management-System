package services;

import java.util.Comparator;

/** Read-only natural ordering for registered account keys. */
public final class AccountKeyComparator implements Comparator<String> {
    /*@ public normal_behavior
      @ assignable \nothing;
      @*/
    public /*@ pure @*/ AccountKeyComparator() {}

    /*@ also public normal_behavior
      @ assignable \nothing;
      @*/
    @Override
    public /*@ pure @*/ int compare(String left, String right) {
        return left.compareTo(right);
    }
}
