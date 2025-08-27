package com.trionix.joystick.example;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.LoggerFactory;

import com.trionix.joystick.actions.Action;
import com.trionix.joystick.actions.ActionContext;
import com.trionix.joystick.actions.ActionRegistry;
import com.trionix.joystick.actions.ActionRegistryBuilder;
import com.trionix.joystick.actions.ActionRouter;
import com.trionix.joystick.actions.ConsoleAction;
import com.trionix.joystick.actions.LambdaAction;
import com.trionix.joystick.binding.BindingResolver;
import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.InputEvent;
import com.trionix.joystick.profile.Profile;
import com.trionix.joystick.profile.ProfileLoader;

/**
 * Simple example demonstrating the basic concepts of the generic action system.
 * This example shows how to create actions, register them, and process input
 * without SDL hardware.
 */
public class SimpleActionExample {

    public static void main(String[] args) throws Exception {
        System.out.println("=== Simple Action System Example ===\n");

        // Step 1: Create custom actions
        System.out.println("1. Creating custom actions...");
        ActionRegistry registry = createActions();

        // Step 2: Load YAML profile
        System.out.println("2. Loading YAML profile...");
        Profile profile = loadProfile();

        // Step 3: Set up binding resolver
        System.out.println("3. Setting up binding resolver...");
        BindingResolver resolver = new BindingResolver(profile, registry);
        ActionRouter router = new ActionRouter(registry);

        // Step 4: Simulate input events
        System.out.println("4. Simulating input events...\n");
        simulateInputEvents(resolver, router, registry);

        System.out.println("\n=== Example Complete ===");
    }

    private static ActionRegistry createActions() {
        AtomicInteger counter = new AtomicInteger(0);

        ActionRegistry registry = new ActionRegistryBuilder()
                // Simple console actions
                .add(new ConsoleAction("greet", "Hello from the action system!"))
                .add(new ConsoleAction("farewell", "Goodbye from the action system!"))

                // Lambda action with state
                .add(new LambdaAction("count", (ctx) -> {
                    int value = counter.incrementAndGet();
                    System.out.println("Counter incremented to: " + value);
                }))

                // Custom action class
                .add(new CustomGreetingAction("custom_greet"))
                .build();

        System.out.println("   ✓ Registered " + registry.getRegisteredActions().size() + " actions");
        return registry;
    }

    private static Profile loadProfile() throws Exception {
        String yamlContent = """
                schemaVersion: 1
                name: "Simple Example Profile"
                bindings:
                  - gesture: "A.press"
                    action: "greet"
                  - gesture: "B.press"
                    action: "count"
                  - gesture: "X.press"
                    action: "custom_greet"
                  - gesture: "Y.press"
                    action: "farewell"
                """;

        ProfileLoader loader = new ProfileLoader();
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes(StandardCharsets.UTF_8));
        Profile profile = loader.loadFromStream(inputStream);
        System.out.println("   ✓ Loaded profile: " + profile.name());
        return profile;
    }

    private static void simulateInputEvents(BindingResolver resolver, ActionRouter router, ActionRegistry registry) {
        // Simulate button presses
        InputEvent[] events = {
                new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()),
                new InputEvent(0, Control.B, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()),
                new InputEvent(0, Control.B, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()),
                new InputEvent(0, Control.X, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()),
                new InputEvent(0, Control.Y, InputEvent.Kind.PRESS, 1.0f, System.nanoTime())
        };

        for (InputEvent event : events) {
            System.out.println("Input: " + event.control() + " " + event.kind());

            // Resolve input to actions
            List<Action> actions = resolver.resolve(event);

            if (!actions.isEmpty()) {
                // Create action context
        ActionContext context = new ActionContext(
            event,
            java.util.Map.of(),
            LoggerFactory.getLogger("SimpleExample"),
            registry);

                // Execute actions
                router.route(actions, context);
            } else {
                System.out.println("   (no actions bound to this input)");
            }

            System.out.println();
        }
    }

    /**
     * Example of a custom action class with state and behavior.
     */
    private static class CustomGreetingAction implements Action {
        private final String actionId;
        private int greetingCount = 0;
        private final String[] greetings = {
                "Hello there!",
                "Greetings!",
                "Welcome!",
                "Good to see you!",
                "Howdy!"
        };

        public CustomGreetingAction(String actionId) {
            this.actionId = actionId;
        }

        @Override
        public String getId() {
            return actionId;
        }

        @Override
        public void invoke(ActionContext ctx) {
            String greeting = greetings[greetingCount % greetings.length];
            greetingCount++;

            System.out.println("Custom greeting #" + greetingCount + ": " + greeting);

            // Access input event details
            InputEvent event = ctx.getInputEvent();
            System.out.println("   (triggered by " + event.control() + " with value " + event.value() + ")");
        }
    }
}