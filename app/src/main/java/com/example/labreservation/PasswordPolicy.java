package com.example.labreservation;

final class PasswordPolicy {

    static final int MINIMUM_LENGTH = 8;

    private PasswordPolicy() {
    }

    static boolean isLongEnough(String password) {
        return password != null && password.length() >= MINIMUM_LENGTH;
    }

    static boolean matches(String password, String confirmation) {
        return password != null && password.equals(confirmation);
    }
}
