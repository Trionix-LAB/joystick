package com.trionix.joystick.actions;

import java.util.Map;

import org.slf4j.Logger;

import com.trionix.joystick.events.InputEvent;

/**
 * Context information provided to actions during execution.
 * Contains the triggering input event, system state, logging interface, and action registry for cross-action communication.
 */
public class ActionContext {
    private final InputEvent inputEvent;
    private final Map<String, Object> systemState;
    private final Logger logger;
    private final ActionRegistry actionRegistry;
    
    /**
     * Create a new action context.
     * 
     * @param inputEvent the input event that triggered this action
     * @param systemState current system state as key-value pairs
     * @param logger logger for action execution messages
     * @param actionRegistry the action registry for cross-action communication
     */
    public ActionContext(InputEvent inputEvent, Map<String, Object> systemState, Logger logger, ActionRegistry actionRegistry) {
        this.inputEvent = inputEvent;
        this.systemState = Map.copyOf(systemState); // Defensive copy
        this.logger = logger;
        this.actionRegistry = actionRegistry;
    }
    
    /**
     * Create a new action context without action registry (for backward compatibility).
     * 
     * @param inputEvent the input event that triggered this action
     * @param systemState current system state as key-value pairs
     * @param logger logger for action execution messages
     * @deprecated Use constructor with ActionRegistry parameter instead
     */
    @Deprecated
    public ActionContext(InputEvent inputEvent, Map<String, Object> systemState, Logger logger) {
        this.inputEvent = inputEvent;
        this.systemState = Map.copyOf(systemState); // Defensive copy
        this.logger = logger;
        this.actionRegistry = null; // Will be null for backward compatibility
    }
    
    /**
     * Get the input event that triggered this action.
     * 
     * @return the triggering input event
     */
    public InputEvent getInputEvent() {
        return inputEvent;
    }
    
    /**
     * Get the current system state.
     * 
     * @return immutable map of system state
     */
    public Map<String, Object> getSystemState() {
        return systemState;
    }
    
    /**
     * Get a specific system state value.
     * 
     * @param key the state key
     * @return the state value, or null if not present
     */
    public Object getSystemState(String key) {
        return systemState.get(key);
    }
    
    /**
     * Get a typed system state value.
     * 
     * @param <T> the expected type
     * @param key the state key
     * @param type the expected class type
     * @return the typed state value, or null if not present or wrong type
     */
    @SuppressWarnings("unchecked")
    public <T> T getSystemState(String key, Class<T> type) {
        Object value = systemState.get(key);
        if (value != null && type.isInstance(value)) {
            return (T) value;
        }
        return null;
    }
    
    /**
     * Get the logger for action execution messages.
     * 
     * @return the logger instance
     */
    public Logger getLogger() {
        return logger;
    }
    
    /**
     * Get access to the action registry for cross-action communication.
     * 
     * @return the action registry, or null if not provided (backward compatibility mode)
     */
    public ActionRegistry getActionRegistry() {
        return actionRegistry;
    }
}