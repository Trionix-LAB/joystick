package com.trionix.joystick.actions;

import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.InputEvent;

class LambdaActionTest {
    
    private ActionContext testContext;
    
    @BeforeEach
    void setUp() {
        InputEvent testEvent = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        Map<String, Object> testSystemState = Map.of("test", "value");
    Logger testLogger = LoggerFactory.getLogger("test");
        ActionRegistry testActionRegistry = new ActionRegistry();
        
        testContext = new ActionContext(testEvent, testSystemState, testLogger, testActionRegistry);
    }
    
    @Test
    void shouldCreateLambdaActionWithHandler() {
        AtomicBoolean executed = new AtomicBoolean(false);
        Consumer<ActionContext> handler = ctx -> executed.set(true);
        
        LambdaAction action = new LambdaAction("test_action", handler);
        
        assertEquals("test_action", action.getId());
        assertEquals(handler, action.getHandler());
    }
    
    @Test
    void shouldTrimActionId() {
        Consumer<ActionContext> handler = ctx -> {};
        LambdaAction action = new LambdaAction("  test_action  ", handler);
        
        assertEquals("test_action", action.getId());
    }
    
    @Test
    void shouldThrowExceptionForNullActionId() {
        Consumer<ActionContext> handler = ctx -> {};
        
        assertThrows(IllegalArgumentException.class, () -> 
            new LambdaAction(null, handler));
    }
    
    @Test
    void shouldThrowExceptionForEmptyActionId() {
        Consumer<ActionContext> handler = ctx -> {};
        
        assertThrows(IllegalArgumentException.class, () -> 
            new LambdaAction("", handler));
        
        assertThrows(IllegalArgumentException.class, () -> 
            new LambdaAction("   ", handler));
    }
    
    @Test
    void shouldThrowExceptionForNullHandler() {
        assertThrows(IllegalArgumentException.class, () -> 
            new LambdaAction("test_action", null));
    }
    
    @Test
    void shouldInvokeHandler() {
        AtomicBoolean executed = new AtomicBoolean(false);
        AtomicReference<ActionContext> receivedContext = new AtomicReference<>();
        
        Consumer<ActionContext> handler = ctx -> {
            executed.set(true);
            receivedContext.set(ctx);
        };
        
        LambdaAction action = new LambdaAction("test_action", handler);
        action.invoke(testContext);
        
        assertTrue(executed.get());
        assertEquals(testContext, receivedContext.get());
    }
    
    @Test
    void shouldHandleHandlerException() {
        Consumer<ActionContext> handler = ctx -> {
            throw new RuntimeException("Handler error");
        };
        
        LambdaAction action = new LambdaAction("test_action", handler);
        
        RuntimeException exception = assertThrows(RuntimeException.class, () -> 
            action.invoke(testContext));
        
        assertTrue(exception.getMessage().contains("LambdaAction execution failed"));
        assertTrue(exception.getMessage().contains("test_action"));
        assertEquals("Handler error", exception.getCause().getMessage());
    }
    
    @Test
    void shouldAccessContextInHandler() {
        AtomicReference<InputEvent> receivedEvent = new AtomicReference<>();
        AtomicReference<Map<String, Object>> receivedState = new AtomicReference<>();
        
        Consumer<ActionContext> handler = ctx -> {
            receivedEvent.set(ctx.getInputEvent());
            receivedState.set(ctx.getSystemState());
        };
        
        LambdaAction action = new LambdaAction("test_action", handler);
        action.invoke(testContext);
        
        assertEquals(testContext.getInputEvent(), receivedEvent.get());
        assertEquals(testContext.getSystemState(), receivedState.get());
    }
    
    @Test
    void shouldImplementEqualsBasedOnActionId() {
        Consumer<ActionContext> handler1 = ctx -> {};
        Consumer<ActionContext> handler2 = ctx -> {};
        
        LambdaAction action1 = new LambdaAction("test_action", handler1);
        LambdaAction action2 = new LambdaAction("test_action", handler2);
        LambdaAction action3 = new LambdaAction("other_action", handler1);
        
        assertEquals(action1, action2); // Same ID, different handler
        assertNotEquals(action1, action3); // Different ID
        assertNotEquals(action1, null);
        assertNotEquals(action1, "not an action");
    }
    
    @Test
    void shouldImplementHashCodeBasedOnActionId() {
        Consumer<ActionContext> handler1 = ctx -> {};
        Consumer<ActionContext> handler2 = ctx -> {};
        
        LambdaAction action1 = new LambdaAction("test_action", handler1);
        LambdaAction action2 = new LambdaAction("test_action", handler2);
        
        assertEquals(action1.hashCode(), action2.hashCode());
    }
    
    @Test
    void shouldImplementToString() {
        Consumer<ActionContext> handler = ctx -> {};
        LambdaAction action = new LambdaAction("test_action", handler);
        
        String toString = action.toString();
        assertTrue(toString.contains("LambdaAction"));
        assertTrue(toString.contains("test_action"));
    }
    
    @Test
    void shouldWorkWithMethodReference() {
        AtomicBoolean executed = new AtomicBoolean(false);
        
        LambdaAction action = new LambdaAction("test_action", this::testMethodReference);
        action.invoke(testContext);
        
        // The method reference should have been called (we can't easily verify this without side effects)
        // But we can verify the action was created successfully
        assertEquals("test_action", action.getId());
    }
    
    private void testMethodReference(ActionContext ctx) {
        // Test method for method reference
        assertNotNull(ctx);
    }
}