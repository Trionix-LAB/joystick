# Generic Action System - Complete Usage Guide

This comprehensive guide shows you how to use the Trionix Joystick generic action system to create custom controller-driven applications.

## Quick Start

### 1. Create Your First Custom Action

```java
public class MyFirstAction implements Action {
    @Override
    public String getId() {
        return "my_first_action";
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        System.out.println("Hello from my first custom action!");
        System.out.println("Triggered by: " + ctx.getInputEvent().control());
    }
}
```

### 2. Register the Action

```java
ActionRegistry registry = new ActionRegistry();
registry.register(new MyFirstAction());
```

### 3. Create a YAML Profile

Create `my-profile.yaml`:
```yaml
schemaVersion: 1
name: "My First Profile"
bindings:
  - gesture: "A.press"
    action: "my_first_action"
```

### 4. Wire Everything Together

```java
public class MyApplication {
    public static void main(String[] args) {
        // 1. Create and register actions
        ActionRegistry registry = new ActionRegistry();
        registry.register(new MyFirstAction());
        
        // 2. Load profile
        Profile profile = ProfileLoader.load("my-profile.yaml");
        
        // 3. Create system components
        BindingResolver resolver = new BindingResolver(profile, registry);
        ActionRouter router = new ActionRouter(registry);
        
        // 4. Process input (in real app, this comes from SdlPoller)
        InputEvent event = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        List<Action> actions = resolver.resolve(event);
        ActionContext context = new ActionContext(event, Logger.getGlobal(), registry);
        router.route(actions, context);
    }
}
```

## Step-by-Step Tutorial

### Step 1: Understanding the Architecture

The generic action system consists of these key components:

1. **Actions** - Your custom logic implementations
2. **ActionRegistry** - Stores and manages actions
3. **YAML Profiles** - Map controller gestures to actions
4. **BindingResolver** - Resolves gestures to actions
5. **ActionRouter** - Executes resolved actions

### Step 2: Creating Different Types of Actions

#### Simple Console Actions
```java
// Using built-in ConsoleAction
Action greetAction = new ConsoleAction("greet_user", "Hello, user!");
Action farewellAction = new ConsoleAction("say_goodbye", "Goodbye!");

registry.register(greetAction);
registry.register(farewellAction);
```

#### Lambda Actions for Quick Logic
```java
AtomicInteger counter = new AtomicInteger(0);

Action incrementAction = new LambdaAction("increment", ctx -> {
    int newValue = counter.incrementAndGet();
    System.out.println("Counter incremented to: " + newValue);
});

Action resetAction = new LambdaAction("reset", ctx -> {
    counter.set(0);
    System.out.println("Counter reset to 0");
});

registry.register(incrementAction);
registry.register(resetAction);
```

#### Custom Stateful Actions
```java
public class PlayerHealthAction implements Action {
    private int health = 100;
    private final String actionId;
    private final int healthChange;
    
    public PlayerHealthAction(String actionId, int healthChange) {
        this.actionId = actionId;
        this.healthChange = healthChange;
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        health = Math.max(0, Math.min(100, health + healthChange));
        System.out.println("Player health: " + health + "/100");
        
        if (health <= 0) {
            System.out.println("Game Over!");
        } else if (health == 100) {
            System.out.println("Full health!");
        }
    }
}

// Register health actions
registry.register(new PlayerHealthAction("heal_player", 10));
registry.register(new PlayerHealthAction("damage_player", -10));
```

### Step 3: Building Action Registry

#### Using ActionRegistryBuilder (Recommended)
```java
ActionRegistry registry = new ActionRegistryBuilder()
    .add(new ConsoleAction("move_forward", "Moving forward"))
    .add(new ConsoleAction("move_backward", "Moving backward"))
    .add(new ConsoleAction("turn_left", "Turning left"))
    .add(new ConsoleAction("turn_right", "Turning right"))
    .add(new LambdaAction("honk_horn", ctx -> System.out.println("BEEP BEEP!")))
    .build();
```

