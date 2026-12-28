package com.abdel.jobtracker.exception;

public class ApplicationNotFoundException extends RuntimeException {

    public ApplicationNotFoundException(Long id) {
        super("Job application %d not found".formatted(id));
    }
}
