package models.exceptions;

public class OverdraftExceededException extends Exception {
    //@ pure
    public OverdraftExceededException(String message) {
        super(message);
    }
}