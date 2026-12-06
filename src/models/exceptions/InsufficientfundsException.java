package models.exceptions;

public class InsufficientfundsException extends Exception {
    /*@ public normal_behavior
      @ pure
      @*/
    public InsufficientfundsException(String message) {
        super(message);
    }
}