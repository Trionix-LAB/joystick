package com.trionix.joystick.example;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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
import com.trionix.joystick.profile.Binding;
import com.trionix.joystick.profile.Profile;

/**
 * Main application class demonstrating proper initialization of the generic action system.
 * Shows how to integrate ActionRegistry with all system components.
 * 
 * This class serves as a template for applications using the generic joystick library.
 */
public class GenericSystemMain {
    
    private static final Logger logger = LoggerFactory.getLogger(GenericSystemMain.class);
    
    public static void main(String[] args) {
        logger.info("Starting Generic Joystick System...");
        
        try {
            // Step 1: Initialize ActionRegistry with custom actions
            ActionRegistry actionRegistry = initializeActionRegistry();
            logger.info("ActionRegistry initialized with " + actionRegistry.getRegisteredActions().size() + " actions");
            
            // Step 2: Create profile with action bindings
            Profile profile = createDemoProfile();
            logger.info("Profile created: " + profile.name() + " with " + profile.bindings().size() + " bindings");
            
            // Step 3: Initialize core system components
            EventBus eventBus = new EventBus();
            Normalizer normalizer = new Normalizer();
            SdlPoller poller = new SdlPoller(eventBus, normalizer);
            
            // Step 4: Initialize binding resolution and action routing
            BindingResolver bindingResolver = new BindingResolver(profile, actionRegistry);
            ActionRouter actionRouter = new ActionRouter(actionRegistry);
            
            // Step 5: Set up event processing pipeline
            eventBus.subscribe(inputEvent -> {
                var actions = bindingResolver.resolve(inputEvent);
                if (!actions.isEmpty()) {
                    ActionContext context = new ActionContext(
                        inputEvent,
                        Map.of("system_state", "running"),
                        logger,
                        actionRegistry
                    );
                    actionRouter.route(actions, context);
                }
            });
            
            // Step 6: Start the system
            logger.info("Initializing SDL and starting input polling...");
            poller.initialize();
            poller.startPolling();
            
            logger.info("System running! Press CTRL+C to exit.");
            logger.info("Available actions: " + actionRegistry.getRegisteredActions());
            
            // Keep running until interrupted
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                logger.info("Shutting down system...");
                poller.shutdown();
                logger.info("System shutdown complete.");
            }));
            
            // Main loop
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(1000);
            }
            
        } catch (Exception e) {
            logger.error("System error: {}", e.getMessage(), e);
            System.exit(1);
        }
    }
    
    /**
     * Initialize the ActionRegistry with custom actions.
     * This demonstrates the proper way to set up actions for the generic system.
     */
    private static ActionRegistry initializeActionRegistry() {
        return new ActionRegistryBuilder()
            // Basic console actions
            .add(new ConsoleAction("hello", "Hello from generic system!"))
            .add(new ConsoleAction("status", "System status: OK"))
            
            // Lambda actions with custom behavior
            .add(new LambdaAction("move_forward", ctx -> {
                float intensity = Math.abs(ctx.getInputEvent().value());
                logger.info(String.format("Moving forward at %.1f%% intensity", intensity * 100));
            }))
            
            .add(new LambdaAction("turn_left", ctx -> {
                float intensity = Math.abs(ctx.getInputEvent().value());
                logger.info(String.format("Turning left at %.1f%% intensity", intensity * 100));
            }))
            
            .add(new LambdaAction("emergency_stop", ctx -> {
                logger.warn("EMERGENCY STOP activated!");
                // In a real application, this would stop all movement
            }))
            
            .build();
    }
    
    /**
     * Create a demo profile with action bindings.
     * This shows how to bind custom actions to controller gestures.
     */
    private static Profile createDemoProfile() {
        return new Profile(
            1,
            "Generic System Demo Profile",
            java.util.List.of(
                // Button bindings
                new Binding("A.press", "hello"),
                new Binding("B.press", "status"),
                new Binding("GUIDE.press", "emergency_stop"),
                
                // Analog stick bindings
                new Binding("LY<-0.3", "move_forward"),
                new Binding("RX<-0.3", "turn_left")
            )
        );
    }
}