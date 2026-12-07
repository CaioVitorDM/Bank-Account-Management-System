package services;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import models.Account;
import models.enums.CustomerType;

/** Account selection with occurrence witnesses and registration keys for ordering. */
public final class AccountQueryResult extends ArrayList<Account> {
    private final /*@ spec_public nullable @*/ String /*@ non_null @*/ [] registeredKeys;
    //@ public ghost \seq<Account> input = \seq.<Account>empty();
    //@ public ghost \seq<String> inputKeys = \seq.<String>empty();
    //@ public ghost boolean[] accepted = new boolean[0];
    //@ public ghost int[] sourceIndex = new int[0];
    //@ public ghost int[] resultIndex = new int[0];

    /*@ public normal_behavior
      @ assignable \nothing;
      @ requires capacity >= 0;
      @ ensures size() == 0 && registeredKeys.length == capacity;
      @ ensures \fresh(registeredKeys);
      @*/
    public /*@ pure @*/ AccountQueryResult(int capacity) { registeredKeys = new String[capacity]; }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ reads a.balance, a.customer, a.getAccountType().chars, type.chars, "REGULAR".chars, "PREMIUM".chars, "MANAGER".chars, CustomerType.REGULAR, CustomerType.PREMIUM, CustomerType.MANAGER;
      @ ensures \result <==> (mode == 1 && a.getAccountType().equalsIgnoreCase(type))
      @     || (mode == 2 && a.balance >= min && a.balance <= max)
      @     || (mode == 3 && customerTypeMatches(a, type));
      @*/
    public static /*@ spec_pure @*/ boolean selected(Account a, int mode, String type, double min, double max) {
        return (mode == 1 && a.getAccountType().equalsIgnoreCase(type))
            || (mode == 2 && a.getBalance() >= min && a.getBalance() <= max)
            || (mode == 3 && customerTypeMatches(a, type));
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ reads a.customer, type.chars, "REGULAR".chars, "PREMIUM".chars, "MANAGER".chars, CustomerType.REGULAR, CustomerType.PREMIUM, CustomerType.MANAGER;
      @ ensures \result <==> (a.customer.getCustomerType() == CustomerType.REGULAR && "REGULAR".equalsIgnoreCase(type))
      @     || (a.customer.getCustomerType() == CustomerType.PREMIUM && "PREMIUM".equalsIgnoreCase(type))
      @     || (a.customer.getCustomerType() == CustomerType.MANAGER && "MANAGER".equalsIgnoreCase(type));
      @*/
    public static /*@ spec_pure @*/ boolean customerTypeMatches(Account a, String type) {
        CustomerType kind = a.getCustomer().getCustomerType();
        return (kind == CustomerType.REGULAR && "REGULAR".equalsIgnoreCase(type))
            || (kind == CustomerType.PREMIUM && "PREMIUM".equalsIgnoreCase(type))
            || (kind == CustomerType.MANAGER && "MANAGER".equalsIgnoreCase(type));
    }

    /*@ public normal_behavior
      @ requires 0 <= processed && processed <= input.length;
      @ reads input, inputKeys, values, registeredKeys[0 .. registeredKeys.length-1], accepted, sourceIndex, resultIndex,
      @     accepted[0 .. accepted.length-1], sourceIndex[0 .. sourceIndex.length-1], resultIndex[0 .. resultIndex.length-1];
      @ ensures \result <==> sourceIndex != null && resultIndex != null && accepted != null
      @     && sourceIndex != resultIndex
      @     && sourceIndex.length == input.length && resultIndex.length == input.length && accepted.length == input.length
      @     && inputKeys.length == input.length
      @     && registeredKeys.length == input.length
      @     && 0 <= values.length && values.length <= processed
      @     && (\forall int j; 0 <= j && j < values.length;
      @         0 <= sourceIndex[j] && sourceIndex[j] < processed
      @         && values[j] == input[sourceIndex[j]] && values[j] != null
      @         && registeredKeys[j] == inputKeys[sourceIndex[j]] && registeredKeys[j] != null
      @         && resultIndex[sourceIndex[j]] == j)
      @     && (\forall int k; 0 <= k && k < processed;
      @         accepted[k]
      @          ? (0 <= resultIndex[k] && resultIndex[k] < values.length && sourceIndex[resultIndex[k]] == k)
      @          : resultIndex[k] == -1);
      @ model public spec_pure boolean matches(\bigint processed);
      @*/

    /*@ public normal_behavior
      @ ensures \result <==> String.immutableComparison(left, right) <= 0;
      @ model public static no_state boolean keyOrder(String left, String right);
      @*/

    /*@ public normal_behavior
      @ ensures \result == (Double.isNaN(left) || (!Double.isNaN(right)
      @     && (left > right || (left == right && (left != 0.0 || 1.0/left >= 1.0/right)))));
      @*/
    public static /*@ no_state @*/ boolean balanceOrder(double left, double right) {
        return Double.isNaN(left) || (!Double.isNaN(right)
            && (left > right || (left == right && (left != 0.0 || 1.0/left >= 1.0/right))));
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ reads left.balance, right.balance, leftKey.chars, rightKey.chars;
      @ ensures \result == (mode == 2 ? balanceOrder(left.balance, right.balance) : keyOrder(leftKey, rightKey));
      @*/
    public static /*@ spec_pure @*/ boolean precedes(Account left, String leftKey, Account right, String rightKey, int mode) {
        return mode == 2 ? balanceOrder(left.getBalance(), right.getBalance()) : leftKey.compareTo(rightKey) <= 0;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures precedes(left, leftKey, right, rightKey, mode) || precedes(right, rightKey, left, leftKey, mode);
      @*/
    private static /*@ spec_public pure @*/ boolean orderingIsTotal(Account left, String leftKey, Account right, String rightKey, int mode) {
        return true;
    }

    /*@ public behavior
      @ requires 1 <= mode && mode <= 3;
      @ requires map.entryValues.length == map.size() && 0 <= map.size() && !map.nullPresent;
      @ requires (\forall int k; 0 <= k && k < map.entryValues.length;
      @     map.entryValues[k] != null && \invariant_for(map.entryValues[k]));
      @ assignable \nothing;
      @ ensures \result != null && \fresh(\result);
      @ ensures \result.input == \old(map.entryValues);
      @ ensures (\forall int k; 0 <= k && k < \result.input.length;
      @     \result.inputKeys[k] != null && map.get(\result.inputKeys[k]) == \result.input[k]);
      @ ensures (\forall int i, j; 0 <= i && i < j && j < \result.inputKeys.length;
      @     !\result.inputKeys[i].equals(\result.inputKeys[j]));
      @ ensures \result.matches(\result.input.length);
      @ ensures (\forall int k; 0 <= k && k < \result.input.length;
      @     \result.accepted[k] == selected(\result.input[k], mode, type, min, max));
      @ ensures (\forall int k; 0 <= k && k < \result.size()-1;
      @     precedes(\result.values[k], \result.registeredKeys[k],
      @         \result.values[k+1], \result.registeredKeys[k+1], mode));
      @ signals_only RuntimeException;
      @*/
    public static /*@ pure @*/ AccountQueryResult select(HashMap<String, Account> map, int mode, String type, double min, double max) {
        //@ split mode == 2;
        List<String> keys = new ArrayList<>(map.keySet());
        List<Account> source = new ArrayList<>(map.values());
        int n = keys.size();
        AccountQueryResult result = new AccountQueryResult(n);
        //@ set result.accepted = new boolean[n];
        //@ set result.input = map.entryValues;
        //@ set result.inputKeys = keys.values;
        //@ set result.sourceIndex = new int[n];
        //@ set result.resultIndex = new int[n];
        int i = 0;
        /*@ loop_invariant 0 <= i && i <= n;
          @ loop_invariant result.matches(i);
          @ loop_invariant (\forall int k; 0 <= k && k < i;
          @     result.accepted[k] == selected(result.input[k], mode, type, min, max));
          @ loop_writes i, result.accepted[0 .. n-1], result.values, result.registeredKeys[0 .. n-1], result.sourceIndex[0 .. result.sourceIndex.length-1], result.resultIndex[0 .. result.resultIndex.length-1];
          @ decreases n-i;
          @*/
        while (i < n) {
            String key = keys.get(i);
            Account a = source.get(i);
            //@ set result.resultIndex[i] = -1;
            boolean keep = selected(a, mode, type, min, max);
            //@ set result.accepted[i] = keep;
            if (keep) {
                int output = result.size();
                result.add(a);
                result.registeredKeys[output] = key;
                //@ set result.sourceIndex[output] = i;
                //@ set result.resultIndex[i] = output;
            }
            i++;
        }
        sortSelected(result, mode);
        return result;
    }

    /*@ private normal_behavior
      @ requires 0 <= list.input.length && list.input.length <= Integer.MAX_VALUE;
      @ requires list.matches(list.input.length);
      @ requires (\forall int k; 0 <= k && k < list.input.length;
      @     list.input[k] != null && \invariant_for(list.input[k]));
      @ assignable list.objectState, list.registeredKeys[0 .. list.registeredKeys.length-1], list.sourceIndex[0 .. list.sourceIndex.length-1], list.resultIndex[0 .. list.resultIndex.length-1];
      @ ensures list.matches(list.input.length);
      @ ensures list.size() == \old(list.size());
      @ ensures (\forall int k; 0 <= k && k < list.size()-1;
      @     precedes(list.values[k], list.registeredKeys[k], list.values[k+1], list.registeredKeys[k+1], mode));
      @*/
    private static void sortSelected(AccountQueryResult list, int mode) {
        int n = list.size(), i = 1;
        /*@ loop_invariant 1 <= i && i-1 <= n;
          @ loop_invariant list.size() == n;
          @ loop_invariant n <= list.registeredKeys.length;
          @ loop_invariant (\forall int k; 0 <= k && k < n; list.registeredKeys[k] != null);
          @ loop_invariant list.matches(list.input.length);
          @ loop_invariant (\forall int k; 0 <= k && k < i-1;
          @     precedes(list.values[k], list.registeredKeys[k], list.values[k+1], list.registeredKeys[k+1], mode));
          @ loop_writes i, list.objectState, list.registeredKeys[0 .. list.registeredKeys.length-1],
          @     list.sourceIndex[0 .. list.sourceIndex.length-1], list.resultIndex[0 .. list.resultIndex.length-1];
          @ decreases n-(i-1);
          @*/
        while (i < n) {
            if (mode == 2) insertAt(list, i, mode);
            else insertKeyAt(list, i);
            i++;
        }
    }

    /*@ private normal_behavior
      @ requires 0 <= list.input.length && list.input.length <= Integer.MAX_VALUE;
      @ requires list.matches(list.input.length);
      @ requires (\forall int k; 0 <= k && k < list.input.length;
      @     list.input[k] != null && \invariant_for(list.input[k]));
      @ requires mode == 2;
      @ requires 0 <= i && i < list.size();
      @ requires (\forall int k; 0 <= k && k < i-1;
      @     precedes(list.values[k], list.registeredKeys[k], list.values[k+1], list.registeredKeys[k+1], mode));
      @ assignable list.objectState, list.registeredKeys[0 .. list.registeredKeys.length-1],
      @     list.sourceIndex[0 .. list.sourceIndex.length-1], list.resultIndex[0 .. list.resultIndex.length-1];
      @ ensures list.matches(list.input.length);
      @ ensures list.size() == \old(list.size());
      @ ensures (\forall int k; 0 <= k && k < i;
      @     precedes(list.values[k], list.registeredKeys[k], list.values[k+1], list.registeredKeys[k+1], mode));
      @*/
    private static void insertAt(AccountQueryResult list, int i, int mode) {
        int n = list.size(), j = i;
        /*@ loop_invariant 0 <= j && j <= i;
          @ loop_invariant list.size() == n;
          @ loop_invariant n <= list.registeredKeys.length;
          @ loop_invariant (\forall int k; 0 <= k && k < n; list.registeredKeys[k] != null);
          @ loop_invariant list.matches(list.input.length);
          @ loop_invariant (\forall int k; 0 <= k && k < i && k != j-1;
          @     precedes(list.values[k], list.registeredKeys[k], list.values[k+1], list.registeredKeys[k+1], mode));
          @ loop_invariant 0 < j && j < i ==>
          @     precedes(list.values[j-1], list.registeredKeys[j-1], list.values[j+1], list.registeredKeys[j+1], mode);
          @ loop_writes j, list.objectState, list.registeredKeys[0 .. list.registeredKeys.length-1], list.sourceIndex[0 .. list.sourceIndex.length-1], list.resultIndex[0 .. list.resultIndex.length-1];
          @ decreases j;
          @*/
        while (j > 0) {
            Account left = list.get(j-1), right = list.get(j);
            String leftKey = list.registeredKeys[j-1], rightKey = list.registeredKeys[j];
            if (precedes(left, leftKey, right, rightKey, mode)) break;
            //@ ghost boolean totalOrder = orderingIsTotal(left, leftKey, right, rightKey, mode);
            //@ assert precedes(right, rightKey, left, leftKey, mode);
            swapOccurrences(list, j-1, j);
            j--;
        }
    }

    /*@ private normal_behavior
      @ requires 0 <= list.input.length && list.input.length <= Integer.MAX_VALUE;
      @ requires list.matches(list.input.length);
      @ requires 0 <= i && i < list.size();
      @ requires (\forall int k; 0 <= k && k < i-1;
      @     keyOrder(list.registeredKeys[k], list.registeredKeys[k+1]));
      @ assignable list.objectState, list.registeredKeys[0 .. list.registeredKeys.length-1],
      @     list.sourceIndex[0 .. list.sourceIndex.length-1], list.resultIndex[0 .. list.resultIndex.length-1];
      @ ensures list.matches(list.input.length);
      @ ensures list.size() == \old(list.size());
      @ ensures (\forall int k; 0 <= k && k < i;
      @     keyOrder(list.registeredKeys[k], list.registeredKeys[k+1]));
      @*/
    private static void insertKeyAt(AccountQueryResult list, int i) {
        int n = list.size(), j = i;
        /*@ loop_invariant 0 <= j && j <= i;
          @ loop_invariant list.size() == n;
          @ loop_invariant n <= list.registeredKeys.length;
          @ loop_invariant (\forall int k; 0 <= k && k < n; list.registeredKeys[k] != null);
          @ loop_invariant list.matches(list.input.length);
          @ loop_invariant (\forall int k; 0 <= k && k < i && k != j-1;
          @     keyOrder(list.registeredKeys[k], list.registeredKeys[k+1]));
          @ loop_invariant 0 < j && j < i ==>
          @     keyOrder(list.registeredKeys[j-1], list.registeredKeys[j+1]);
          @ loop_writes j, list.objectState, list.registeredKeys[0 .. list.registeredKeys.length-1],
          @     list.sourceIndex[0 .. list.sourceIndex.length-1], list.resultIndex[0 .. list.resultIndex.length-1];
          @ decreases j;
          @*/
        while (j > 0) {
            String left = list.registeredKeys[j-1], right = list.registeredKeys[j];
            if (left.compareTo(right) <= 0) break;
            //@ assert keyOrder(right, left);
            swapOccurrences(list, j-1, j);
            j--;
        }
    }

    /*@ private normal_behavior
      @ requires 0 <= list.input.length && list.input.length <= Integer.MAX_VALUE;
      @ requires list.matches(list.input.length);
      @ requires 0 <= a && a < b && b < list.size();
      @ assignable list.objectState, list.registeredKeys[0 .. list.registeredKeys.length-1], list.sourceIndex[0 .. list.sourceIndex.length-1], list.resultIndex[0 .. list.resultIndex.length-1];
      @ ensures list.matches(list.input.length);
      @ ensures list.size() == \old(list.size());
      @ ensures list.sourceIndex[a] == \old(list.sourceIndex[b]);
      @ ensures list.sourceIndex[b] == \old(list.sourceIndex[a]);
      @ ensures (\forall int k; 0 <= k && k < list.size() && k != a && k != b;
      @     list.sourceIndex[k] == \old(list.sourceIndex[k]));
      @ ensures list.values[a] == \old(list.values[b]) && list.registeredKeys[a] == \old(list.registeredKeys[b]);
      @ ensures list.values[b] == \old(list.values[a]) && list.registeredKeys[b] == \old(list.registeredKeys[a]);
      @ ensures (\forall int k; 0 <= k && k < list.size() && k != a && k != b;
      @     list.values[k] == \old(list.values[k]) && list.registeredKeys[k] == \old(list.registeredKeys[k]));
      @*/
    private static void swapOccurrences(AccountQueryResult list, int a, int b) {
        Account left = list.get(a), right = list.get(b);
        String leftKey = list.registeredKeys[a], rightKey = list.registeredKeys[b];
        //@ ghost int leftSource = list.sourceIndex[a];
        //@ ghost int rightSource = list.sourceIndex[b];
        //@ assert leftSource != rightSource;
        list.set(a, right);
        list.set(b, left);
        list.registeredKeys[a] = rightKey;
        list.registeredKeys[b] = leftKey;
        //@ set list.sourceIndex[a] = rightSource;
        //@ set list.sourceIndex[b] = leftSource;
        //@ set list.resultIndex[rightSource] = a;
        //@ set list.resultIndex[leftSource] = b;
    }

}
