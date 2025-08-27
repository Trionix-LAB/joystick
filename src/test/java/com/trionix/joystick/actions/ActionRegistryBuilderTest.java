package com.trionix.joystick.actions;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ActionRegistryBuilderTest {
    
    private ActionRegistryBuilder builder;
    private TestAction testAction1;
    private TestAction testAction2;
    private TestAction testAction3;
    
    @BeforeEach
    void setUp() {
        builder = new ActionRegistryBuilder();
        testAction1 = new TestAction("DRIVE_SET_HEAVE");
        testAction2 = new TestAction("DRIVE_SET_SURGE");
        testAction3 = new TestAction("DRIVE_SET_SWAY");
    }
    
    @Test
    @DisplayName("Should build empty registry")
    void shouldBuildEmptyRegistry() {
        ActionRegistry registry = builder.build();
        
        assertTrue(registry.isEmpty());
        assertEquals(0, registry.size());
        assertTrue(registry.getRegisteredActions().isEmpty());
    }
    
    @Test
    @DisplayName("Should add single action and build registry")
    void shouldAddSingleActionAndBuildRegistry() {
        ActionRegistry registry = builder
            .add(testAction1)
            .build();
        
        assertEquals(1, registry.size());
        assertEquals(testAction1, registry.get("DRIVE_SET_HEAVE"));
        assertTrue(registry.isRegistered("DRIVE_SET_HEAVE"));
    }
    
    @Test
    @DisplayName("Should add multiple actions with method chaining")
    void shouldAddMultipleActionsWithMethodChaining() {
        ActionRegistry registry = builder
            .add(testAction1)
            .add(testAction2)
            .add(testAction3)
            .build();
        
        assertEquals(3, registry.size());
        assertEquals(testAction1, registry.get("DRIVE_SET_HEAVE"));
        assertEquals(testAction2, registry.get("DRIVE_SET_SURGE"));
        assertEquals(testAction3, registry.get("DRIVE_SET_SWAY"));
    }
    
    @Test
    @DisplayName("Should add action with replace flag")
    void shouldAddActionWithReplaceFlag() {
        TestAction replacementAction = new TestAction("DRIVE_SET_HEAVE");
        
        ActionRegistry registry = builder
            .add(testAction1)
            .add(replacementAction, true)
            .build();
        
        assertEquals(1, registry.size());
        assertEquals(replacementAction, registry.get("DRIVE_SET_HEAVE"));
    }
    
    @Test
    @DisplayName("Should throw exception when adding duplicate without replace flag")
    void shouldThrowExceptionWhenAddingDuplicateWithoutReplaceFlag() {
        TestAction duplicateAction = new TestAction("DRIVE_SET_HEAVE");
        
        builder.add(testAction1);
        
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> builder.add(duplicateAction)
        );
        assertEquals("Action with ID 'DRIVE_SET_HEAVE' is already registered. Use replace=true to override.", exception.getMessage());
    }
    
    @Test
    @DisplayName("Should add multiple actions using varargs")
    void shouldAddMultipleActionsUsingVarargs() {
        ActionRegistry registry = builder
            .addAll(testAction1, testAction2, testAction3)
            .build();
        
        assertEquals(3, registry.size());
        assertEquals(testAction1, registry.get("DRIVE_SET_HEAVE"));
        assertEquals(testAction2, registry.get("DRIVE_SET_SURGE"));
        assertEquals(testAction3, registry.get("DRIVE_SET_SWAY"));
    }
    
    @Test
    @DisplayName("Should add multiple actions using iterable")
    void shouldAddMultipleActionsUsingIterable() {
        List<Action> actions = Arrays.asList(testAction1, testAction2, testAction3);
        
        ActionRegistry registry = builder
            .addAll(actions)
            .build();
        
        assertEquals(3, registry.size());
        assertEquals(testAction1, registry.get("DRIVE_SET_HEAVE"));
        assertEquals(testAction2, registry.get("DRIVE_SET_SURGE"));
        assertEquals(testAction3, registry.get("DRIVE_SET_SWAY"));
    }
    
    @Test
    @DisplayName("Should handle null varargs gracefully")
    void shouldHandleNullVarargsGracefully() {
        Action[] nullActions = null;
        
        ActionRegistry registry = builder
            .addAll(nullActions)
            .build();
        
        assertTrue(registry.isEmpty());
        assertEquals(0, registry.size());
    }
    
    @Test
    @DisplayName("Should handle null iterable gracefully")
    void shouldHandleNullIterableGracefully() {
        List<Action> nullActions = null;
        
        ActionRegistry registry = builder
            .addAll(nullActions)
            .build();
        
        assertTrue(registry.isEmpty());
        assertEquals(0, registry.size());
    }
    
    @Test
    @DisplayName("Should combine different add methods")
    void shouldCombineDifferentAddMethods() {
        List<Action> actionList = Arrays.asList(testAction2, testAction3);
        
        ActionRegistry registry = builder
            .add(testAction1)
            .addAll(actionList)
            .build();
        
        assertEquals(3, registry.size());
        assertEquals(testAction1, registry.get("DRIVE_SET_HEAVE"));
        assertEquals(testAction2, registry.get("DRIVE_SET_SURGE"));
        assertEquals(testAction3, registry.get("DRIVE_SET_SWAY"));
    }
    
    @Test
    @DisplayName("Should track size during building")
    void shouldTrackSizeDuringBuilding() {
        assertTrue(builder.isEmpty());
        assertEquals(0, builder.size());
        
        builder.add(testAction1);
        assertFalse(builder.isEmpty());
        assertEquals(1, builder.size());
        
        builder.add(testAction2);
        assertEquals(2, builder.size());
        
        builder.addAll(testAction3);
        assertEquals(3, builder.size());
    }
    
    @Test
    @DisplayName("Should throw exception for null action in varargs")
    void shouldThrowExceptionForNullActionInVarargs() {
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> builder.addAll(testAction1, null, testAction2)
        );
        assertEquals("Action cannot be null", exception.getMessage());
    }
    
    @Test
    @DisplayName("Should throw exception for null action in iterable")
    void shouldThrowExceptionForNullActionInIterable() {
        List<Action> actionsWithNull = Arrays.asList(testAction1, null, testAction2);
        
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> builder.addAll(actionsWithNull)
        );
        assertEquals("Action cannot be null", exception.getMessage());
    }
    
    @Test
    @DisplayName("Should throw exception for action with null ID")
    void shouldThrowExceptionForActionWithNullId() {
        TestAction nullIdAction = new TestAction(null);
        
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> builder.add(nullIdAction)
        );
        assertEquals("Action ID cannot be null or empty", exception.getMessage());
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