package com.trionix.joystick.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.trionix.joystick.actions.Action;
import com.trionix.joystick.actions.ActionContext;
import com.trionix.joystick.actions.ActionRegistry;
import com.trionix.joystick.actions.ActionRouter;
import com.trionix.joystick.actions.ConsoleAction;
import com.trionix.joystick.binding.BindingResolver;
import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.EventBus;
import com.trionix.joystick.events.InputEvent;
import com.trionix.joystick.input.Normalizer;
import com.trionix.joystick.profile.Binding;
import com.trionix.joystick.profile.Profile;

/**
 * Comprehensive integration test for the generic action system.
 * Tests the complete pipeline from ActionRegistry initialization through event processing,
 * including performance characteristics and error handling.
 */
class GenericSystemIntegrationTest {
    
    private ActionRegistry actionRegistry;
    private EventBus eventBus;
    private Normalizer normalizer;
    private Logger logger;
    
    @BeforeEach
    void setUp() {
        actionRegistry = new ActionRegistry();
        eventBus = new EventBus();
        normalizer = new Normalizer();
    logger = LoggerFactory.getLogger("IntegrationTest");
    }
    
    @Test
    void endToEndPipeline_RegisterActionsLoadProfileProcessEvents_WorksCorrectly() {
        // Step 1: Register custom actions with ActionRegistry
        TestAction moveForwardAction = new TestAction("move_forward");
        TestAction turnRightAction = new TestAction("turn_right");
        ConsoleAction sayHelloAction = new ConsoleAction("say_hello", "Hello World!");
        
        actionRegistry.register(moveForwardAction);
        actionRegistry.register(turnRightAction);
        actionRegistry.register(sayHelloAction);
        
        // Verify actions are registered
        assertEquals(3, actionRegistry.getRegisteredActions().size());
        assertTrue(actionRegistry.getRegisteredActions().contains("move_forward"));
        assertTrue(actionRegistry.getRegisteredActions().contains("turn_right"));
        assertTrue(actionRegistry.getRegisteredActions().contains("say_hello"));
        
        // Step 2: Create YAML profile with bindings to registered actions
        Profile profile = new Profile(
            1,
            "End-to-End Test Profile",
            List.of(
                new Binding("A.press", "say_hello"),
                new Binding("LY<-0.5", "move_forward"),
                new Binding("RX>0.5", "turn_right")
            )
        );
        
        // Step 3: Set up complete gesture resolution pipeline
        BindingResolver bindingResolver = new BindingResolver(profile, actionRegistry);
        ActionRouter actionRouter = new ActionRouter(actionRegistry);
        
        // Step 4: Test button press gesture resolution
        InputEvent buttonPressEvent = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        List<Action> buttonActions = bindingResolver.resolve(buttonPressEvent);
        
        assertEquals(1, buttonActions.size());
        assertEquals("say_hello", buttonActions.get(0).getId());
        
        // Execute action and verify
        ActionContext buttonContext = new ActionContext(buttonPressEvent, Map.of(), logger, actionRegistry);
        actionRouter.route(buttonActions, buttonContext);
        
        // Step 5: Test axis threshold gesture resolution
        InputEvent axisEvent = new InputEvent(0, Control.LY, InputEvent.Kind.AXIS, -0.7f, System.nanoTime());
        List<Action> axisActions = bindingResolver.resolve(axisEvent);
        
        assertEquals(1, axisActions.size());
        assertEquals("move_forward", axisActions.get(0).getId());
        
        // Execute action and verify
        ActionContext axisContext = new ActionContext(axisEvent, Map.of(), logger, actionRegistry);
        actionRouter.route(axisActions, axisContext);
        assertTrue(moveForwardAction.wasInvoked(), "Move forward action should have been invoked");
        
        // Step 6: Test right axis threshold
        InputEvent rightAxisEvent = new InputEvent(0, Control.RX, InputEvent.Kind.AXIS, 0.8f, System.nanoTime());
        List<Action> rightAxisActions = bindingResolver.resolve(rightAxisEvent);
        
        assertEquals(1, rightAxisActions.size());
        assertEquals("turn_right", rightAxisActions.get(0).getId());
        
        ActionContext rightAxisContext = new ActionContext(rightAxisEvent, Map.of(), logger, actionRegistry);
        actionRouter.route(rightAxisActions, rightAxisContext);
        assertTrue(turnRightAction.wasInvoked(), "Turn right action should have been invoked");
    }
    
