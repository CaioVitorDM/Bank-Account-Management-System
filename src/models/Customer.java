package models;

import models.enums.CustomerType;
import models.enums.Role;

public abstract class Customer {
    //@ spec_public
    private String customerId;

    //@ spec_public
    private String name;

    //@ spec_public
    private int age;

    //@ spec_public
    private String address;

    //@ spec_public
    private String contact;

     //@ spec_public
    private Role role;

    //@ spec_public
    private static int customerCount = 0;

    public static final int MIN_AGE = 18;
    public static final int MAX_AGE = 120;

    //@ public invariant customerId != null;
    //@ public invariant name != null;
    //@ public invariant age >= MIN_AGE && age <= MAX_AGE;
    //@ public invariant address != null;
    //@ public invariant contact != null;
    //@ public invariant role != null;

    //@ public static invariant customerCount >= 0;

    /*@ public normal_behavior
    @   requires age >= MIN_AGE && age <= MAX_AGE;
    @   requires customerCount < Integer.MAX_VALUE;
    @   assignable customerCount;
    @   ensures customerCount == \old(customerCount) + 1;
    @   ensures this.customerId != null;
    @   ensures this.name == name;
    @   ensures this.age == age;
    @   ensures this.role == role;
    @   ensures this.address == address;
    @   ensures this.contact == contact;
    @ also
    @ public exceptional_behavior
    @   requires age < MIN_AGE || age > MAX_AGE;
    @   assignable \nothing;
    @   signals_only IllegalArgumentException;
    @*/
    public Customer(String name, int age, String address, String contact, Role role) {
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new IllegalArgumentException(
                    "Age must be between " + MIN_AGE + " and " + MAX_AGE + ", got: " + age);
        }
        this.customerId = (role == Role.MANAGER ? "MGR" : "CUST") + String.format("%05d", ++customerCount);
        this.name = name;
        this.age = age;
        this.role = role;
        this.address = address;
        this.contact = contact;
    }

    /*@ public normal_behavior
    @   ensures \result != null;
    @   ensures \result == name;
    @   pure
    @*/
    public String getName() {
        return name;
    }
    
    /*@ public normal_behavior
    @   requires name != null;
    @   assignable this.name;
    @   ensures this.name == name;
    @*/
    public void setName(String name) {
        this.name = name;
    }
    
    /*@ public normal_behavior
    @   ensures \result != null;
    @   ensures \result == customerId;
    @   pure
    @*/
    public String getCustomerId() {
        return customerId;
    }
    
    /*@ public normal_behavior
    @   requires customerId != null;
    @   assignable this.customerId;
    @   ensures this.customerId == customerId;
    @*/
    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }
    
    /*@ public normal_behavior
    @   ensures \result >= MIN_AGE && \result <= MAX_AGE;
    @   ensures \result == age;
    @   pure
    @*/
    public int getAge() {
        return age;
    }
    
    /*@ public normal_behavior
    @   requires age >= MIN_AGE && age <= MAX_AGE;
    @   assignable this.age;
    @   ensures this.age == age;
    @ also
    @ public exceptional_behavior
    @   requires age < MIN_AGE || age > MAX_AGE;
    @   assignable \nothing;
    @   signals_only IllegalArgumentException, RuntimeException;
    @*/
    public void setAge(int age) {
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new IllegalArgumentException(
                    "Age must be between " + MIN_AGE + " and " + MAX_AGE + ", got: " + age);
        }
        this.age = age;
    }
    
    /*@ public normal_behavior
    @   ensures \result != null;
    @   ensures \result == address;
    @   pure
    @*/
    public String getAddress() {
        return address;
    }
    
    /*@ public normal_behavior
    @   requires address != null;
    @   assignable this.address;
    @   ensures this.address == address;
    @*/
    public void setAddress(String address) {
        this.address = address;
    }
    
    /*@ public normal_behavior
    @   ensures \result != null;
    @   ensures \result == contact;
    @   pure
    @*/
    public String getContact() {
        return contact;
    }

    /*@ public normal_behavior
    @   requires contact != null;
    @   assignable this.contact;
    @   ensures this.contact == contact;
    @*/
    public void setContact(String contact) {
        this.contact = contact;
    }
    
    /*@ public normal_behavior
    @   ensures \result != null;
    @   ensures \result == role;
    @   pure
    @*/
    public Role getRole() {
        return role;
    }
    

    /*@ public normal_behavior
    @   requires role != null;
    @   assignable this.role;
    @   ensures this.role == role;
    @*/
    public void setRole(Role role) {
        this.role = role;
    }
    
    /*@ public normal_behavior
    @   ensures \result >= 0;
    @   ensures \result == customerCount;
    @   pure
    @*/
    public static int getCustomerCount() {
        return customerCount;
    }
    
    /*@ public normal_behavior
      @   ensures \result == (this.role == Role.MANAGER);
      @   pure
      @*/
    public boolean isManager() {
        return this.role == Role.MANAGER;
    }
    
    /*@ public normal_behavior
    @   ensures \result != null;
    @   reads CustomerType.REGULAR, CustomerType.PREMIUM, CustomerType.MANAGER;
    @ spec_pure
    @*/
    public abstract CustomerType getCustomerType();

    /*@ public normal_behavior
      @ ensures \result >= 0 && !Double.isNaN(\result)
      @          && \result != Double.POSITIVE_INFINITY;
      @ pure
    @*/
    public abstract double getTransactionLimit();
    
    //@ skipesc
    @Override
    public String toString() {
        if (isManager()) {
            return "Manager{" +
                    "managerId='" + customerId + '\'' +
                    ", name='" + name + '\'' +
                    ", age=" + age +
                    ", role=" + role +
                    '}';
        }
        return "Customer{" +
                "customerId='" + customerId + '\'' +
                ", name='" + name + '\'' +
                ", age=" + age +
                ", customerType=" + getCustomerType() +
                ", transactionLimit=$" + String.format( "%,.2f", getTransactionLimit()) +
                '}';
    }
}
