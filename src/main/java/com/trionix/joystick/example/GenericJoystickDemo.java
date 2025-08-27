package com.trionix.joystick.example;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import com.trionix.joystick.actions.Action;
import com.trionix.joystick.actions.ActionContext;
import com.trionix.joystick.actions.ActionRegistry;
import com.trionix.joystick.actions.ActionRegistryBuilder;
import com.trionix.joystick.actions.ActionRouter;
import com.trionix.joystick.actions.ConsoleAction;
import com.trionix.joystick.actions.LambdaAction;
import com.trionix.joystick.binding.BindingResolver;
import com.trionix.joystick.events.EventBus;
import com.trionix.joystick.input.Normalizer;
import com.trionix.joystick.input.SdlPoller;
import com.trionix.joystick.profile.Profile;
import com.trionix.joystick.profile.ProfileLoader;

/**
 * Generic joystick demo that demonstrates custom action creation and YAML binding.
 * This example shows how to:
 * 1. Create custom actions programmatically (ConsoleAction, LambdaAction, custom classes)
 * 2. Register actions with ActionRegistry using builder pattern
 * 3. Load YAML configuration that binds actions to controller gestures
 * 4. Process complete input pipeline with custom actions
 * 5. Demonstrate the full SDL → Events → Binding → Actions pipeline
 * 
 * <h3>Usage:</h3>
 * <pre>
 * # Compile the project
 * mvn clean compile
 * 
 * # Run the demo (requires a game controller connected)
 * mvn exec:java -Dexec.mainClass=com.trionix.joystick.example.GenericJoystickDemo
 * 
 * # Or run directly with Java (need full classpath)
 * java -cp target/classes:target/dependency/* com.trionix.joystick.example.GenericJoystickDemo
 * </pre>
 * 
 * <h3>Controller Mapping:</h3>
 * <ul>
 * <li>A button - Say hello</li>
 * <li>B button - Increment counter</li>
 * <li>X button - Toggle lights</li>
 * <li>Y button - Show status</li>
 * <li>Left stick up - Move forward</li>
 * <li>Left stick down - Move backward</li>
 * <li>Right stick left - Turn left</li>
 * <li>Right stick right - Turn right</li>
 * <li>START button - Custom demo action</li>
 * <li>GUIDE button - Exit demo</li>
 * </ul>
 * 
 * <h3>Key Features Demonstrated:</h3>
 * <ul>
 * <li>Custom action creation with different patterns (console output, lambda functions, stateful actions)</li>
 * <li>ActionRegistry builder pattern for fluent action registration</li>
 * <li>YAML profile loading with validation against registered actions</li>
 * <li>Complete input processing pipeline integration</li>
 * <li>Error handling and graceful shutdown</li>
 * </ul>
 */
public class GenericJoystickDemo {
    
    // Shared state for demo actions
    private static final AtomicInteger counter = new AtomicInteger(0);
    private static boolean lightState = false;
    
