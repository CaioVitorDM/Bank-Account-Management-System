package models;

import models.enums.CustomerType;
import models.enums.Role;

public class ManagerCustomer extends Customer {

    /*@ public behavior
      @ requires age < MIN_AGE || age > MAX_AGE || customerCount < Integer.MAX_VALUE;
      @ assignable \everything;
      @ ensures this.name == name && this.age == age;
      @ ensures this.address == address && this.contact == contact;
      @ ensures this.role == Role.MANAGER;
      @ signals_only RuntimeException;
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
    public /*@ pure @*/ CustomerType getCustomerType() {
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
