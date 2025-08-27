# Action Types and Examples

This document provides comprehensive examples of different action types you can create with the Trionix Joystick generic action system.

## Built-in Action Types

### ConsoleAction

Simple action that prints messages to the console.

```java
// Basic console output
Action helloAction = new ConsoleAction("say_hello", "Hello World!");

// With dynamic content
Action timestampAction = new ConsoleAction("show_time", "Current time: " + System.currentTimeMillis());

// Debug information
Action debugAction = new ConsoleAction("debug_input", "Debug: Input received");
```

**Use Cases:**
- Debugging and development
- Simple feedback messages
- Logging user interactions

### LambdaAction

Flexible action using lambda expressions for custom logic.

```java
// Simple lambda
Action incrementAction = new LambdaAction("increment", ctx -> {
    counter.incrementAndGet();
    System.out.println("Counter: " + counter.get());
});

// Access input event details
Action eventInfoAction = new LambdaAction("event_info", ctx -> {
    InputEvent event = ctx.getInputEvent();
    System.out.println("Control: " + event.control() + ", Value: " + event.value());
});

// Complex logic
Action complexAction = new LambdaAction("complex_logic", ctx -> {
    if (ctx.getInputEvent().value() > 0.5f) {
        System.out.println("High intensity input detected");
        triggerHighIntensityMode();
    } else {
        System.out.println("Low intensity input");
        triggerLowIntensityMode();
    }
});
```

**Use Cases:**
- Quick prototyping
- Simple stateless operations
- Inline custom logic

## Custom Action Examples

### State Management Actions

#### Counter Action
```java
public class CounterAction implements Action {
    private final AtomicInteger counter = new AtomicInteger(0);
    private final String actionId;
    private final String operation;
    
    public CounterAction(String actionId, String operation) {
        this.actionId = actionId;
        this.operation = operation;
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        int newValue = switch (operation) {
            case "increment" -> counter.incrementAndGet();
            case "decrement" -> counter.decrementAndGet();
            case "reset" -> { counter.set(0); yield 0; }
            default -> counter.get();
        };
        
        System.out.println("Counter " + operation + ": " + newValue);
    }
}

// Usage
registry.register(new CounterAction("increment_counter", "increment"));
registry.register(new CounterAction("decrement_counter", "decrement"));
registry.register(new CounterAction("reset_counter", "reset"));
```

#### Toggle Action
```java
public class ToggleAction implements Action {
    private final AtomicBoolean state = new AtomicBoolean(false);
    private final String actionId;
    private final String feature;
    
    public ToggleAction(String actionId, String feature) {
        this.actionId = actionId;
        this.feature = feature;
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        boolean newState = state.getAndSet(!state.get());
        System.out.println(feature + " is now " + (newState ? "ON" : "OFF"));
    }
}

// Usage
registry.register(new ToggleAction("toggle_lights", "Lights"));
registry.register(new ToggleAction("toggle_sound", "Sound"));
```

### Movement Actions

#### Directional Movement
```java
public class MovementAction implements Action {
    private final String actionId;
    private final String direction;
    private final float speed;
    
    public MovementAction(String actionId, String direction, float speed) {
        this.actionId = actionId;
        this.direction = direction;
        this.speed = speed;
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        InputEvent event = ctx.getInputEvent();
        float intensity = Math.abs(event.value());
        float actualSpeed = speed * intensity;
        
        System.out.printf("Moving %s at %.2f speed (intensity: %.2f)%n", 
                         direction, actualSpeed, intensity);
        
        // Here you would integrate with your movement system
        // movementSystem.move(direction, actualSpeed);
    }
}

// Usage
registry.register(new MovementAction("move_forward", "forward", 1.0f));
registry.register(new MovementAction("move_backward", "backward", 0.8f));
registry.register(new MovementAction("move_left", "left", 0.9f));
registry.register(new MovementAction("move_right", "right", 0.9f));
```

#### Analog Movement
```java
public class AnalogMovementAction implements Action {
    private final String actionId;
    private final String axis;
    
    public AnalogMovementAction(String actionId, String axis) {
        this.actionId = actionId;
        this.axis = axis;
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        InputEvent event = ctx.getInputEvent();
        float value = event.value();
        
        // Apply movement based on analog value
        if (Math.abs(value) > 0.1f) { // Deadzone check
            System.out.printf("Analog %s movement: %.3f%n", axis, value);
            // movementSystem.setAxisValue(axis, value);
        }
    }
}

// Usage
registry.register(new AnalogMovementAction("analog_x", "X"));
registry.register(new AnalogMovementAction("analog_y", "Y"));
```

