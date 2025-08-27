package com.trionix.joystick.profile;

/**
 * Exception thrown when profile loading or validation fails.
 * Provides detailed error messages for troubleshooting YAML profile issues.
 */
public class ProfileLoadException extends Exception {
    
    public ProfileLoadException(String message) {
        super(message);
    }
    
    public ProfileLoadException(String message, Throwable cause) {
        super(message, cause);
    }
}