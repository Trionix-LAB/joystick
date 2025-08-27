package com.trionix.joystick.actions;

/**
 * Enumeration of all ROV-specific actions that can be triggered by controller gestures.
 * Covers movement controls, automation modes, UI controls, and equipment operations.
 * 
 * @deprecated This enum is deprecated as part of the migration to a generic action system.
 * Use string-based action identifiers with the ActionRegistry instead.
 * 
 * Migration guide:
 * - Replace ActionId.DRIVE_SET_HEAVE with string "drive_set_heave"
 * - Use ActionRegistry.register() to register custom actions
 * - Update YAML profiles to use string action identifiers
 * - Implement the Action interface for custom actions
 * 
 * This enum will be removed in a future version.
 */
@Deprecated(since = "2.0.0", forRemoval = true)
public enum ActionId {
    // Movement controls - primary ROV motion
    DRIVE_SET_HEAVE,     // Vertical movement (up/down)
    DRIVE_SET_SURGE,     // Forward/backward movement
    DRIVE_SET_SWAY,      // Left/right movement
    DRIVE_SET_YAW_POS,   // Rotate clockwise
    DRIVE_SET_YAW_NEG,   // Rotate counter-clockwise
    DRIVE_SET_YAW_STOP,  // Stop rotation
    
    // Automation modes
    HOLD_DEPTH_TRIM_ON,  // Enable depth hold mode
    HOLD_HEADING_ON,     // Enable heading hold mode
    
    // UI controls
    UI_CYCLE_SPEED_MODE,   // Cycle through speed modes
    UI_TOGGLE_ARM_MODE,    // Toggle manipulator arm mode
    
    // Equipment controls - lights and camera
    LIGHTS_CYCLE_INTENSITY,    // Cycle through light intensity levels
    CAMERA_SNAPSHOT,           // Take camera snapshot
    CAMERA_TILT_UP_CONT,       // Continuous camera tilt up
    CAMERA_TILT_DOWN_CONT,     // Continuous camera tilt down
    
    // Manipulator controls
    GRIP_OPEN,   // Open gripper
    GRIP_CLOSE   // Close gripper
}