package com.trionix.joystick.actions;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Routes resolved actions to their implementations for execution.
 * Works with ActionRegistry to execute actions with proper error isolation
 * to prevent failures from blocking input processing.
 */
public class ActionRouter {
    private static final Logger logger = LoggerFactory.getLogger(ActionRouter.class);
    
    private final ActionRegistry actionRegistry;
    
    /**
     * Creates a new ActionRouter with the provided ActionRegistry.
     * 
     * @param actionRegistry the action registry containing registered actions
     * @throws IllegalArgumentException if actionRegistry is null
     */
    public ActionRouter(ActionRegistry actionRegistry) {
        if (actionRegistry == null) {
            throw new IllegalArgumentException("ActionRegistry cannot be null");
        }
        this.actionRegistry = actionRegistry;
    }
    
    /**
     * Routes and executes a list of actions with the provided context.
     * Action execution is isolated - any exceptions thrown by actions will be
     * logged but will not propagate to prevent blocking input processing.
     * 
     * @param actions the list of actions to execute
     * @param context the action context
     */
    public void route(List<Action> actions, ActionContext context) {
        if (actions == null) {
            logger.warn("Cannot route null action list");
            return;
        }
        if (context == null) {
            logger.warn("Cannot route actions with null context");
            return;
        }
        
        for (Action action : actions) {
            if (action == null) {
                logger.warn("Skipping null action in action list");
                continue;
            }
            
            try {
                // Execute action without blocking input processing
                action.invoke(context);
                logger.trace("Successfully executed action: {}", action.getId());
            } catch (Exception e) {
                // Isolate action execution errors to prevent system failure
                logger.error("Action execution failed for {}: {}", action.getId(), e.getMessage(), e);
            }
        }
    }
    
    /**
     * Routes and executes a single action with the provided context.
     * This is a convenience method for routing a single action.
     * 
     * @param action the action to execute
     * @param context the action context
     */
    public void routeAction(Action action, ActionContext context) {
        if (action == null) {
            logger.warn("Cannot route null action");
            return;
        }
        if (context == null) {
            logger.warn("Cannot route action with null context: {}", action.getId());
            return;
        }
        
        try {
            // Execute action without blocking input processing
            action.invoke(context);
            logger.trace("Successfully executed action: {}", action.getId());
        } catch (Exception e) {
            // Isolate action execution errors to prevent system failure
            logger.error("Action execution failed for {}: {}", action.getId(), e.getMessage(), e);
        }
    }
    
    /**
     * Gets the ActionRegistry used by this router.
     * 
     * @return the action registry
     */
    public ActionRegistry getActionRegistry() {
        return actionRegistry;
    }
}