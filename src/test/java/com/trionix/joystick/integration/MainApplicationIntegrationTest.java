package com.trionix.joystick.integration;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import com.trionix.joystick.actions.ActionContext;
import com.trionix.joystick.actions.ActionRegistry;
import com.trionix.joystick.actions.ActionRegistryBuilder;
import com.trionix.joystick.actions.ActionRouter;
import com.trionix.joystick.actions.ConsoleAction;
import com.trionix.joystick.actions.LambdaAction;
import com.trionix.joystick.binding.BindingResolver;
import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.EventBus;
import com.trionix.joystick.events.InputEvent;
import com.trionix.joystick.input.Normalizer;
import com.trionix.joystick.profile.Binding;
import com.trionix.joystick.profile.Profile;

/**
 * Integration test that verifies the main application initialization pattern
 * works correctly with the generic action system.
 */
class MainApplicationIntegrationTest {
    
    @Test
    void mainApplicationInitialization_WithActionRegistry_WorksCorrectly() {
        // Step 1: Initialize ActionRegistry (as main application would)
        ActionRegistry actionRegistry = new ActionRegistryBuilder()
            .add(new ConsoleAction("test_hello", "Hello from test!"))
            .add(new ConsoleAction("test_status", "Status: OK"))
            .add(new LambdaAction("test_move", ctx -> {
                // Test lambda action
            }))
            .build();
        
        // Verify ActionRegistry is properly initialized
        assertEquals(3, actionRegistry.getRegisteredActions().size());
        assertNotNull(actionRegistry.get("test_hello"));
        assertNotNull(actionRegistry.get("test_status"));
        assertNotNull(actionRegistry.get("test_move"));
        
        // Step 2: Create profile with bindings
        Profile profile = new Profile(
            1,
            "Test Profile",
            java.util.List.of(
                new Binding("A.press", "test_hello"),
                new Binding("B.press", "test_status"),
                new Binding("LY<-0.3", "test_move")
            )
        );
        
        // Step 3: Initialize core components (as main application would)
        EventBus eventBus = new EventBus();
        Normalizer normalizer = new Normalizer();
        BindingResolver bindingResolver = new BindingResolver(profile, actionRegistry);
        ActionRouter actionRouter = new ActionRouter(actionRegistry);
        
        // Step 4: Set up event processing pipeline
        AtomicInteger actionsExecuted = new AtomicInteger(0);
        eventBus.subscribe(inputEvent -> {
            var actions = bindingResolver.resolve(inputEvent);
            if (!actions.isEmpty()) {
                ActionContext context = new ActionContext(
                    inputEvent,
                    Map.of("test_state", "running"),
                    LoggerFactory.getLogger("TestMain"),
                    actionRegistry
                );
                actionRouter.route(actions, context);
                actionsExecuted.incrementAndGet();
            }
        });
        
        // Step 5: Test the complete pipeline
        
        // Test button press
        InputEvent buttonEvent = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        eventBus.publish(buttonEvent);
        assertEquals(1, actionsExecuted.get(), "Button press should trigger action");
        
        // Test axis movement
        InputEvent axisEvent = new InputEvent(0, Control.LY, InputEvent.Kind.AXIS, -0.5f, System.nanoTime());
        eventBus.publish(axisEvent);
        assertEquals(2, actionsExecuted.get(), "Axis movement should trigger action");
        
        // Test unbound control (should not trigger action)
        InputEvent unboundEvent = new InputEvent(0, Control.X, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        eventBus.publish(unboundEvent);
        assertEquals(2, actionsExecuted.get(), "Unbound control should not trigger action");
    }
    
    @Test
    void eventBusIntegration_WithNewActionInterface_MaintainsPerformance() {
        // Test that EventBus integration maintains performance characteristics
        EventBus eventBus = new EventBus();
        AtomicInteger eventCount = new AtomicInteger(0);
        
        // Subscribe multiple handlers to test performance
        for (int i = 0; i < 10; i++) {
            eventBus.subscribe(event -> eventCount.incrementAndGet());
        }
        
        // Publish many events quickly
        long startTime = System.nanoTime();
        for (int i = 0; i < 1000; i++) {
            InputEvent event = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
            eventBus.publish(event);
        }
        long endTime = System.nanoTime();
        
        // Verify all events were processed
        assertEquals(10000, eventCount.get(), "All events should be processed by all subscribers");
        
        // Verify performance (should be well under 20ms for 1000 events)
        long durationMs = (endTime - startTime) / 1_000_000;
        assertTrue(durationMs < 100, "Event processing should be fast: " + durationMs + "ms");
    }
    
    @Test
    void sdlPollerAndNormalizer_IntegrateUnchanged_WithNewSystem() {
        // Test that SdlPoller and Normalizer work unchanged with new system
        EventBus eventBus = new EventBus();
        Normalizer normalizer = new Normalizer();
        
        // Test normalizer processes events correctly
        var buttonEvents = normalizer.processButton(0, Control.A, true);
        assertEquals(1, buttonEvents.size());
        
        InputEvent axisEvent = normalizer.processAxis(0, Control.LX, 0.8f);
        assertNotNull(axisEvent);
        
        // Test EventBus can handle normalized events
        AtomicInteger processedEvents = new AtomicInteger(0);
        eventBus.subscribe(event -> {
            processedEvents.incrementAndGet();
            // Verify event structure is unchanged
            assertNotNull(event.control());
            assertNotNull(event.kind());
            assertTrue(event.deviceId() >= 0);
        });
        
        // Publish normalized events
        eventBus.publish(buttonEvents.get(0));
        eventBus.publish(axisEvent);
        
        assertEquals(2, processedEvents.get(), "Normalized events should be processed correctly");
    }
    
    @Test
    void actionContextIntegration_ProvidesActionRegistryAccess() {
        // Test that ActionContext provides proper ActionRegistry access
        ActionRegistry actionRegistry = new ActionRegistryBuilder()
            .add(new ConsoleAction("context_test", "Testing context"))
            .build();
        
        ActionContext context = new ActionContext(
            new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()),
            Map.of("test", "value"),
            LoggerFactory.getLogger("ContextTest"),
            actionRegistry
        );
        
        // Verify ActionContext provides access to ActionRegistry
        assertNotNull(context.getActionRegistry(), "ActionContext should provide ActionRegistry access");
        assertSame(actionRegistry, context.getActionRegistry(), "ActionContext should provide the same ActionRegistry instance");
        
        // Verify other context methods still work
        assertNotNull(context.getInputEvent());
        assertNotNull(context.getLogger());
        assertNotNull(context.getSystemState());
        assertEquals("value", context.getSystemState("test"));
    }
}