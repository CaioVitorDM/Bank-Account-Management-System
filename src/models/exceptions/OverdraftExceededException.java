package models.exceptions;

public class OverdraftExceededException extends Exception {
    /*@ public normal_behavior
      @ pure
      @*/
    public OverdraftExceededException(String message) {
        super(message);
    }
}