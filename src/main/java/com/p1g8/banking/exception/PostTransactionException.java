package com.p1g8.banking.exception;

//US-46 Reports secondary Persistence failures after a banking action has completed.
public class PostTransactionException extends  DataAccessException{

    public PostTransactionException(String message, Throwable cause) {
        super(message, cause);
    }
}
