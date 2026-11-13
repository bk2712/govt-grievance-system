package com.example.demo.exception;

import com.example.demo.entity.enums.ApplicationStatus;

public class InvalidStatusTransitionException extends BadRequestException {
    public InvalidStatusTransitionException(ApplicationStatus from, ApplicationStatus to) {
        super("Illegal status transition: %s -> %s".formatted(from, to));
    }
}
