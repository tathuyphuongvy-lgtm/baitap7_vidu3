package vn.iotstar.services;

public class ServiceImageException extends RuntimeException {

    public ServiceImageException(String message) {
        super(message);
    }

    public ServiceImageException(String message, Throwable cause) {
        super(message, cause);
    }
}
