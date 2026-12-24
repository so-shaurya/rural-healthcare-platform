package org.sih.healthcare.exception;

/** A downstream frozen-engine wrapper did not provide a usable response. */
public class MlServiceUnavailableException extends RuntimeException {
    public MlServiceUnavailableException(String message, Throwable cause) { super(message, cause); }
    public MlServiceUnavailableException(String message) { super(message); }
}