#### Conditional Registration
```java
ActionRegistryBuilder builder = new ActionRegistryBuilder()
    .add(new ConsoleAction("basic_move", "Basic movement"))
    .add(new ConsoleAction("basic_stop", "Stopping"));

// Add advanced features if enabled
if (advancedFeaturesEnabled) {
    builder.add(new ConsoleAction("turbo_mode", "Turbo activated!"))
           .add(new ConsoleAction("stealth_mode", "Stealth activated!"));
}

ActionRegistry registry = builder.build();
```

### Step 4: Creating YAML Profiles

#### Basic Movement Profile
```yaml
schemaVersion: 1
name: "Basic Movement"
bindings:
  # WASD-style movement with left stick
  - gesture: "LY<-0.1"
    action: "move_forward"
  - gesture: "LY>0.1"
    action: "move_backward"
  - gesture: "LX<-0.1"
    action: "turn_left"
  - gesture: "LX>0.1"
    action: "turn_right"
    
  # Actions with buttons
  - gesture: "A.press"
    action: "honk_horn"
  - gesture: "B.press"
    action: "basic_stop"
```

#### Advanced Gaming Profile
```yaml
schemaVersion: 1
name: "Advanced Gaming"
bindings:
  # Precise movement
  - gesture: "LX<-0.05"
    action: "move_left"
  - gesture: "LX>0.05"
    action: "move_right"
  - gesture: "LY<-0.05"
    action: "move_forward"
  - gesture: "LY>0.05"
    action: "move_backward"
    
  # Camera control
  - gesture: "RX<-0.1"
    action: "camera_left"
  - gesture: "RX>0.1"
    action: "camera_right"
  - gesture: "RY<-0.1"
    action: "camera_up"
  - gesture: "RY>0.1"
    action: "camera_down"
    
  # Actions
  - gesture: "A.press"
    action: "jump"
  - gesture: "B.press"
    action: "crouch"
  - gesture: "X.press"
    action: "interact"
  - gesture: "Y.press"
    action: "inventory"
    
  # Triggers
  - gesture: "RT>0.1"
    action: "fire_weapon"
  - gesture: "LT>0.1"
    action: "aim_weapon"
```

### Step 5: Complete Application Example

Here's a complete example showing a simple game-like application:

```java
public class SimpleGameApplication {
    private final ActionRegistry registry;
    private final BindingResolver resolver;
    private final ActionRouter router;
    private final GameState gameState;
    
    public SimpleGameApplication() {
        this.gameState = new GameState();
        this.registry = createActionRegistry();
        
        try {
            Profile profile = ProfileLoader.load("game-profile.yaml");
            this.resolver = new BindingResolver(profile, registry);
            this.router = new ActionRouter(registry);
        } catch (ProfileLoadException e) {
            throw new RuntimeException("Failed to load profile", e);
        }
    }
    
    private ActionRegistry createActionRegistry() {
        return new ActionRegistryBuilder()
            // Movement actions
            .add(new LambdaAction("move_up", ctx -> gameState.movePlayer(0, -1)))
            .add(new LambdaAction("move_down", ctx -> gameState.movePlayer(0, 1)))
            .add(new LambdaAction("move_left", ctx -> gameState.movePlayer(-1, 0)))
            .add(new LambdaAction("move_right", ctx -> gameState.movePlayer(1, 0)))
            
            // Game actions
            .add(new LambdaAction("jump", ctx -> gameState.playerJump()))
            .add(new LambdaAction("fire", ctx -> gameState.playerFire()))
            .add(new LambdaAction("pause", ctx -> gameState.togglePause()))
            
            // Debug actions
            .add(new ConsoleAction("debug_position", "Showing player position"))
            .add(new LambdaAction("debug_state", ctx -> gameState.printDebugInfo()))
            .build();
    }
    
    public void processInput(InputEvent event) {
        List<Action> actions = resolver.resolve(event);
        if (!actions.isEmpty()) {
            ActionContext context = new ActionContext(event, Logger.getGlobal(), registry);
            router.route(actions, context);
        }
    }
    
    public static void main(String[] args) {
        SimpleGameApplication app = new SimpleGameApplication();
        
        // Simulate some input events
        app.processInput(new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()));
        app.processInput(new InputEvent(0, Control.LY, InputEvent.Kind.AXIS, -0.5f, System.nanoTime()));
    }
}

class GameState {
    private int playerX = 0, playerY = 0;
    private boolean paused = false;
    
    public void movePlayer(int dx, int dy) {
        if (!paused) {
            playerX += dx;
            playerY += dy;
            System.out.println("Player moved to (" + playerX + ", " + playerY + ")");
        }
    }
    
    public void playerJump() {
        if (!paused) {
            System.out.println("Player jumped!");
        }
    }
    
    public void playerFire() {
        if (!paused) {
            System.out.println("Player fired weapon!");
        }
    }
    
    public void togglePause() {
        paused = !paused;
        System.out.println("Game " + (paused ? "paused" : "resumed"));
    }
    
    public void printDebugInfo() {
        System.out.println("=== Game State ===");
        System.out.println("Player position: (" + playerX + ", " + playerY + ")");
        System.out.println("Paused: " + paused);
        System.out.println("==================");
    }
}
```

