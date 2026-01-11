package com.example.rentit.models;

/**
 * Represents the currently logged-in user session
 */
public class UserSession {
    public String name;
    public String email;

    public UserSession(String name, String email) {
        this.name = name;
        this.email = email;
    }
}
