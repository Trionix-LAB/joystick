package com.trionix.joystick.actions;

/**
 * Generic action implementation that outputs messages to the console.
 * Useful for debugging, demonstrations, and simple feedback actions.
 */
public class ConsoleAction implements Action {
    private final String actionId;
    private final String message;
    
    /**
     * Create a console action with a custom message.
     * 
     * @param actionId the unique identifier for this action
     * @param message the message to display when the action is invoked
     * @throws IllegalArgumentException if actionId is null or empty
     */
    public ConsoleAction(String actionId, String message) {
        if (actionId == null || actionId.trim().isEmpty()) {
            throw new IllegalArgumentException("Action ID cannot be null or empty");
        }
        this.actionId = actionId.trim();
        this.message = message != null ? message : "Action executed";
    }
    
    /**
     * Create a console action with a default message.
     * 
     * @param actionId the unique identifier for this action
     * @throws IllegalArgumentException if actionId is null or empty
     */
    public ConsoleAction(String actionId) {
        this(actionId, null);
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        String controlToken = ctx.getInputEvent() != null && ctx.getInputEvent().control() != null
            ? "Control." + ctx.getInputEvent().control().name()
            : "Control.UNKNOWN";
        String kindToken = ctx.getInputEvent() != null && ctx.getInputEvent().kind() != null
            ? ctx.getInputEvent().kind().name()
            : "UNKNOWN";
        String output = String.format("[%s] %s - %s %s - %s", 
            actionId, 
            message, 
            controlToken, 
            kindToken, 
            ctx.getInputEvent());
        System.out.println(output);
        
        // Also log to the context logger if available
        if (ctx.getLogger() != null) {
            ctx.getLogger().info("ConsoleAction executed: {}", actionId);
        }
    }
    
    /**
     * Get the message that will be displayed.
     * 
     * @return the console message
     */
    public String getMessage() {
        return message;
    }
    
    @Override
    public String toString() {
        return String.format("ConsoleAction{id='%s', message='%s'}", actionId, message);
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        
        ConsoleAction that = (ConsoleAction) obj;
        return actionId.equals(that.actionId);
    }
    
    @Override
    public int hashCode() {
        return actionId.hashCode();
    }
}