Corresponding `game-profile.yaml`:
```yaml
schemaVersion: 1
name: "Simple Game Profile"
bindings:
  # Movement
  - gesture: "LY<-0.1"
    action: "move_up"
  - gesture: "LY>0.1"
    action: "move_down"
  - gesture: "LX<-0.1"
    action: "move_left"
  - gesture: "LX>0.1"
    action: "move_right"
    
  # Actions
  - gesture: "A.press"
    action: "jump"
  - gesture: "RT>0.1"
    action: "fire"
  - gesture: "START.press"
    action: "pause"
    
  # Debug
  - gesture: "BACK.press"
    action: "debug_state"
```

## Advanced Patterns

### Action Composition

#### Composite Actions
```java
public class CompositeAction implements Action {
    private final String actionId;
    private final List<String> childActionIds;
    
    public CompositeAction(String actionId, String... childActionIds) {
        this.actionId = actionId;
        this.childActionIds = List.of(childActionIds);
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        ActionRegistry registry = ctx.getActionRegistry();
        for (String childId : childActionIds) {
            Action child = registry.get(childId);
            if (child != null) {
                child.invoke(ctx);
            }
        }
    }
}

// Usage
registry.register(new ConsoleAction("play_sound", "Playing sound effect"));
registry.register(new ConsoleAction("show_message", "Showing message"));
registry.register(new CompositeAction("full_notification", "play_sound", "show_message"));
```

#### Conditional Actions
```java
public class ConditionalAction implements Action {
    private final String actionId;
    private final Predicate<ActionContext> condition;
    private final String trueAction;
    private final String falseAction;
    
    public ConditionalAction(String actionId, Predicate<ActionContext> condition, 
                           String trueAction, String falseAction) {
        this.actionId = actionId;
        this.condition = condition;
        this.trueAction = trueAction;
        this.falseAction = falseAction;
    }
    
    @Override
    public String getId() {
        return actionId;
    }
    
    @Override
    public void invoke(ActionContext ctx) {
        String targetAction = condition.test(ctx) ? trueAction : falseAction;
        Action action = ctx.getActionRegistry().get(targetAction);
        if (action != null) {
            action.invoke(ctx);
        }
    }
}

// Usage - different actions based on input intensity
Predicate<ActionContext> highIntensity = ctx -> Math.abs(ctx.getInputEvent().value()) > 0.7f;
registry.register(new ConsoleAction("light_action", "Light touch"));
registry.register(new ConsoleAction("heavy_action", "Heavy press"));
registry.register(new ConditionalAction("adaptive_action", highIntensity, "heavy_action", "light_action"));
```

### Profile Management

