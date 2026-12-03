package models.exceptions;
public class InvalidAmountException extends Exception{
    //@ pure
    public InvalidAmountException(String message) {
        super(message);
    }
}