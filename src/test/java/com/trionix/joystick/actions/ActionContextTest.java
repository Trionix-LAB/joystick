package com.trionix.joystick.actions;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.InputEvent;

class ActionContextTest {
    
    private InputEvent testEvent;
    private Map<String, Object> testSystemState;
    private Logger testLogger;
    private ActionRegistry testActionRegistry;
    private ActionContext context;
    
    @BeforeEach
    void setUp() {
        testEvent = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        testSystemState = new HashMap<>();
        testSystemState.put("speed_mode", "normal");
        testSystemState.put("depth", 10.5);
        testSystemState.put("armed", true);
    testLogger = LoggerFactory.getLogger("test");
        testActionRegistry = new ActionRegistry();
        
        context = new ActionContext(testEvent, testSystemState, testLogger, testActionRegistry);
    }
    
    @Test
    void shouldReturnInputEvent() {
        assertEquals(testEvent, context.getInputEvent());
    }
    
    @Test
    void shouldReturnImmutableSystemState() {
        Map<String, Object> systemState = context.getSystemState();
        assertEquals(3, systemState.size());
        assertEquals("normal", systemState.get("speed_mode"));
        assertEquals(10.5, systemState.get("depth"));
        assertEquals(true, systemState.get("armed"));
        
        // Should be immutable
        assertThrows(UnsupportedOperationException.class, () -> 
            systemState.put("new_key", "value"));
    }
    
    @Test
    void shouldReturnSystemStateValue() {
        assertEquals("normal", context.getSystemState("speed_mode"));
        assertEquals(10.5, context.getSystemState("depth"));
        assertEquals(true, context.getSystemState("armed"));
        assertNull(context.getSystemState("nonexistent"));
    }
    
    @Test
    void shouldReturnTypedSystemStateValue() {
        assertEquals("normal", context.getSystemState("speed_mode", String.class));
        assertEquals(10.5, context.getSystemState("depth", Double.class));
        assertEquals(true, context.getSystemState("armed", Boolean.class));
        
        // Wrong type should return null
        assertNull(context.getSystemState("speed_mode", Integer.class));
        assertNull(context.getSystemState("depth", String.class));
        
        // Nonexistent key should return null
        assertNull(context.getSystemState("nonexistent", String.class));
    }
    
    @Test
    void shouldReturnLogger() {
        assertEquals(testLogger, context.getLogger());
    }
    
    @Test
    void shouldCreateDefensiveCopyOfSystemState() {
        // Modify original map after context creation
        testSystemState.put("new_key", "new_value");
        
        // Context should not see the change
        assertNull(context.getSystemState("new_key"));
        assertEquals(3, context.getSystemState().size());
    }
    
    @Test
    void shouldHandleEmptySystemState() {
        ActionContext emptyContext = new ActionContext(testEvent, Map.of(), testLogger, testActionRegistry);
        
        assertTrue(emptyContext.getSystemState().isEmpty());
        assertNull(emptyContext.getSystemState("any_key"));
        assertNull(emptyContext.getSystemState("any_key", String.class));
    }
    
    @Test
    void shouldReturnActionRegistry() {
        assertEquals(testActionRegistry, context.getActionRegistry());
    }
}