    @Test
    void performanceCharacteristics_ActionLookupAndExecution_MeetsRequirements() throws InterruptedException {
        // Register many actions to test lookup performance (Requirement 6.2)
        int actionCount = 1000;
        List<TestAction> testActions = new ArrayList<>();
        
        for (int i = 0; i < actionCount; i++) {
            TestAction action = new TestAction("action_" + i);
            testActions.add(action);
            actionRegistry.register(action);
        }
        
        // Test action lookup performance - should be O(1) for real-time use
        long startTime = System.nanoTime();
        for (int i = 0; i < actionCount; i++) {
            Action action = actionRegistry.get("action_" + i);
            assertNotNull(action, "Action should be found");
        }
        long lookupTime = System.nanoTime() - startTime;
        
        // Lookup should be fast enough for real-time use (< 10ms for 1000 actions)
        // Note: This is a reasonable threshold for HashMap-based lookup performance
        assertTrue(lookupTime < 10_000_000, "Action lookup should be fast enough for real-time use, was: " + lookupTime + "ns");
        
        // Test action resolution performance (Requirement 6.3)
        Profile profile = new Profile(1, "Performance Test", List.of(
            new Binding("A.press", "action_0"),
            new Binding("B.press", "action_1"),
            new Binding("X.press", "action_2")
        ));
        
        BindingResolver bindingResolver = new BindingResolver(profile, actionRegistry);
        ActionRouter actionRouter = new ActionRouter(actionRegistry);
        
        // Test gesture resolution latency
        InputEvent testEvent = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        
        startTime = System.nanoTime();
        List<Action> actions = bindingResolver.resolve(testEvent);
        long resolutionTime = System.nanoTime() - startTime;
        
        // Resolution should be fast (< 100μs)
        assertTrue(resolutionTime < 100_000, "Action resolution should not introduce significant latency");
        
        // Test action execution performance (Requirement 6.1, 6.5)
        ActionContext context = new ActionContext(testEvent, Map.of(), logger, actionRegistry);
        
        startTime = System.nanoTime();
        actionRouter.route(actions, context);
        long executionTime = System.nanoTime() - startTime;
        
        // Action execution should be fast and non-blocking
        assertTrue(executionTime < 1_000_000, "Action execution should be equivalent to original system");
        assertTrue(testActions.get(0).wasInvoked(), "Action should have been executed");
    }
    
    @Test
    void inputProcessingLoop_SimulateRealTimeProcessing_MaintainsPerformance() throws InterruptedException {
        // Test that system maintains 10-20ms polling intervals (Requirement 6.4)
        TestAction testAction = new TestAction("test_action");
        actionRegistry.register(testAction);
        
        Profile profile = new Profile(1, "Real-time Test", List.of(
            new Binding("A.press", "test_action")
        ));
        
        BindingResolver bindingResolver = new BindingResolver(profile, actionRegistry);
        ActionRouter actionRouter = new ActionRouter(actionRegistry);
        
        // Simulate high-frequency input processing
        AtomicInteger processedEvents = new AtomicInteger(0);
        AtomicLong totalProcessingTime = new AtomicLong(0);
        CountDownLatch latch = new CountDownLatch(100);
        
        // Process 100 events rapidly
        for (int i = 0; i < 100; i++) {
            InputEvent event = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
            
            long startTime = System.nanoTime();
            List<Action> actions = bindingResolver.resolve(event);
            ActionContext context = new ActionContext(event, Map.of(), logger, actionRegistry);
            actionRouter.route(actions, context);
            long processingTime = System.nanoTime() - startTime;
            
            totalProcessingTime.addAndGet(processingTime);
            processedEvents.incrementAndGet();
            latch.countDown();
        }
        
        assertTrue(latch.await(1, TimeUnit.SECONDS), "All events should be processed quickly");
        
        // Average processing time should be well under 10ms (10,000,000 ns)
        long averageProcessingTime = totalProcessingTime.get() / processedEvents.get();
        assertTrue(averageProcessingTime < 1_000_000, 
            "Average processing time should be under 1ms, was: " + averageProcessingTime + "ns");
    }
    
    @Test
    void errorHandling_UnregisteredActions_HandledGracefully() {
        // Test error handling for unregistered actions in YAML configuration
        Profile profileWithUnregisteredAction = new Profile(1, "Error Test", List.of(
            new Binding("A.press", "unregistered_action")
        ));
        
        // BindingResolver should throw exception for unregistered actions
        assertThrows(IllegalArgumentException.class, () -> {
            new BindingResolver(profileWithUnregisteredAction, actionRegistry);
        }, "Should throw exception for unregistered action");
        
        // Test runtime error handling when action is unregistered after binding
        TestAction testAction = new TestAction("test_action");
        actionRegistry.register(testAction);
        
        Profile validProfile = new Profile(1, "Valid Profile", List.of(
            new Binding("A.press", "test_action")
        ));
        
        BindingResolver bindingResolver = new BindingResolver(validProfile, actionRegistry);
        ActionRouter actionRouter = new ActionRouter(actionRegistry);
        
        // Unregister action after binding is created
        actionRegistry.unregister("test_action");
        
        // Resolution should return empty list for unregistered action
        InputEvent event = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        List<Action> actions = bindingResolver.resolve(event);
        
        // Should handle gracefully - no actions returned for unregistered action
        assertTrue(actions.isEmpty(), "Should return empty list for unregistered action");
    }
    
