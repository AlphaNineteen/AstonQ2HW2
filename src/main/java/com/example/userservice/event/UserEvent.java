package com.example.userservice.event;

public record UserEvent(String email, String operation) {

    public enum Operation {
        CREATED, DELETED
    }
}