    public static void main(String[] args) throws Exception {
        System.out.println("🎮 Generic Joystick Demo Starting...");
        System.out.println("This demo shows custom action creation and YAML binding");
        System.out.println("Press controller buttons to see actions in action!");
        System.out.println("Press GUIDE button to exit\n");
        
        // Step 1: Create custom actions with various types
        ActionRegistry actionRegistry = createCustomActions();
        
        // Step 2: Load YAML configuration that binds actions to gestures
        Profile profile = loadDemoProfile(actionRegistry);
        
        // Step 3: Set up the complete input processing pipeline
        EventBus eventBus = new EventBus();
        Normalizer normalizer = new Normalizer();
        SdlPoller poller = new SdlPoller(eventBus, normalizer);
        
        // Step 4: Set up binding resolution and action routing
        BindingResolver bindingResolver = new BindingResolver(profile, actionRegistry);
        ActionRouter actionRouter = new ActionRouter(actionRegistry);
        
        // Step 5: Subscribe to input events and route to actions
        eventBus.subscribe(inputEvent -> {
            var actions = bindingResolver.resolve(inputEvent);
            if (!actions.isEmpty()) {
                ActionContext context = new ActionContext(inputEvent, 
                    java.util.Map.of(), // Empty system state for demo
                    org.slf4j.LoggerFactory.getLogger("GenericJoystickDemo"), 
                    actionRegistry);
                actionRouter.route(actions, context);
            }
        });
        
        // Step 6: Start the input processing pipeline
        try {
            poller.initialize();
            poller.startPolling();
            
            System.out.println("✓ Demo running! Try these controls:");
            System.out.println("  A button - Say hello");
            System.out.println("  B button - Increment counter");
            System.out.println("  X button - Toggle lights");
            System.out.println("  Y button - Show status");
            System.out.println("  Left stick up - Move forward");
            System.out.println("  Left stick down - Move backward");
            System.out.println("  Right stick left - Turn left");
            System.out.println("  Right stick right - Turn right");
            System.out.println("  GUIDE button - Exit demo\n");
            
            // Keep running until interrupted
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(100);
            }
            
        } finally {
            System.out.println("\n🛑 Shutting down demo...");
            poller.shutdown();
            System.out.println("✓ Demo shutdown complete");
        }
    }
    
    /**
     * Creates and registers custom actions demonstrating different action types.
     * Shows console actions, lambda actions, and stateful actions.
     */
    private static ActionRegistry createCustomActions() {
        System.out.println("🔧 Creating custom actions...");
        
        return new ActionRegistryBuilder()
            // Simple console actions for button presses
            .add(new ConsoleAction("say_hello", "Hello from custom action!"))
            .add(new ConsoleAction("show_status", "System status: OK"))
            
            // Lambda action with counter state
            .add(new LambdaAction("increment_counter", ctx -> {
                int newValue = counter.incrementAndGet();
                System.out.println("[increment_counter] Counter is now: " + newValue + " - " + ctx.getInputEvent());
            }))
            
            // Lambda action with toggle state
            .add(new LambdaAction("toggle_lights", ctx -> {
                lightState = !lightState;
                System.out.println("[toggle_lights] Lights are now: " + (lightState ? "ON" : "OFF") + " - " + ctx.getInputEvent());
            }))
            
            // Movement actions for analog sticks
            .add(new LambdaAction("move_forward", ctx -> {
                float intensity = Math.abs(ctx.getInputEvent().value());
                System.out.printf("[move_forward] Moving forward at %.1f%% intensity - %s%n", 
                                intensity * 100, ctx.getInputEvent());
            }))
            
            .add(new LambdaAction("move_backward", ctx -> {
                float intensity = Math.abs(ctx.getInputEvent().value());
                System.out.printf("[move_backward] Moving backward at %.1f%% intensity - %s%n", 
                                intensity * 100, ctx.getInputEvent());
            }))
            
            .add(new LambdaAction("turn_left", ctx -> {
                float intensity = Math.abs(ctx.getInputEvent().value());
                System.out.printf("[turn_left] Turning left at %.1f%% intensity - %s%n", 
                                intensity * 100, ctx.getInputEvent());
            }))
            
            .add(new LambdaAction("turn_right", ctx -> {
                float intensity = Math.abs(ctx.getInputEvent().value());
                System.out.printf("[turn_right] Turning right at %.1f%% intensity - %s%n", 
                                intensity * 100, ctx.getInputEvent());
            }))
            
            // Custom action class for more complex behavior
            .add(new CustomDemoAction("demo_action", "This is a custom action implementation"))
            
            .build();
    }
    
    /**
     * Loads a demo YAML profile that binds custom actions to controller gestures.
     * First tries to load from resources, falls back to creating YAML content programmatically.
     */
    private static Profile loadDemoProfile(ActionRegistry actionRegistry) throws Exception {
        System.out.println("📄 Loading demo YAML profile...");
        
        ProfileLoader loader = new ProfileLoader();
        
        // Try to load from resources first
        try (InputStream resourceStream = GenericJoystickDemo.class.getResourceAsStream("/profiles/generic-demo-profile.yaml")) {
            if (resourceStream != null) {
                Profile profile = loader.loadFromStream(resourceStream, actionRegistry);
                System.out.println("✓ Profile loaded from resources: " + profile.name() + " with " + profile.bindings().size() + " bindings");
                return profile;
            }
        } catch (Exception e) {
            System.out.println("Warning: Could not load profile from resources, creating inline: " + e.getMessage());
        }
        
        // Fallback: Create YAML content programmatically to demonstrate the binding format
        String yamlContent = """
            schemaVersion: 1
            name: "Generic Demo Profile"
            bindings:
              # Button press actions
              - gesture: "A.press"
                action: "say_hello"
              - gesture: "B.press"
                action: "increment_counter"
              - gesture: "X.press"
                action: "toggle_lights"
              - gesture: "Y.press"
                action: "show_status"
              
              # Analog stick movement actions
              - gesture: "LY<-0.3"
                action: "move_forward"
              - gesture: "LY>0.3"
                action: "move_backward"
              - gesture: "RX<-0.3"
                action: "turn_left"
              - gesture: "RX>0.3"
                action: "turn_right"
              
              # Custom demo action
              - gesture: "START.press"
                action: "demo_action"
            """;
        
        // Load profile from string using ProfileLoader
        InputStream yamlStream = new ByteArrayInputStream(yamlContent.getBytes(StandardCharsets.UTF_8));
        Profile profile = loader.loadFromStream(yamlStream, actionRegistry);
        
        System.out.println("✓ Profile loaded inline: " + profile.name() + " with " + profile.bindings().size() + " bindings");
        return profile;
    }
    
    /**
     * Custom action implementation demonstrating how to create action classes.
     * This shows an alternative to lambda actions for more complex behavior.
     */
    private static class CustomDemoAction implements Action {
        private final String actionId;
        private final String description;
        private int invocationCount = 0;
        
        public CustomDemoAction(String actionId, String description) {
            this.actionId = actionId;
            this.description = description;
        }
        
        @Override
        public String getId() {
            return actionId;
        }
        
        @Override
        public void invoke(ActionContext ctx) {
            invocationCount++;
            System.out.printf("[%s] %s (invoked %d times) - %s%n", 
                            actionId, description, invocationCount, ctx.getInputEvent());
            
            // Demonstrate access to action registry for cross-action communication
            if (invocationCount % 3 == 0) {
                System.out.println("  → Available actions: " + ctx.getActionRegistry().getRegisteredActions());
            }
        }
    }
}