package models;

import models.enums.CustomerType;
import models.enums.Role;

public class ManagerCustomer extends Customer {

    /*@ public normal_behavior
      @ requires MIN_AGE <= age && age <= MAX_AGE;
      @ requires customerCount < Integer.MAX_VALUE;
      @ assignable customerCount;
      @ ensures customerCount == \old(customerCount) + 1;
      @ ensures this.name == name && this.age == age;
      @ ensures this.address == address && this.contact == contact;
      @ ensures this.role == Role.MANAGER;
      @ ensures customerId != null;
      @ also public exceptional_behavior
      @ requires age < MIN_AGE || age > MAX_AGE;
      @ assignable \nothing;
      @ signals_only IllegalArgumentException;
      @*/
    public ManagerCustomer(String name, int age, String address, String contact) {
        super(name, age, address, contact, Role.MANAGER);
    }

    /*@ also
      @ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == CustomerType.MANAGER;
      @*/
    @Override
    public /*@ spec_pure @*/ CustomerType getCustomerType() {
        return CustomerType.MANAGER;
    }

    /*@ also
      @ public normal_behavior
      @ assignable \nothing;
      @ ensures \result == Double.MAX_VALUE;
      @*/
    @Override
    public /*@ pure @*/ double getTransactionLimit() {
        return Double.MAX_VALUE;
    }
}
