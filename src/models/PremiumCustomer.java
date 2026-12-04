package models;

import models.enums.CustomerType;
import models.enums.Role;

public class PremiumCustomer extends Customer {
    private static final double TRANSACTION_LIMIT = 50000.0;

    /*@ public behavior
      @ assignable \everything;
      @ signals_only RuntimeException;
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
    public /*@ pure @*/ CustomerType getCustomerType() {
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
