package com.grocery.productmanagement.exception;

/**
 * Thrown by the service layer when a business rule is violated
 * (e.g. price &lt;= 0.00 or quantity &lt; 0).
 */
public class InvalidProductException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public InvalidProductException(String message) {
        super(message);
    }
}
