package com.codewithmosh.store.exceptions;

public class NotFoundException extends RuntimeException {
    public NotFoundException(String what) { super(what + " not found"); }
}