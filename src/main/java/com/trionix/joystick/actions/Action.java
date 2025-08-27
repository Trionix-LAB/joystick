package com.trionix.joystick.actions;

/**
 * Interface for executable actions that can be triggered by controller gestures.
 * Each action has a unique string identifier and can be invoked with context information.
 */
public interface Action {
    /**
     * Get the unique string identifier for this action.
     * 
     * @return the string identifier that uniquely identifies this action (e.g., "move_forward", "take_screenshot")
     */
    String getId();
    
    /**
     * Execute this action with the provided context.
     * Implementations should not block the calling thread for extended periods.
     * 
     * @param ctx the action context containing event details and system state
     */
    void invoke(ActionContext ctx);
}