package models;

import models.enums.CustomerType;
import models.enums.Role;

public class ManagerCustomer extends Customer {

    public ManagerCustomer(String name, int age, String address, String contact) {
        super(name, age, address, contact, Role.MANAGER);
    }

    @Override
    public CustomerType getCustomerType() {
        return CustomerType.MANAGER;
    }

    @Override
    public double getTransactionLimit() {
        return Double.MAX_VALUE;
    }
}
