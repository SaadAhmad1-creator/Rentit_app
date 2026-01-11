package com.example.rentit.utils;

public class UiUtils {
    /**
     * Matches the JavaScript: user.name.split(' ')[0]
     * To show "Welcome, John" instead of "John Doe"
     */
    public static String getFirstName(String fullName) {
        if (fullName == null || fullName.isEmpty()) return "User";
        return fullName.split(" ")[0];
    }
}