#### Dynamic Profile Switching
```java
public class ProfileManager {
    private final ActionRegistry registry;
    private BindingResolver currentResolver;
    private String currentProfileName;
    
    public ProfileManager(ActionRegistry registry) {
        this.registry = registry;
    }
    
    public boolean switchProfile(String profileName) {
        try {
            Profile profile = ProfileLoader.load("profiles/" + profileName + ".yaml");
            currentResolver = new BindingResolver(profile, registry);
            currentProfileName = profileName;
            System.out.println("Switched to profile: " + profile.name());
            return true;
        } catch (ProfileLoadException e) {
            System.err.println("Failed to switch to profile " + profileName + ": " + e.getMessage());
            return false;
        }
    }
    
    public List<Action> resolveInput(InputEvent event) {
        if (currentResolver != null) {
            return currentResolver.resolve(event);
        }
        return List.of();
    }
    
    public String getCurrentProfileName() {
        return currentProfileName;
    }
}
```

#### Profile Validation
```java
public class ProfileValidator {
    public static boolean validateProfile(String profilePath, ActionRegistry registry) {
        try {
            Profile profile = ProfileLoader.load(profilePath);
            BindingResolver resolver = new BindingResolver(profile, registry);
            System.out.println("Profile '" + profile.name() + "' is valid");
            return true;
        } catch (ProfileLoadException e) {
            System.err.println("Profile validation failed: " + e.getMessage());
            return false;
        }
    }
    
    public static void validateAllProfiles(ActionRegistry registry, String profilesDir) {
        try {
            Files.list(Paths.get(profilesDir))
                 .filter(path -> path.toString().endsWith(".yaml"))
                 .forEach(path -> {
                     System.out.print("Validating " + path.getFileName() + "... ");
                     if (validateProfile(path.toString(), registry)) {
                         System.out.println("✓");
                     } else {
                         System.out.println("✗");
                     }
                 });
        } catch (IOException e) {
            System.err.println("Failed to list profiles: " + e.getMessage());
        }
    }
}
```

## Best Practices

### Performance Optimization

1. **Keep Actions Fast**: Actions should execute in < 1ms
2. **Use Efficient Data Structures**: ActionRegistry uses ConcurrentHashMap for O(1) lookup
3. **Avoid Blocking Operations**: Use asynchronous processing for heavy operations
4. **Reuse Objects**: Reuse ActionContext objects where possible

### Error Handling

1. **Graceful Degradation**: Continue processing even if individual actions fail
2. **Comprehensive Logging**: Use ActionContext logger for debugging
3. **Validation**: Validate profiles at startup, not during gameplay

### Testing

```java
@Test
void testActionExecution() {
    // Setup
    ActionRegistry registry = new ActionRegistry();
    TestAction action = new TestAction();
    registry.register(action);
    
    // Create test context
    InputEvent event = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
    ActionContext context = new ActionContext(event, Logger.getGlobal(), registry);
    
    // Execute
    action.invoke(context);
    
    // Verify
    assertTrue(action.wasInvoked());
    assertEquals(1, action.getInvocationCount());
}

@Test
void testProfileLoading() {
    ActionRegistry registry = new ActionRegistry();
    registry.register(new ConsoleAction("test_action", "Test"));
    
    assertDoesNotThrow(() -> {
        Profile profile = ProfileLoader.load("test-profile.yaml");
        new BindingResolver(profile, registry);
    });
}
```

## Troubleshooting

### Common Issues

1. **Action Not Found**: Ensure action is registered before loading profile
2. **Gesture Not Triggering**: Check threshold values and controller calibration
3. **Profile Load Failure**: Verify YAML syntax and action references
4. **Performance Issues**: Profile actions for execution time

### Debug Tools

Create debug actions to help troubleshoot:

```java
registry.register(new LambdaAction("debug_registry", ctx -> {
    Set<String> actions = ctx.getActionRegistry().getRegisteredActions();
    System.out.println("Registered actions: " + actions);
}));

registry.register(new LambdaAction("debug_input", ctx -> {
    InputEvent event = ctx.getInputEvent();
    System.out.printf("Input: %s %s %.3f%n", 
                     event.control(), event.kind(), event.value());
}));
```

This comprehensive guide should help you get started with the generic action system and build sophisticated controller-driven applications!