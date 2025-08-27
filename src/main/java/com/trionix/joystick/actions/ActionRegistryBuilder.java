package com.trionix.joystick.actions;

/**
 * Builder for creating ActionRegistry instances with fluent API.
 * Provides convenient methods for registering multiple actions during construction.
 */
public class ActionRegistryBuilder {
    private final ActionRegistry registry = new ActionRegistry();
    
    /**
     * Add an action to the registry being built.
     * 
     * @param action the action to add
     * @return this builder for method chaining
     * @throws IllegalArgumentException if action is null, has null/empty ID, or ID is already registered
     */
    public ActionRegistryBuilder add(Action action) {
        registry.register(action);
        return this;
    }
    
    /**
     * Add an action to the registry, optionally replacing existing registration.
     * 
     * @param action the action to add
     * @param replace whether to replace existing action with same ID
     * @return this builder for method chaining
     * @throws IllegalArgumentException if action is null, has null/empty ID, or ID already exists and replace is false
     */
    public ActionRegistryBuilder add(Action action, boolean replace) {
        registry.register(action, replace);
        return this;
    }
    
    /**
     * Add multiple actions to the registry.
     * 
     * @param actions the actions to add
     * @return this builder for method chaining
     * @throws IllegalArgumentException if any action is null, has null/empty ID, or ID is already registered
     */
    public ActionRegistryBuilder addAll(Action... actions) {
        if (actions != null) {
            for (Action action : actions) {
                registry.register(action);
            }
        }
        return this;
    }
    
    /**
     * Add multiple actions to the registry from an iterable.
     * 
     * @param actions the actions to add
     * @return this builder for method chaining
     * @throws IllegalArgumentException if any action is null, has null/empty ID, or ID is already registered
     */
    public ActionRegistryBuilder addAll(Iterable<Action> actions) {
        if (actions != null) {
            for (Action action : actions) {
                registry.register(action);
            }
        }
        return this;
    }
    
    /**
     * Build the final action registry.
     * Once built, this builder should not be used again.
     * 
     * @return the configured action registry
     */
    public ActionRegistry build() {
        return registry;
    }
    
    /**
     * Get the current number of actions in the builder.
     * 
     * @return the count of actions added so far
     */
    public int size() {
        return registry.size();
    }
    
    /**
     * Check if the builder is empty.
     * 
     * @return true if no actions have been added, false otherwise
     */
    public boolean isEmpty() {
        return registry.isEmpty();
    }
}