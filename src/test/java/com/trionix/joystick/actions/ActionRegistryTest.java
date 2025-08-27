package com.trionix.joystick.actions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ActionRegistryTest {
    
    private ActionRegistry registry;
    private TestAction testAction1;
    private TestAction testAction2;
    
    @BeforeEach
    void setUp() {
        registry = new ActionRegistry();
        testAction1 = new TestAction("DRIVE_SET_HEAVE");
        testAction2 = new TestAction("DRIVE_SET_SURGE");
    }
    
    @Test
    @DisplayName("Should register and retrieve action successfully")
    void shouldRegisterAndRetrieveAction() {
        registry.register(testAction1);
        
        Action retrieved = registry.get("DRIVE_SET_HEAVE");
        assertEquals(testAction1, retrieved);
        assertEquals("DRIVE_SET_HEAVE", retrieved.getId());
        assertTrue(registry.isRegistered("DRIVE_SET_HEAVE"));
        assertEquals(1, registry.size());
        assertFalse(registry.isEmpty());
    }
    
    @Test
    @DisplayName("Should handle multiple action registrations")
    void shouldRegisterMultipleActions() {
        registry.register(testAction1);
        registry.register(testAction2);
        
        assertEquals(testAction1, registry.get("DRIVE_SET_HEAVE"));
        assertEquals(testAction2, registry.get("DRIVE_SET_SURGE"));
        assertEquals(2, registry.size());
        
        Set<String> registeredActions = registry.getRegisteredActions();
        assertEquals(2, registeredActions.size());
        assertTrue(registeredActions.contains("DRIVE_SET_HEAVE"));
        assertTrue(registeredActions.contains("DRIVE_SET_SURGE"));
    }
    
    @Test
    @DisplayName("Should throw exception for null action")
    void shouldThrowExceptionForNullAction() {
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> registry.register(null)
        );
        assertEquals("Action cannot be null", exception.getMessage());
    }
    
    @Test
    @DisplayName("Should throw exception for null action ID")
    void shouldThrowExceptionForNullActionId() {
        TestAction nullIdAction = new TestAction(null);
        
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> registry.register(nullIdAction)
        );
        assertEquals("Action ID cannot be null or empty", exception.getMessage());
    }
    
    @Test
    @DisplayName("Should throw exception for duplicate action ID")
    void shouldThrowExceptionForDuplicateActionId() {
        registry.register(testAction1);
        
        TestAction duplicateAction = new TestAction("DRIVE_SET_HEAVE");
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> registry.register(duplicateAction)
        );
        assertEquals("Action with ID 'DRIVE_SET_HEAVE' is already registered. Use replace=true to override.", exception.getMessage());
    }
    
    @Test
    @DisplayName("Should allow replacement when replace flag is true")
    void shouldAllowReplacementWhenReplaceFlagIsTrue() {
        registry.register(testAction1);
        
        TestAction replacementAction = new TestAction("DRIVE_SET_HEAVE");
        registry.register(replacementAction, true);
        
        assertEquals(replacementAction, registry.get("DRIVE_SET_HEAVE"));
        assertEquals(1, registry.size());
    }
    
    @Test
    @DisplayName("Should return null for non-existent action")
    void shouldReturnNullForNonExistentAction() {
        assertNull(registry.get("NON_EXISTENT"));
        assertNull(registry.get((String) null));
        assertFalse(registry.isRegistered("NON_EXISTENT"));
        assertFalse(registry.isRegistered((String) null));
    }
    
    @Test
    @DisplayName("Should unregister action successfully")
    void shouldUnregisterActionSuccessfully() {
        registry.register(testAction1);
        registry.register(testAction2);
        
        Action removed = registry.unregister("DRIVE_SET_HEAVE");
        assertEquals(testAction1, removed);
        assertNull(registry.get("DRIVE_SET_HEAVE"));
        assertFalse(registry.isRegistered("DRIVE_SET_HEAVE"));
        assertEquals(1, registry.size());
        
        // Other action should still be there
        assertEquals(testAction2, registry.get("DRIVE_SET_SURGE"));
    }
    
    @Test
    @DisplayName("Should clear all actions")
    void shouldClearAllActions() {
        registry.register(testAction1);
        registry.register(testAction2);
        assertEquals(2, registry.size());
        
        registry.clear();
        
        assertEquals(0, registry.size());
        assertTrue(registry.isEmpty());
        assertNull(registry.get("DRIVE_SET_HEAVE"));
        assertNull(registry.get("DRIVE_SET_SURGE"));
        assertTrue(registry.getRegisteredActions().isEmpty());
    }
    
    @Test
    @DisplayName("Should return immutable set of registered actions")
    void shouldReturnImmutableSetOfRegisteredActions() {
        registry.register(testAction1);
        
        Set<String> registeredActions = registry.getRegisteredActions();
        assertEquals(1, registeredActions.size());
        assertTrue(registeredActions.contains("DRIVE_SET_HEAVE"));
        
        // Should be immutable
        assertThrows(UnsupportedOperationException.class, () -> 
            registeredActions.add("NEW_ACTION"));
    }
    
    /**
     * Test implementation of Action interface for testing purposes.
     */
    private static class TestAction implements Action {
        private final String actionId;
        
        public TestAction(String actionId) {
            this.actionId = actionId;
        }
        
        @Override
        public String getId() {
            return actionId;
        }
        
        @Override
        public void invoke(ActionContext ctx) {
            // Test implementation - do nothing
        }
    }
}