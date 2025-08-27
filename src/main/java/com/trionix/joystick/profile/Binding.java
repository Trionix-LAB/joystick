package com.trionix.joystick.profile;

/**
 * Represents a single gesture-to-action binding from a YAML profile.
 * Maps controller gestures (like "A.press" or "LY<-0.1") to custom actions.
 */
public record Binding(
    String gesture,
    String action
) {
    /**
     * Creates a new binding with validation that neither field is null or empty.
     * 
     * @param gesture the gesture pattern (e.g., "A.press", "LY>0.1")
     * @param action the action identifier (e.g., "move_forward")
     */
    public Binding {
        if (gesture == null || gesture.trim().isEmpty()) {
            throw new IllegalArgumentException("Gesture cannot be null or empty");
        }
        if (action == null || action.trim().isEmpty()) {
            throw new IllegalArgumentException("Action cannot be null or empty");
        }
    }
}