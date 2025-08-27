# ActionRegistry API Documentation

The `ActionRegistry` is the core component of the generic action system that manages user-defined actions with thread-safe operations.

## Overview

The ActionRegistry provides a centralized, thread-safe registry for storing and retrieving custom actions using string-based identifiers. It replaces the hardcoded enum-based action system with a flexible runtime registration mechanism.

## Class: ActionRegistry

### Constructor

```java
public ActionRegistry()
```

Creates a new empty ActionRegistry ready for action registration.

### Methods

#### register(Action action)

```java
public void register(Action action)
throws IllegalArgumentException
```

Registers an action with the registry using the action's ID.

**Parameters:**
- `action` - The action to register (must not be null)

**Throws:**
- `IllegalArgumentException` - If action is null or an action with the same ID is already registered

**Example:**
```java
ActionRegistry registry = new ActionRegistry();
registry.register(new ConsoleAction("say_hello", "Hello World!"));
```

#### register(Action action, boolean replace)

```java
public void register(Action action, boolean replace)
throws IllegalArgumentException
```

Registers an action with optional replacement of existing actions.

**Parameters:**
- `action` - The action to register (must not be null)
- `replace` - If true, replaces existing action with same ID; if false, throws exception for duplicates

**Throws:**
- `IllegalArgumentException` - If action is null, or if replace is false and action ID already exists

**Example:**
```java
// Replace existing action
registry.register(new ConsoleAction("say_hello", "New message"), true);
```

#### get(String actionId)

```java
public Action get(String actionId)
```

Retrieves an action by its identifier.

**Parameters:**
- `actionId` - The action identifier to look up

**Returns:**
- The registered action, or null if not found

**Example:**
```java
Action action = registry.get("say_hello");
if (action != null) {
    action.invoke(context);
}
```

#### getRegisteredActions()

```java
public Set<String> getRegisteredActions()
```

Gets all registered action identifiers.

**Returns:**
- Unmodifiable set of all registered action IDs

**Example:**
```java
Set<String> actionIds = registry.getRegisteredActions();
System.out.println("Available actions: " + actionIds);
```

#### unregister(String actionId)

```java
public Action unregister(String actionId)
```

Removes an action from the registry.

**Parameters:**
- `actionId` - The action identifier to remove

**Returns:**
- The removed action, or null if not found

**Example:**
```java
Action removed = registry.unregister("old_action");
if (removed != null) {
    System.out.println("Removed action: " + removed.getId());
}
```

#### clear()

```java
public void clear()
```

Removes all registered actions from the registry.

**Example:**
```java
registry.clear();
System.out.println("Registry cleared, size: " + registry.getRegisteredActions().size());
```

## Thread Safety

The ActionRegistry is fully thread-safe and can be safely accessed from multiple threads concurrently:

- **Registration:** Multiple threads can register actions simultaneously
- **Lookup:** Action retrieval is thread-safe and non-blocking
- **Modification:** Registration, unregistration, and clearing operations are atomic

## Best Practices

### Action ID Naming

Use consistent, descriptive naming patterns:

```java
// Good examples
registry.register(new ConsoleAction("move_forward", "Moving forward"));
registry.register(new ConsoleAction("take_screenshot", "Taking screenshot"));
registry.register(new ConsoleAction("toggle_lights", "Toggling lights"));

// Avoid
registry.register(new ConsoleAction("action1", "Some action"));  // Not descriptive
registry.register(new ConsoleAction("Move Forward", "Moving"));  // Spaces in ID
registry.register(new ConsoleAction("MOVE-FORWARD", "Moving"));  // Inconsistent case
```

### Registration Patterns

#### Early Registration
Register all actions before loading YAML profiles:

```java
// 1. Register actions first
ActionRegistry registry = new ActionRegistry();
registry.register(new ConsoleAction("move_up", "Moving up"));
registry.register(new ConsoleAction("move_down", "Moving down"));

// 2. Then load profile
Profile profile = ProfileLoader.load("profile.yaml");
BindingResolver resolver = new BindingResolver(profile, registry);
```

