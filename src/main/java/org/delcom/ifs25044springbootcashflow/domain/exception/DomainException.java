package org.delcom.ifs25044springbootcashflow.domain.exception;

/** Checked exception dasar untuk seluruh kesalahan domain. */
public class DomainException extends Exception {
    public DomainException(String message) {
        super(message);
    }

    public DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
