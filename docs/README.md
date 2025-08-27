# Trionix Joystick Documentation

This directory contains comprehensive documentation for the Trionix Joystick generic action system.

## Documentation Overview

### 📚 Core Guides

#### [Generic Action System Guide](Generic-Action-System-Guide.md)
**Start here!** Complete tutorial showing how to use the generic action system from basic concepts to advanced patterns. Includes:
- Quick start example
- Step-by-step tutorial
- Complete application examples
- Advanced patterns and best practices

#### [ActionRegistry API Documentation](ActionRegistry-API.md)
Detailed API reference for the ActionRegistry class, including:
- All methods and their parameters
- Thread safety guarantees
- Performance characteristics
- Best practices and common patterns
- Integration examples

#### [Action Types and Examples](Action-Types-Examples.md)
Comprehensive examples of different action types you can create:
- Built-in actions (ConsoleAction, LambdaAction)
- Custom action implementations
- State management patterns
- System integration examples
- Action composition patterns

#### [YAML Configuration Guide](YAML-Configuration-Guide.md)
Complete reference for creating YAML profiles:
- Gesture syntax reference
- Profile structure and validation
- Complete profile examples
- Best practices and troubleshooting
- Debug profiles for testing

### 🔧 Examples

#### [Simple Action Example](../src/main/java/com/trionix/joystick/example/SimpleActionExample.java)
Minimal example showing basic concepts without SDL hardware requirements:
- Creating and registering actions
- Loading YAML profiles
- Processing simulated input events
- Custom action implementation

## Quick Navigation

### Getting Started
1. Read the [Generic Action System Guide](Generic-Action-System-Guide.md#quick-start) quick start section
2. Try the [Simple Action Example](../src/main/java/com/trionix/joystick/example/SimpleActionExample.java)
3. Explore [Action Types and Examples](Action-Types-Examples.md) for inspiration

### Common Tasks
- **Creating Actions**: [Action Types Examples](Action-Types-Examples.md#custom-action-examples)
- **Registering Actions**: [ActionRegistry API](ActionRegistry-API.md#best-practices)
- **YAML Configuration**: [YAML Configuration Guide](YAML-Configuration-Guide.md#basic-profile-structure)
- **Troubleshooting**: [Generic Action System Guide](Generic-Action-System-Guide.md#troubleshooting)

### Advanced Topics
- **Action Composition**: [Generic Action System Guide](Generic-Action-System-Guide.md#action-composition)
- **Profile Management**: [Generic Action System Guide](Generic-Action-System-Guide.md#profile-management)
- **Performance Optimization**: [ActionRegistry API](ActionRegistry-API.md#performance-characteristics)

## Key Concepts

### Actions
Actions are the core building blocks of the system. They implement the `Action` interface and define custom behavior triggered by controller input.

```java
public interface Action {
    String getId();                    // Unique identifier
    void invoke(ActionContext ctx);    // Execute the action
}
```

### ActionRegistry
Thread-safe registry that stores and manages actions using string-based identifiers.

```java
ActionRegistry registry = new ActionRegistryBuilder()
    .add(new ConsoleAction("say_hello", "Hello World!"))
    .add(new LambdaAction("increment", ctx -> counter++))
    .build();
```

### YAML Profiles
Configuration files that map controller gestures to registered actions.

```yaml
schemaVersion: 1
name: "My Profile"
bindings:
  - gesture: "A.press"
    action: "say_hello"
  - gesture: "LY<-0.1"
    action: "move_forward"
```

### Input Pipeline
The complete flow from controller input to action execution:

```
SDL Controller → Input Events → Binding Resolution → Action Registry → Action Execution
```

## Architecture Overview

```mermaid
graph TD
    A[Controller Input] --> B[SDL Poller]
    B --> C[Input Events]
    C --> D[Binding Resolver]
    D --> E[ActionRegistry]
    E --> F[Action Objects]
    F --> G[ActionRouter]
    G --> H[Action Execution]
    
    I[User Actions] --> E
    J[YAML Profile] --> D
```

## Requirements Coverage

This documentation addresses all requirements from the generic action system specification:

### Requirement 7.1 ✅
**Usage documentation showing how to create custom actions**
- Covered in [Generic Action System Guide](Generic-Action-System-Guide.md) and [Action Types Examples](Action-Types-Examples.md)

### Requirement 7.2 ✅
**Document ActionRegistry API and best practices**
- Covered in [ActionRegistry API Documentation](ActionRegistry-API.md)

### Requirement 7.3 ✅
**Provide examples of different action types**
- Covered in [Action Types and Examples](Action-Types-Examples.md)

### Requirement 7.4 ✅
**Update YAML configuration documentation**
- Covered in [YAML Configuration Guide](YAML-Configuration-Guide.md)

### Requirement 7.5 ✅
**Enable quick integration without trial and error**
- Covered across all guides with step-by-step instructions and complete examples

## Contributing to Documentation

When updating documentation:

1. **Keep Examples Working**: Ensure all code examples compile and run
2. **Update Cross-References**: Update links when moving or renaming content
3. **Test YAML Examples**: Validate YAML syntax and action references
4. **Maintain Consistency**: Use consistent terminology and formatting
5. **Add Navigation**: Update this README when adding new documents

## Feedback

If you find issues with the documentation or have suggestions for improvement:

1. Check existing examples and troubleshooting sections
2. Review the complete guides for additional context
3. Consider contributing improvements or additional examples

The documentation is designed to be comprehensive yet approachable - from quick start examples to detailed API references.