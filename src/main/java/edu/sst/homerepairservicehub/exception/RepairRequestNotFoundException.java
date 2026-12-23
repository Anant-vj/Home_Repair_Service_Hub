package edu.sst.homerepairservicehub.exception;

public class RepairRequestNotFoundException extends RuntimeException {

    public RepairRequestNotFoundException(Long id) {
        super("Repair request not found: " + id);
    }

    public RepairRequestNotFoundException(String message) {
        super(message);
    }
}
