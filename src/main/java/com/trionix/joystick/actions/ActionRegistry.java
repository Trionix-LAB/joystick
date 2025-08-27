package com.trionix.joystick.actions;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe registry for managing custom actions in the generic action system.
 * Allows runtime registration and lookup of actions using string identifiers.
 */
public class ActionRegistry {
    private final ConcurrentHashMap<String, Action> actions = new ConcurrentHashMap<>();
    
    /**
     * Register an action with the system.
     * 
     * @param action the action to register
     * @throws IllegalArgumentException if action is null, has null/empty ID, or ID is already registered
     */
    public void register(Action action) {
        register(action, false);
    }
    
    /**
     * Register an action, optionally replacing existing registration.
     * 
     * @param action the action to register
     * @param replace whether to replace existing action with same ID
     * @throws IllegalArgumentException if action is null, has null/empty ID, or ID already exists and replace is false
     */
    public void register(Action action, boolean replace) {
        if (action == null) {
            throw new IllegalArgumentException("Action cannot be null");
        }
        
        String actionId = action.getId();
        if (actionId == null || actionId.trim().isEmpty()) {
            throw new IllegalArgumentException("Action ID cannot be null or empty");
        }
        
        if (!replace && actions.containsKey(actionId)) {
            throw new IllegalArgumentException("Action with ID '" + actionId + "' is already registered. Use replace=true to override.");
        }
        
        actions.put(actionId, action);
    }
    
    /**
     * Get an action by its identifier.
     * 
     * @param actionId the action identifier
     * @return the action, or null if not found
     */
    public Action get(String actionId) {
        if (actionId == null) {
            return null;
        }
        return actions.get(actionId);
    }
    
    /**
     * Check if an action is registered with the given identifier.
     * 
     * @param actionId the action identifier to check
     * @return true if the action is registered, false otherwise
     */
    public boolean isRegistered(String actionId) {
        if (actionId == null) {
            return false;
        }
        return actions.containsKey(actionId);
    }
    
    /**
     * Get all registered action identifiers.
     * 
     * @return immutable set of all registered action IDs
     */
    public Set<String> getRegisteredActions() {
        return Set.copyOf(actions.keySet());
    }
    
    /**
     * Remove an action from the registry.
     * 
     * @param actionId the action identifier to remove
     * @return the removed action, or null if not found
     */
    public Action unregister(String actionId) {
        if (actionId == null) {
            return null;
        }
        return actions.remove(actionId);
    }
    
    /**
     * Clear all registered actions.
     */
    public void clear() {
        actions.clear();
    }
    
    /**
     * Get the number of registered actions.
     * 
     * @return the count of registered actions
     */
    public int size() {
        return actions.size();
    }
    
    /**
     * Check if the registry is empty.
     * 
     * @return true if no actions are registered, false otherwise
     */
    public boolean isEmpty() {
        return actions.isEmpty();
    }
}