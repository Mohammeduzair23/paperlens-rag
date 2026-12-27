package com.paperlens.exceptions;

/** Also used when a resource exists but belongs to someone else: the caller must not be able to tell. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource) {
        super(resource + " not found");
    }
}