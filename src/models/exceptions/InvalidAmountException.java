package models.exceptions;
public class InvalidAmountException extends Exception{
    /*@ public normal_behavior
      @ pure
      @*/
    public InvalidAmountException(String message) {
        super(message);
    }
}