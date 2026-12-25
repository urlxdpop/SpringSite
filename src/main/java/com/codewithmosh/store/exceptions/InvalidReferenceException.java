package com.codewithmosh.store.exceptions;

public class InvalidReferenceException extends RuntimeException {
    public InvalidReferenceException(String what) {
        super(what + " does not exist");
    }
}
