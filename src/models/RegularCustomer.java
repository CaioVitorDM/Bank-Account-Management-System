package models;

import models.enums.CustomerType;
import models.enums.Role;

public class RegularCustomer extends Customer {
    private static final double TRANSACTION_LIMIT = 10000.0;

    /*@ public behavior
      @ requires age < MIN_AGE || age > MAX_AGE || customerCount < Integer.MAX_VALUE;
      @ assignable \everything;
      @ ensures this.name == name && this.age == age;
      @ ensures this.address == address && this.contact == contact;
      @ ensures this.role == Role.CUSTOMER;
      @ signals_only RuntimeException;
      @*/
    public RegularCustomer(String name, int age, String address, String contact) {
        super(name, age, address, contact, Role.CUSTOMER);
    }

    /*@ also
      @ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == CustomerType.REGULAR;
      @*/
    @Override
    public /*@ pure @*/ CustomerType getCustomerType() {
        return CustomerType.REGULAR;
    }

    /*@ also
      @ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == 10000.0;
      @*/
    @Override
    public /*@ pure @*/ double getTransactionLimit() {
        return TRANSACTION_LIMIT;
    }
}