### System Integration Actions

#### File System Action
```java
public class FileSystemAction implements Action {
    private final String actionId;
    private final String operation;
    private final Path targetPath;
    
    public FileSystemAction(String actionId, String operation, String path) {
        this.actionId = actionId;
        this.operation = operation;
        this.targetPath = Paths.get(path);
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        try {
            switch (operation) {
                case "create_file" -> {
                    Files.createFile(targetPath);
                    System.out.println("Created file: " + targetPath);
                }
                case "delete_file" -> {
                    Files.deleteIfExists(targetPath);
                    System.out.println("Deleted file: " + targetPath);
                }
                case "list_directory" -> {
                    Files.list(targetPath.getParent())
                         .forEach(path -> System.out.println("  " + path.getFileName()));
                }
            }
        } catch (IOException e) {
            ctx.getLogger().severe("File operation failed: " + e.getMessage());
        }
    }
}

// Usage
registry.register(new FileSystemAction("create_log", "create_file", "logs/session.log"));
registry.register(new FileSystemAction("list_logs", "list_directory", "logs/"));
```

#### Screenshot Action
```java
public class ScreenshotAction implements Action {
    private final AtomicInteger screenshotCounter = new AtomicInteger(0);
    
    @Override
    public String getId() {
        return "take_screenshot";
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        try {
            Robot robot = new Robot();
            Rectangle screenRect = new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
            BufferedImage screenshot = robot.createScreenCapture(screenRect);
            
            String filename = String.format("screenshot_%03d_%d.png", 
                                           screenshotCounter.incrementAndGet(),
                                           System.currentTimeMillis());
            
            File outputFile = new File("screenshots", filename);
            outputFile.getParentFile().mkdirs();
            
            ImageIO.write(screenshot, "png", outputFile);
            System.out.println("Screenshot saved: " + filename);
            
        } catch (Exception e) {
            ctx.getLogger().severe("Screenshot failed: " + e.getMessage());
        }
    }
}

// Usage
registry.register(new ScreenshotAction());
```

### Communication Actions

#### HTTP Request Action
```java
public class HttpRequestAction implements Action {
    private final String actionId;
    private final String url;
    private final String method;
    
    public HttpRequestAction(String actionId, String url, String method) {
        this.actionId = actionId;
        this.url = url;
        this.method = method;
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .method(method, HttpRequest.BodyPublishers.noBody())
                .build();
            
            HttpResponse<String> response = client.send(request, 
                HttpResponse.BodyHandlers.ofString());
            
            System.out.println("HTTP " + method + " to " + url + 
                             " - Status: " + response.statusCode());
            
        } catch (Exception e) {
            ctx.getLogger().severe("HTTP request failed: " + e.getMessage());
        }
    }
}

// Usage
registry.register(new HttpRequestAction("ping_server", "http://localhost:8080/ping", "GET"));
registry.register(new HttpRequestAction("trigger_webhook", "http://api.example.com/webhook", "POST"));
```

### Game-Specific Actions

#### Player Action
```java
public class PlayerAction implements Action {
    private final String actionId;
    private final PlayerCommand command;
    private final GameState gameState;
    
    public PlayerAction(String actionId, PlayerCommand command, GameState gameState) {
        this.actionId = actionId;
        this.command = command;
        this.gameState = gameState;
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        if (!gameState.isPlayerAlive()) {
            System.out.println("Player is not alive, ignoring action: " + actionId);
            return;
        }
        
        InputEvent event = ctx.getInputEvent();
        float intensity = Math.abs(event.value());
        
        switch (command) {
            case JUMP -> {
                if (gameState.isPlayerOnGround()) {
                    gameState.playerJump(intensity);
                    System.out.println("Player jumped with intensity: " + intensity);
                }
            }
            case FIRE -> {
                if (gameState.hasAmmo()) {
                    gameState.playerFire();
                    System.out.println("Player fired weapon");
                }
            }
            case USE_ITEM -> {
                gameState.useCurrentItem();
                System.out.println("Player used item");
            }
        }
    }
}

enum PlayerCommand { JUMP, FIRE, USE_ITEM }

// Usage
GameState gameState = new GameState();
registry.register(new PlayerAction("player_jump", PlayerCommand.JUMP, gameState));
registry.register(new PlayerAction("player_fire", PlayerCommand.FIRE, gameState));
registry.register(new PlayerAction("player_use", PlayerCommand.USE_ITEM, gameState));
```

