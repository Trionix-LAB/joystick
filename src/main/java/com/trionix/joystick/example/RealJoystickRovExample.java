package com.trionix.joystick.example;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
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
import com.trionix.joystick.events.EventBus;
import com.trionix.joystick.events.EventSubscriber;
import com.trionix.joystick.events.InputEvent;
import com.trionix.joystick.input.Normalizer;
import com.trionix.joystick.input.SdlPoller;
import com.trionix.joystick.profile.Profile;
import com.trionix.joystick.profile.ProfileLoader;

/**
 * Real joystick ROV control example using SDL input.
 * Demonstrates complete ROV control mapping with movement, camera, lighting, and manipulator functions.
 * Requires a physical gamepad connected to the system.
 */
public class RealJoystickRovExample {

    private static final AtomicBoolean running = new AtomicBoolean(true);

    public static void main(String[] args) throws Exception {
        System.out.println("=== ROV Control with Real Joystick ===\n");

        // Create ROV control actions
        System.out.println("1. Creating ROV control actions...");
        ActionRegistry registry = createRovActions();

        // Load joystick mapping profile
        System.out.println("2. Loading joystick mapping profile...");
        Profile profile = loadRovProfile();

        // Setup binding system
        System.out.println("3. Setting up binding system...");
        BindingResolver resolver = new BindingResolver(profile, registry);
        ActionRouter router = new ActionRouter(registry);

        // Initialize SDL input system
        System.out.println("4. Initializing SDL input system...");
        EventBus eventBus = new EventBus();
        Normalizer normalizer = new Normalizer(); // Default: 0.12 deadzone, Y-axis inverted
        SdlPoller poller = new SdlPoller(eventBus, normalizer);

        // Subscribe to input events
        eventBus.subscribe(new RovInputHandler(resolver, router, registry));

        // Setup shutdown hook
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\n🛑 Shutting down ROV control system...");
            running.set(false);
            poller.shutdown();
        }));

        try {
            // Initialize and start SDL polling
            poller.initialize();
            poller.startPolling();

            System.out.println("5. ROV control system active - use your gamepad!");
            System.out.println("   Press GUIDE button to exit, or Ctrl+C to quit\n");

            // Keep main thread alive
            while (running.get() && poller.isRunning()) {
                Thread.sleep(100);
            }

        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            poller.shutdown();
            System.out.println("✅ ROV control system stopped");
        }
    }

    private static ActionRegistry createRovActions() {
        AtomicInteger speedMode = new AtomicInteger(1); // Speed mode 1-3
        AtomicBoolean manipulatorMode = new AtomicBoolean(false); // false = grip, true = rotation
        AtomicInteger lightIntensity = new AtomicInteger(0); // 0-3 (off, low, medium, high)
        AtomicBoolean depthHold = new AtomicBoolean(false);
        AtomicBoolean headingHold = new AtomicBoolean(false);

        ActionRegistry registry = new ActionRegistryBuilder()
                // === Movement ===
                .add(new LambdaAction("heave_control", ctx -> {
                    float value = ctx.getInputEvent().value();
                    if (Math.abs(value) > 0.1f) {
                        String direction = value < 0 ? "ASCENT" : "DESCENT";
                        System.out.printf("🔄 %s: intensity %.2f\n", direction, Math.abs(value));
                    }
                }))
                
                .add(new LambdaAction("surge_control", ctx -> {
                    float value = ctx.getInputEvent().value();
                    if (Math.abs(value) > 0.1f) {
                        String direction = value < 0 ? "FORWARD" : "BACKWARD";
                        System.out.printf("➡️ Movement %s: intensity %.2f\n", direction, Math.abs(value));
                    }
                }))
                
                .add(new LambdaAction("sway_control", ctx -> {
                    float value = ctx.getInputEvent().value();
                    if (Math.abs(value) > 0.1f) {
                        String direction = value > 0 ? "STARBOARD" : "PORT";
                        System.out.printf("↔️ Movement %s: intensity %.2f\n", direction, Math.abs(value));
                    }
                }))

                // === Rotation ===
                .add(new ConsoleAction("yaw_right_start", "🔄 Start rotation RIGHT"))
                .add(new ConsoleAction("yaw_right_stop", "⏹️ Stop rotation right"))
                .add(new ConsoleAction("yaw_left_start", "🔄 Start rotation LEFT"))
                .add(new ConsoleAction("yaw_left_stop", "⏹️ Stop rotation left"))

                // === Trim ===
                .add(new ConsoleAction("trim_left", "⬅️ Trim LEFT"))
                .add(new ConsoleAction("trim_right", "➡️ Trim RIGHT"))

                // === Camera ===
                .add(new ConsoleAction("camera_up", "📹 Camera UP"))
                .add(new ConsoleAction("camera_down", "📹 Camera DOWN"))
                .add(new ConsoleAction("take_photo", "📸 PHOTO taken!"))

                // === Modes ===
                .add(new LambdaAction("toggle_manipulator_mode", ctx -> {
                    manipulatorMode.set(!manipulatorMode.get());
                    String mode = manipulatorMode.get() ? "GRIP ROTATION" : "GRIP";
                    System.out.println("🔧 Manipulator mode: " + mode);
                }))

                .add(new LambdaAction("cycle_speed_mode", ctx -> {
                    int newSpeed = (speedMode.get() % 3) + 1;
                    speedMode.set(newSpeed);
                    System.out.println("⚡ Speed mode: " + newSpeed);
                }))

                .add(new LambdaAction("toggle_depth_hold", ctx -> {
                    depthHold.set(!depthHold.get());
                    String status = depthHold.get() ? "ENABLED" : "DISABLED";
                    System.out.println("📏 Depth and trim hold: " + status);
                }))

                .add(new LambdaAction("toggle_heading_hold", ctx -> {
                    headingHold.set(!headingHold.get());
                    String status = headingHold.get() ? "ENABLED" : "DISABLED";
                    System.out.println("🧭 Heading hold: " + status);
                }))

                // === Lighting ===
                .add(new LambdaAction("cycle_lights", ctx -> {
                    lightIntensity.set((lightIntensity.get() + 1) % 4);
                    String[] levels = {"OFF", "LOW", "MEDIUM", "HIGH"};
                    System.out.println("💡 Lights: " + levels[lightIntensity.get()]);
                }))

                // === Manipulator ===
                .add(new LambdaAction("manipulator_left", ctx -> {
                    String action = manipulatorMode.get() ? "Rotate grip LEFT" : "OPEN grip";
                    System.out.println("🤖 " + action);
                }))

                .add(new LambdaAction("manipulator_right", ctx -> {
                    String action = manipulatorMode.get() ? "Rotate grip RIGHT" : "CLOSE grip";
                    System.out.println("🤖 " + action);
                }))

                // === System ===
                .add(new LambdaAction("joystick_toggle", ctx -> {
                    System.out.println("🎮 Joystick toggle - EXITING SYSTEM");
                    running.set(false);
                }))

                .build();

        System.out.println("   ✓ Registered " + registry.getRegisteredActions().size() + " ROV actions");
        return registry;
    }

    private static Profile loadRovProfile() throws Exception {
        String yamlContent = """
                schemaVersion: 1
                name: "ROV Control Profile"
                bindings:
                  # === Movement ===
                  # Left Stick Y - Ascent/Descent
                  - gesture: "LY<-0.1"
                    action: "heave_control"
                  - gesture: "LY>0.1"
                    action: "heave_control"
                    
                  # Right Stick Y - Forward/Backward movement
                  - gesture: "RY<-0.1"
                    action: "surge_control"
                  - gesture: "RY>0.1"
                    action: "surge_control"
                    
                  # Right Stick X - Port/Starboard movement
                  - gesture: "RX<-0.1"
                    action: "sway_control"
                  - gesture: "RX>0.1"
                    action: "sway_control"

                  # === Rotation ===
                  # RB - Rotate right
                  - gesture: "RB.press"
                    action: "yaw_right_start"
                  - gesture: "RB.release"
                    action: "yaw_right_stop"
                    
                  # LB - Rotate left
                  - gesture: "LB.press"
                    action: "yaw_left_start"
                  - gesture: "LB.release"
                    action: "yaw_left_stop"

                  # === Trim ===
                  # D-Pad Left/Right - Trim adjustment
                  - gesture: "DPAD_LEFT.press"
                    action: "trim_left"
                  - gesture: "DPAD_RIGHT.press"
                    action: "trim_right"

                  # === Camera ===
                  # D-Pad Up/Down - Camera rotation
                  - gesture: "DPAD_UP.press"
                    action: "camera_up"
                  - gesture: "DPAD_DOWN.press"
                    action: "camera_down"

                  # === Main buttons ===
                  # Y - Manipulator mode
                  - gesture: "Y.press"
                    action: "toggle_manipulator_mode"
                    
                  # Start - Speed mode
                  - gesture: "START.press"
                    action: "cycle_speed_mode"
                    
                  # A - Depth and trim hold
                  - gesture: "A.press"
                    action: "toggle_depth_hold"
                    
                  # Back - Heading hold
                  - gesture: "BACK.press"
                    action: "toggle_heading_hold"
                    
                  # X - Lights
                  - gesture: "X.press"
                    action: "cycle_lights"
                    
                  # B - Photo
                  - gesture: "B.press"
                    action: "take_photo"

                  # === Triggers - Manipulator ===
                  # LT - Grip open / rotate left
                  - gesture: "LT>0.3"
                    action: "manipulator_left"
                    
                  # RT - Grip close / rotate right
                  - gesture: "RT>0.3"
                    action: "manipulator_right"

                  # === System ===
                  # Guide - Joystick toggle/exit
                  - gesture: "GUIDE.press"
                    action: "joystick_toggle"
                """;

        ProfileLoader loader = new ProfileLoader();
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes(StandardCharsets.UTF_8));
        Profile profile = loader.loadFromStream(inputStream);
        System.out.println("   ✓ Loaded profile: " + profile.name());
        return profile;
    }

    /**
     * Event handler that processes input events and routes them to actions.
     */
    private static class RovInputHandler implements EventSubscriber<InputEvent> {
        private final BindingResolver resolver;
        private final ActionRouter router;
        private final ActionRegistry registry;

        public RovInputHandler(BindingResolver resolver, ActionRouter router, ActionRegistry registry) {
            this.resolver = resolver;
            this.router = router;
            this.registry = registry;
        }

        @Override
        public void onEvent(InputEvent event) {
            // Show input event (optional - can be disabled for less verbose output)
            if (shouldShowEvent(event)) {
                String eventDescription = formatEventDescription(event);
                System.out.println("🎮 " + eventDescription);
            }

            // Resolve input to actions
            List<Action> actions = resolver.resolve(event);

            if (!actions.isEmpty()) {
                // Create action context
                ActionContext context = new ActionContext(
                        event,
                        java.util.Map.of(),
                        LoggerFactory.getLogger("RovControl"),
                        registry);

                // Execute actions
                router.route(actions, context);
            }
        }

        private boolean shouldShowEvent(InputEvent event) {
            // Only show significant events to reduce noise
            switch (event.kind()) {
                case PRESS:
                case RELEASE:
                    return true;
                case AXIS:
                    // Only show axis events with significant values
                    return Math.abs(event.value()) > 0.2f;
                default:
                    return false;
            }
        }

        private String formatEventDescription(InputEvent event) {
            String controlName = getControlDisplayName(event.control());
            
            switch (event.kind()) {
                case PRESS:
                    return controlName + " PRESSED";
                case RELEASE:
                    return controlName + " RELEASED";
                case AXIS:
                    String direction = "";
                    if (event.control().name().contains("Y")) {
                        direction = event.value() < 0 ? " (up)" : " (down)";
                    } else if (event.control().name().contains("X")) {
                        direction = event.value() < 0 ? " (left)" : " (right)";
                    } else if (event.control().name().contains("T")) {
                        direction = " (press " + String.format("%.0f%%", event.value() * 100) + ")";
                    }
                    return controlName + " = " + String.format("%.2f", event.value()) + direction;
                default:
                    return controlName + " " + event.kind();
            }
        }

        private String getControlDisplayName(Control control) {
            return switch (control) {
                case LY -> "Left Stick Y";
                case LX -> "Left Stick X";
                case RY -> "Right Stick Y";
                case RX -> "Right Stick X";
                case LT -> "Left Trigger";
                case RT -> "Right Trigger";
                case LB -> "Left Bumper";
                case RB -> "Right Bumper";
                case A -> "Button A";
                case B -> "Button B";
                case X -> "Button X";
                case Y -> "Button Y";
                case START -> "Button Start";
                case BACK -> "Button Back";
                case GUIDE -> "Button Guide";
                case DPAD_UP -> "D-Pad Up";
                case DPAD_DOWN -> "D-Pad Down";
                case DPAD_LEFT -> "D-Pad Left";
                case DPAD_RIGHT -> "D-Pad Right";
                default -> control.name();
            };
        }
    }
}