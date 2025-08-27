package com.trionix.joystick.actions;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.InputEvent;

class ConsoleActionTest {
    
    private final ByteArrayOutputStream outputStreamCaptor = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;
    private ActionContext testContext;
    
    @BeforeEach
    void setUp() {
        System.setOut(new PrintStream(outputStreamCaptor));
        
        InputEvent testEvent = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        Map<String, Object> testSystemState = Map.of("test", "value");
    Logger testLogger = LoggerFactory.getLogger("test");
        ActionRegistry testActionRegistry = new ActionRegistry();
        
        testContext = new ActionContext(testEvent, testSystemState, testLogger, testActionRegistry);
    }
    
    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
    }
    
    @Test
    void shouldCreateConsoleActionWithCustomMessage() {
        ConsoleAction action = new ConsoleAction("test_action", "Custom message");
        
        assertEquals("test_action", action.getId());
        assertEquals("Custom message", action.getMessage());
    }
    
    @Test
    void shouldCreateConsoleActionWithDefaultMessage() {
        ConsoleAction action = new ConsoleAction("test_action");
        
        assertEquals("test_action", action.getId());
        assertEquals("Action executed", action.getMessage());
    }
    
    @Test
    void shouldTrimActionId() {
        ConsoleAction action = new ConsoleAction("  test_action  ", "message");
        
        assertEquals("test_action", action.getId());
    }
    
    @Test
    void shouldThrowExceptionForNullActionId() {
        assertThrows(IllegalArgumentException.class, () -> 
            new ConsoleAction(null, "message"));
    }
    
    @Test
    void shouldThrowExceptionForEmptyActionId() {
        assertThrows(IllegalArgumentException.class, () -> 
            new ConsoleAction("", "message"));
        
        assertThrows(IllegalArgumentException.class, () -> 
            new ConsoleAction("   ", "message"));
    }
    
    @Test
    void shouldHandleNullMessage() {
        ConsoleAction action = new ConsoleAction("test_action", null);
        
        assertEquals("Action executed", action.getMessage());
    }
    
    @Test
    void shouldInvokeAndPrintToConsole() {
        ConsoleAction action = new ConsoleAction("test_action", "Test message");
        
        action.invoke(testContext);
        
        String output = outputStreamCaptor.toString();
        assertTrue(output.contains("[test_action]"));
        assertTrue(output.contains("Test message"));
        assertTrue(output.contains("InputEvent"));
    }
    
    @Test
    void shouldFormatOutputCorrectly() {
        ConsoleAction action = new ConsoleAction("move_forward", "Moving forward");
        
        action.invoke(testContext);
        
        String output = outputStreamCaptor.toString().trim();
        assertTrue(output.startsWith("[move_forward] Moving forward -"));
        assertTrue(output.contains("Control.A"));
        assertTrue(output.contains("PRESS"));
    }
    
    @Test
    void shouldImplementEqualsBasedOnActionId() {
        ConsoleAction action1 = new ConsoleAction("test_action", "Message 1");
        ConsoleAction action2 = new ConsoleAction("test_action", "Message 2");
        ConsoleAction action3 = new ConsoleAction("other_action", "Message 1");
        
        assertEquals(action1, action2); // Same ID, different message
        assertNotEquals(action1, action3); // Different ID
        assertNotEquals(action1, null);
        assertNotEquals(action1, "not an action");
    }
    
    @Test
    void shouldImplementHashCodeBasedOnActionId() {
        ConsoleAction action1 = new ConsoleAction("test_action", "Message 1");
        ConsoleAction action2 = new ConsoleAction("test_action", "Message 2");
        
        assertEquals(action1.hashCode(), action2.hashCode());
    }
    
    @Test
    void shouldImplementToString() {
        ConsoleAction action = new ConsoleAction("test_action", "Test message");
        
        String toString = action.toString();
        assertTrue(toString.contains("ConsoleAction"));
        assertTrue(toString.contains("test_action"));
        assertTrue(toString.contains("Test message"));
    }
}