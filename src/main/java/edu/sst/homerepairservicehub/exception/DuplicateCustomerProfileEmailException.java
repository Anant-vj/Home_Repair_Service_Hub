package edu.sst.homerepairservicehub.exception;

public class DuplicateCustomerProfileEmailException extends RuntimeException {

    public DuplicateCustomerProfileEmailException(String email) {
        super("Contact email is already in use: " + email);
    }

    public DuplicateCustomerProfileEmailException(String email, Throwable cause) {
        super("Contact email is already in use: " + email, cause);
    }
}
