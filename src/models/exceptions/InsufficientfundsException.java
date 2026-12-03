package models.exceptions;

public class InsufficientfundsException extends Exception {
    //@ pure
    public InsufficientfundsException(String message) {
        super(message);
    }
}