    @Test
    void errorHandling_InvalidConfigurations_HandledGracefully() {
        // Test error handling for invalid gesture patterns
        TestAction testAction = new TestAction("test_action");
        actionRegistry.register(testAction);
        
        // Test with invalid gesture pattern - should throw exception during construction
        Profile invalidProfile = new Profile(1, "Invalid Profile", List.of(
            new Binding("INVALID.gesture", "test_action")
        ));
        
        // BindingResolver should throw exception for invalid gesture format
        assertThrows(IllegalArgumentException.class, () -> {
            new BindingResolver(invalidProfile, actionRegistry);
        }, "Should throw exception for invalid gesture format");
        
        // Test with valid profile but non-matching gesture
        Profile validProfile = new Profile(1, "Valid Profile", List.of(
            new Binding("A.press", "test_action")
        ));
        
        BindingResolver bindingResolver = new BindingResolver(validProfile, actionRegistry);
        
        // Should handle non-matching gestures gracefully
        InputEvent nonMatchingEvent = new InputEvent(0, Control.B, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        List<Action> actions = bindingResolver.resolve(nonMatchingEvent);
        
        // Should return empty list for non-matching gestures
        assertTrue(actions.isEmpty(), "Should handle non-matching gestures gracefully");
    }
    
    @Test
    void errorHandling_ActionExecutionFailures_IsolatedProperly() {
        // Test that action execution failures don't break the pipeline
        Action failingAction = new Action() {
            @Override
            public String getId() {
                return "failing_action";
            }
            
            @Override
            public void invoke(ActionContext ctx) {
                throw new RuntimeException("Simulated action failure");
            }
        };
        
        TestAction workingAction = new TestAction("working_action");
        
        actionRegistry.register(failingAction);
        actionRegistry.register(workingAction);
        
        // Test with separate gestures since multiple actions per gesture might not be supported
        Profile profile = new Profile(1, "Error Isolation Test", List.of(
            new Binding("A.press", "failing_action"),
            new Binding("B.press", "working_action")
        ));
        
        BindingResolver bindingResolver = new BindingResolver(profile, actionRegistry);
        ActionRouter actionRouter = new ActionRouter(actionRegistry);
        
        // Test failing action
        InputEvent failingEvent = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        List<Action> failingActions = bindingResolver.resolve(failingEvent);
        
        assertEquals(1, failingActions.size(), "Should resolve failing action");
        
        // Execute failing action - should not crash the system
        ActionContext failingContext = new ActionContext(failingEvent, Map.of(), logger, actionRegistry);
        actionRouter.route(failingActions, failingContext);
        
        // Test working action after failing action
        InputEvent workingEvent = new InputEvent(0, Control.B, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        List<Action> workingActions = bindingResolver.resolve(workingEvent);
        
        assertEquals(1, workingActions.size(), "Should resolve working action");
        
        ActionContext workingContext = new ActionContext(workingEvent, Map.of(), logger, actionRegistry);
        actionRouter.route(workingActions, workingContext);
        
        // Working action should have been invoked despite previous action failing
        assertTrue(workingAction.wasInvoked(), "Working action should execute despite other action failing");
    }
    
    @Test
    void eventBusIntegration_WorksWithNewActionInterface() {
        // Test that EventBus works unchanged with the new Action interface
        AtomicBoolean eventReceived = new AtomicBoolean(false);
        
        eventBus.subscribe(event -> {
            eventReceived.set(true);
            // Verify event structure is unchanged
            assertNotNull(event.control());
            assertNotNull(event.kind());
            assertTrue(event.deviceId() >= 0);
        });
        
        InputEvent testEvent = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        eventBus.publish(testEvent);
        
        assertTrue(eventReceived.get(), "EventBus should work unchanged with new system");
    }
    
    @Test
    void sdlPollerAndNormalizer_WorkUnchangedWithNewSystem() {
        // Test that SdlPoller and Normalizer work unchanged
        
        // Test normalizer directly (SdlPoller requires SDL initialization)
        var buttonEvents = normalizer.processButton(0, Control.A, true);
        assertEquals(1, buttonEvents.size());
        assertEquals(InputEvent.Kind.PRESS, buttonEvents.get(0).kind());
        
        InputEvent axisEvent = normalizer.processAxis(0, Control.LX, 0.5f);
        assertNotNull(axisEvent);
        assertEquals(InputEvent.Kind.AXIS, axisEvent.kind());
        assertEquals(0.5f, axisEvent.value(), 0.001f);
        
        // Verify EventBus can handle these events
        AtomicBoolean eventProcessed = new AtomicBoolean(false);
        eventBus.subscribe(event -> eventProcessed.set(true));
        
        eventBus.publish(buttonEvents.get(0));
        assertTrue(eventProcessed.get(), "Normalizer events should work with EventBus");
    }
    
    @Test
    void completeGestureResolutionPipeline_AllGestureTypes_WorkCorrectly() {
        // Test complete gesture resolution pipeline with all gesture types
        TestAction buttonAction = new TestAction("button_action");
        TestAction axisPositiveAction = new TestAction("axis_positive_action");
        TestAction axisNegativeAction = new TestAction("axis_negative_action");
        TestAction dpadAction = new TestAction("dpad_action");
        
        actionRegistry.register(buttonAction);
        actionRegistry.register(axisPositiveAction);
        actionRegistry.register(axisNegativeAction);
        actionRegistry.register(dpadAction);
        
        Profile profile = new Profile(1, "Complete Pipeline Test", List.of(
            new Binding("A.press", "button_action"),
            new Binding("LX>0.5", "axis_positive_action"),
            new Binding("LY<-0.5", "axis_negative_action"),
            new Binding("DPAD_UP.press", "dpad_action")
        ));
        
        BindingResolver bindingResolver = new BindingResolver(profile, actionRegistry);
        ActionRouter actionRouter = new ActionRouter(actionRegistry);
        
        // Test button press
        InputEvent buttonEvent = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        List<Action> buttonActions = bindingResolver.resolve(buttonEvent);
        assertEquals(1, buttonActions.size());
        assertEquals("button_action", buttonActions.get(0).getId());
        
        ActionContext buttonContext = new ActionContext(buttonEvent, Map.of(), logger, actionRegistry);
        actionRouter.route(buttonActions, buttonContext);
        assertTrue(buttonAction.wasInvoked(), "Button action should be invoked");
        
        // Test positive axis threshold
        InputEvent axisPositiveEvent = new InputEvent(0, Control.LX, InputEvent.Kind.AXIS, 0.8f, System.nanoTime());
        List<Action> axisPositiveActions = bindingResolver.resolve(axisPositiveEvent);
        assertEquals(1, axisPositiveActions.size());
        assertEquals("axis_positive_action", axisPositiveActions.get(0).getId());
        
        ActionContext axisPositiveContext = new ActionContext(axisPositiveEvent, Map.of(), logger, actionRegistry);
        actionRouter.route(axisPositiveActions, axisPositiveContext);
        assertTrue(axisPositiveAction.wasInvoked(), "Positive axis action should be invoked");
        
        // Test negative axis threshold
        InputEvent axisNegativeEvent = new InputEvent(0, Control.LY, InputEvent.Kind.AXIS, -0.8f, System.nanoTime());
        List<Action> axisNegativeActions = bindingResolver.resolve(axisNegativeEvent);
        assertEquals(1, axisNegativeActions.size());
        assertEquals("axis_negative_action", axisNegativeActions.get(0).getId());
        
        ActionContext axisNegativeContext = new ActionContext(axisNegativeEvent, Map.of(), logger, actionRegistry);
        actionRouter.route(axisNegativeActions, axisNegativeContext);
        assertTrue(axisNegativeAction.wasInvoked(), "Negative axis action should be invoked");
        
        // Test DPAD
        InputEvent dpadEvent = new InputEvent(0, Control.DPAD_UP, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        List<Action> dpadActions = bindingResolver.resolve(dpadEvent);
        assertEquals(1, dpadActions.size());
        assertEquals("dpad_action", dpadActions.get(0).getId());
        
        ActionContext dpadContext = new ActionContext(dpadEvent, Map.of(), logger, actionRegistry);
        actionRouter.route(dpadActions, dpadContext);
        assertTrue(dpadAction.wasInvoked(), "DPAD action should be invoked");
    }
    
    /**
     * Test action implementation for integration testing.
     */
    private static class TestAction implements Action {
        private final String actionId;
        private boolean invoked = false;
        
        public TestAction(String actionId) {
            this.actionId = actionId;
        }
        
        @Override
        public String getId() {
            return actionId;
        }
        
        @Override
        public void invoke(ActionContext ctx) {
            this.invoked = true;
            // Verify context has ActionRegistry access
            assertNotNull(ctx.getActionRegistry(), "ActionContext should have ActionRegistry access");
            assertNotNull(ctx.getInputEvent(), "ActionContext should have InputEvent");
            assertNotNull(ctx.getLogger(), "ActionContext should have Logger");
        }
        
        public boolean wasInvoked() {
            return invoked;
        }
    }
}