### Robotics Actions

#### Motor Control Action
```java
public class MotorControlAction implements Action {
    private final String actionId;
    private final String motorId;
    private final MotorController motorController;
    
    public MotorControlAction(String actionId, String motorId, MotorController controller) {
        this.actionId = actionId;
        this.motorId = motorId;
        this.motorController = controller;
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        InputEvent event = ctx.getInputEvent();
        float power = event.value();
        
        // Apply deadzone
        if (Math.abs(power) < 0.05f) {
            power = 0.0f;
        }
        
        motorController.setPower(motorId, power);
        System.out.printf("Motor %s power set to %.3f%n", motorId, power);
    }
}

// Usage (assuming you have a MotorController interface)
MotorController controller = new RobotMotorController();
registry.register(new MotorControlAction("left_motor", "left_drive", controller));
registry.register(new MotorControlAction("right_motor", "right_drive", controller));
registry.register(new MotorControlAction("arm_motor", "arm_joint", controller));
```

## Action Composition Patterns

### Composite Action
```java
public class CompositeAction implements Action {
    private final String actionId;
    private final List<String> childActionIds;
    
    public CompositeAction(String actionId, List<String> childActionIds) {
        this.actionId = actionId;
        this.childActionIds = List.copyOf(childActionIds);
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        ActionRegistry registry = ctx.getActionRegistry();
        
        for (String childId : childActionIds) {
            Action childAction = registry.get(childId);
            if (childAction != null) {
                try {
                    childAction.invoke(ctx);
                } catch (Exception e) {
                    ctx.getLogger().warning("Child action failed: " + childId + " - " + e.getMessage());
                }
            }
        }
    }
}

// Usage
registry.register(new ConsoleAction("say_hello", "Hello!"));
registry.register(new ConsoleAction("play_sound", "Playing sound effect"));
registry.register(new CompositeAction("greeting_combo", List.of("say_hello", "play_sound")));
```

### Conditional Action
```java
public class ConditionalAction implements Action {
    private final String actionId;
    private final Predicate<ActionContext> condition;
    private final String trueActionId;
    private final String falseActionId;
    
    public ConditionalAction(String actionId, Predicate<ActionContext> condition,
                           String trueActionId, String falseActionId) {
        this.actionId = actionId;
        this.condition = condition;
        this.trueActionId = trueActionId;
        this.falseActionId = falseActionId;
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        ActionRegistry registry = ctx.getActionRegistry();
        String targetActionId = condition.test(ctx) ? trueActionId : falseActionId;
        
        Action targetAction = registry.get(targetActionId);
        if (targetAction != null) {
            targetAction.invoke(ctx);
        }
    }
}

// Usage
Predicate<ActionContext> highIntensity = ctx -> Math.abs(ctx.getInputEvent().value()) > 0.7f;
registry.register(new ConsoleAction("high_power", "High power mode"));
registry.register(new ConsoleAction("low_power", "Low power mode"));
registry.register(new ConditionalAction("adaptive_power", highIntensity, "high_power", "low_power"));
```

## Best Practices

### Performance Considerations
- Keep action execution time under 1ms for real-time applications
- Avoid blocking operations in action implementations
- Use asynchronous processing for heavy operations

### Error Handling
- Always handle exceptions within actions
- Use ActionContext logger for error reporting
- Fail gracefully without crashing the input pipeline

### Testing Actions
```java
@Test
void testCustomAction() {
    // Create test action
    CounterAction action = new CounterAction("test_counter", "increment");
    
    // Create test context
    InputEvent event = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
    ActionContext context = new ActionContext(event, Logger.getGlobal(), new ActionRegistry());
    
    // Test action execution
    action.invoke(context);
    
    // Verify results
    // Add assertions based on your action's behavior
}
```

### Documentation
- Document action IDs and their purposes
- Provide usage examples for complex actions
- Include YAML configuration examples