#### Conditional Registration
Handle optional actions gracefully:

```java
ActionRegistry registry = new ActionRegistry();

// Always register core actions
registry.register(new ConsoleAction("move_forward", "Moving forward"));
registry.register(new ConsoleAction("move_backward", "Moving backward"));

// Conditionally register advanced actions
if (advancedFeaturesEnabled) {
    registry.register(new ConsoleAction("auto_pilot", "Engaging autopilot"));
    registry.register(new ConsoleAction("emergency_stop", "Emergency stop"));
}
```

### Error Handling

#### Registration Errors
```java
try {
    registry.register(new ConsoleAction("duplicate_id", "First action"));
    registry.register(new ConsoleAction("duplicate_id", "Second action")); // Throws exception
} catch (IllegalArgumentException e) {
    System.err.println("Registration failed: " + e.getMessage());
    // Handle duplicate registration
}
```

#### Safe Lookup
```java
public void executeAction(String actionId, ActionContext context) {
    Action action = registry.get(actionId);
    if (action != null) {
        try {
            action.invoke(context);
        } catch (Exception e) {
            System.err.println("Action execution failed: " + actionId + " - " + e.getMessage());
        }
    } else {
        System.err.println("Action not found: " + actionId);
    }
}
```

## Performance Characteristics

- **Lookup Time:** O(1) average case using ConcurrentHashMap
- **Memory Usage:** Minimal overhead per registered action
- **Thread Contention:** Low contention due to read-heavy usage pattern
- **Registration Cost:** O(1) for registration operations

## Integration Examples

### With ActionRegistryBuilder

```java
ActionRegistry registry = new ActionRegistryBuilder()
    .add(new ConsoleAction("action1", "Message 1"))
    .add(new ConsoleAction("action2", "Message 2"))
    .add(new LambdaAction("action3", ctx -> doSomething()))
    .build();
```

### With BindingResolver

```java
ActionRegistry registry = new ActionRegistry();
registry.register(new ConsoleAction("move_forward", "Moving forward"));

Profile profile = ProfileLoader.load("profile.yaml");
BindingResolver resolver = new BindingResolver(profile, registry);

// Resolver validates that all YAML actions exist in registry
List<Action> actions = resolver.resolve(inputEvent);
```

### With ActionRouter

```java
ActionRegistry registry = new ActionRegistry();
registry.register(new ConsoleAction("test_action", "Test"));

ActionRouter router = new ActionRouter(registry);
List<Action> actions = List.of(registry.get("test_action"));
router.route(actions, context);
```

## Common Patterns

### Factory Pattern
```java
public class ActionFactory {
    public static ActionRegistry createGameActions() {
        ActionRegistry registry = new ActionRegistry();
        registry.register(new ConsoleAction("move_up", "Moving up"));
        registry.register(new ConsoleAction("move_down", "Moving down"));
        registry.register(new ConsoleAction("fire", "Firing weapon"));
        registry.register(new ConsoleAction("jump", "Jumping"));
        return registry;
    }
}
```

### Plugin Pattern
```java
public interface ActionPlugin {
    void registerActions(ActionRegistry registry);
}

public class MovementPlugin implements ActionPlugin {
    @Override
    public void registerActions(ActionRegistry registry) {
        registry.register(new ConsoleAction("move_forward", "Moving forward"));
        registry.register(new ConsoleAction("move_backward", "Moving backward"));
        registry.register(new ConsoleAction("turn_left", "Turning left"));
        registry.register(new ConsoleAction("turn_right", "Turning right"));
    }
}
```

### Configuration-Driven Registration
```java
public void registerActionsFromConfig(ActionRegistry registry, Properties config) {
    config.stringPropertyNames().forEach(actionId -> {
        String message = config.getProperty(actionId);
        registry.register(new ConsoleAction(actionId, message));
    });
}
```