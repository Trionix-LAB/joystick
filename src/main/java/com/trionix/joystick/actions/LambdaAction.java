package com.trionix.joystick.actions;

import java.util.function.Consumer;

/**
 * Generic action implementation that executes a lambda function or method reference.
 * Provides maximum flexibility for creating custom actions without implementing the Action interface.
 */
public class LambdaAction implements Action {
    private final String actionId;
    private final Consumer<ActionContext> handler;
    
    /**
     * Create a lambda action with a custom handler function.
     * 
     * @param actionId the unique identifier for this action
     * @param handler the function to execute when the action is invoked
     * @throws IllegalArgumentException if actionId is null/empty or handler is null
     */
    public LambdaAction(String actionId, Consumer<ActionContext> handler) {
        if (actionId == null || actionId.trim().isEmpty()) {
            throw new IllegalArgumentException("Action ID cannot be null or empty");
        }
        if (handler == null) {
            throw new IllegalArgumentException("Handler cannot be null");
        }
        
        this.actionId = actionId.trim();
        this.handler = handler;
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        try {
            handler.accept(ctx);
        } catch (Exception e) {
            // Log the error but don't let it crash the action system
            if (ctx.getLogger() != null) {
                ctx.getLogger().error("LambdaAction execution failed for '{}' : {}", actionId, e.getMessage(), e);
            }
            throw new RuntimeException("LambdaAction execution failed for '" + actionId + "'", e);
        }
    }
    
    /**
     * Get the handler function.
     * 
     * @return the consumer function that handles action execution
     */
    public Consumer<ActionContext> getHandler() {
        return handler;
    }
    
    @Override
    public String toString() {
        return String.format("LambdaAction{id='%s', handler=%s}", actionId, handler.getClass().getSimpleName());
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        
        LambdaAction that = (LambdaAction) obj;
        return actionId.equals(that.actionId);
    }
    
    @Override
    public int hashCode() {
        return actionId.hashCode();
    }
}