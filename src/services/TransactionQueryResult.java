package services;

import java.util.ArrayList;
import models.Transaction;
import models.enums.TransactionType;

/** Query list with JML-only occurrence witnesses; no metadata is stored at runtime. */
public final class TransactionQueryResult extends ArrayList<Transaction> {
    //@ public ghost \seq<Transaction> input = \seq.<Transaction>empty();
    //@ public ghost int[] sourceIndex = new int[0];
    //@ public ghost int[] resultIndex = new int[0];

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures size() == 0;
      @*/
    public /*@ pure @*/ TransactionQueryResult() {}

    /*@ public normal_behavior
      @ requires 0 <= processed && processed <= input.length;
      @ reads this.*, sourceIndex[*], resultIndex[*], input[0 .. processed-1].transactionType,
      @     input[0 .. processed-1].amount;
      @ ensures \result <==> sourceIndex != null && resultIndex != null
      @     && sourceIndex != resultIndex
      @     && sourceIndex.length == input.length && resultIndex.length == input.length
      @     && 0 <= values.length && values.length <= processed
      @     && (\forall int j; 0 <= j && j < values.length;
      @         0 <= sourceIndex[j] && sourceIndex[j] < processed
      @         && values[j] == input[sourceIndex[j]] && values[j] != null
      @         && resultIndex[sourceIndex[j]] == j)
      @     && (\forall int k; 0 <= k && k < processed;
      @         (input[k] != null && (mode == 0
      @          || (mode == 1 && input[k].transactionType == type)
      @          || (mode == 2 && input[k].amount >= min && input[k].amount <= max)))
      @          ? (0 <= resultIndex[k] && resultIndex[k] < values.length
      @             && sourceIndex[resultIndex[k]] == k)
      @          : resultIndex[k] == -1);
      @ model public spec_pure boolean matches(\bigint processed, int mode,
      @     nullable TransactionType type, double min, double max);
      @*/
}
