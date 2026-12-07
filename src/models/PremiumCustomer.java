package models;

import models.enums.CustomerType;
import models.enums.Role;

public class PremiumCustomer extends Customer {
    private static final double TRANSACTION_LIMIT = 50000.0;

    /*@ public normal_behavior
      @ requires MIN_AGE <= age && age <= MAX_AGE;
      @ requires customerCount < Integer.MAX_VALUE;
      @ assignable customerCount;
      @ ensures customerCount == \old(customerCount) + 1;
      @ ensures this.name == name && this.age == age;
      @ ensures this.address == address && this.contact == contact;
      @ ensures this.role == Role.CUSTOMER;
      @ ensures customerId != null;
      @ also public exceptional_behavior
      @ requires age < MIN_AGE || age > MAX_AGE;
      @ assignable \nothing;
      @ signals_only IllegalArgumentException;
      @*/
    public PremiumCustomer(String name, int age, String address, String contact) {
        super(name, age, address, contact, Role.CUSTOMER);
    }

    /*@ also
      @ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == CustomerType.PREMIUM;
      @*/
    @Override
    public /*@ spec_pure @*/ CustomerType getCustomerType() {
        return CustomerType.PREMIUM;
    }

    /*@ also
      @ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == 50000.0;
      @*/
    @Override
    public /*@ pure @*/ double getTransactionLimit() {
        return TRANSACTION_LIMIT;
    }
}
