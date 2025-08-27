package com.trionix.joystick.events;

/**
 * Normalized input event representing a single controller input change.
 * Contains device identification, control type, event kind, value, and timestamp.
 */
public record InputEvent(
    int deviceId,
    Control control,
    Kind kind,
    float value,
    long monoNanos
) {
    /**
     * Type of input event
     */
    public enum Kind {
        /** Button pressed down */
        PRESS,
        /** Button released */
        RELEASE,
        /** Analog axis value changed */
        AXIS
    }
}