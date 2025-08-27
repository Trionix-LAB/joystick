# YAML Configuration Guide

This guide explains how to create and configure YAML profiles for the Trionix Joystick generic action system.

## Overview

YAML profiles define the mapping between controller gestures (button presses, axis movements) and your custom actions. The generic action system allows you to reference any registered action using string identifiers.

## Basic Profile Structure

```yaml
schemaVersion: 1
name: "Profile Name"
bindings:
  - gesture: "A.press"
    action: "your_action_id"
  - gesture: "LY<-0.1"
    action: "another_action_id"
```

### Required Fields

- `schemaVersion`: Must be `1` (for compatibility)
- `name`: Descriptive name for the profile
- `bindings`: Array of gesture-to-action mappings

### Binding Structure

Each binding has two required fields:
- `gesture`: Controller gesture pattern (see Gesture Syntax below)
- `action`: String identifier of a registered action

## Gesture Syntax

### Button Gestures

#### Press Events
```yaml
bindings:
  - gesture: "A.press"
    action: "primary_action"
  - gesture: "B.press"
    action: "secondary_action"
  - gesture: "X.press"
    action: "tertiary_action"
  - gesture: "Y.press"
    action: "quaternary_action"
```

#### Release Events
```yaml
bindings:
  - gesture: "A.release"
    action: "stop_primary"
  - gesture: "START.release"
    action: "pause_game"
```

#### Available Buttons
- **Face Buttons:** `A`, `B`, `X`, `Y`
- **Bumpers:** `LB`, `RB`
- **System:** `START`, `BACK`
- **Stick Clicks:** `LSTICK`, `RSTICK`
- **DPAD:** `DPAD_UP`, `DPAD_DOWN`, `DPAD_LEFT`, `DPAD_RIGHT`

### Axis Threshold Gestures

#### Basic Threshold Syntax
```yaml
bindings:
  # Left stick horizontal movement
  - gesture: "LX>0.1"     # Right movement
    action: "move_right"
  - gesture: "LX<-0.1"    # Left movement
    action: "move_left"
    
  # Left stick vertical movement (Y-axis inverted by default)
  - gesture: "LY<-0.1"    # Up movement (negative due to inversion)
    action: "move_up"
  - gesture: "LY>0.1"     # Down movement
    action: "move_down"
```

#### Trigger Gestures
```yaml
bindings:
  # Trigger thresholds
  - gesture: "LT>0.3"     # Left trigger 30% pressed
    action: "aim_weapon"
  - gesture: "RT>0.5"     # Right trigger 50% pressed
    action: "fire_weapon"
  - gesture: "RT>0.9"     # Right trigger 90% pressed
    action: "fire_heavy"
```

#### Available Axes
- **Left Stick:** `LX`, `LY`
- **Right Stick:** `RX`, `RY`
- **Triggers:** `LT`, `RT`

### Threshold Operators
- `>` - Greater than (positive direction)
- `<` - Less than (negative direction)

### Hysteresis Behavior

The system includes automatic hysteresis (delta 0.02) to prevent rapid re-triggering:
- When threshold is crossed, action triggers
- Action won't trigger again until value moves 0.02 away from threshold
- Prevents oscillation near threshold boundaries

## Complete Profile Examples

### Basic Movement Profile
```yaml
schemaVersion: 1
name: "Basic Movement Controls"
bindings:
  # Movement with left stick
  - gesture: "LX<-0.1"
    action: "move_left"
  - gesture: "LX>0.1"
    action: "move_right"
  - gesture: "LY<-0.1"
    action: "move_forward"
  - gesture: "LY>0.1"
    action: "move_backward"
    
  # Actions with face buttons
  - gesture: "A.press"
    action: "jump"
  - gesture: "B.press"
    action: "crouch"
  - gesture: "X.press"
    action: "interact"
  - gesture: "Y.press"
    action: "inventory"
    
  # System controls
  - gesture: "START.press"
    action: "pause_game"
  - gesture: "BACK.press"
    action: "show_map"
```

### Advanced Gaming Profile
```yaml
schemaVersion: 1
name: "Advanced Gaming Controls"
bindings:
  # Analog movement
  - gesture: "LX<-0.05"
    action: "strafe_left"
  - gesture: "LX>0.05"
    action: "strafe_right"
  - gesture: "LY<-0.05"
    action: "move_forward"
  - gesture: "LY>0.05"
    action: "move_backward"
    
  # Camera control
  - gesture: "RX<-0.1"
    action: "look_left"
  - gesture: "RX>0.1"
    action: "look_right"
  - gesture: "RY<-0.1"
    action: "look_up"
  - gesture: "RY>0.1"
    action: "look_down"
    
  # Combat
  - gesture: "RT>0.1"
    action: "fire_weapon"
  - gesture: "LT>0.1"
    action: "aim_weapon"
  - gesture: "RB.press"
    action: "reload_weapon"
  - gesture: "LB.press"
    action: "throw_grenade"
    
  # Actions
  - gesture: "A.press"
    action: "jump"
  - gesture: "B.press"
    action: "melee_attack"
  - gesture: "X.press"
    action: "interact"
  - gesture: "Y.press"
    action: "switch_weapon"
    
  # DPAD shortcuts
  - gesture: "DPAD_UP.press"
    action: "select_item_1"
  - gesture: "DPAD_RIGHT.press"
    action: "select_item_2"
  - gesture: "DPAD_DOWN.press"
    action: "select_item_3"
  - gesture: "DPAD_LEFT.press"
    action: "select_item_4"
```

### Robotics Control Profile
```yaml
schemaVersion: 1
name: "ROV Control Profile"
bindings:
  # Thruster control
  - gesture: "LY<-0.05"
    action: "surge_forward"
  - gesture: "LY>0.05"
    action: "surge_backward"
  - gesture: "LX<-0.05"
    action: "sway_left"
  - gesture: "LX>0.05"
    action: "sway_right"
    
  # Vertical movement
  - gesture: "RT>0.05"
    action: "heave_up"
  - gesture: "LT>0.05"
    action: "heave_down"
    
  # Rotation
  - gesture: "RX<-0.1"
    action: "yaw_left"
  - gesture: "RX>0.1"
    action: "yaw_right"
    
  # Camera control
  - gesture: "RY<-0.1"
    action: "camera_tilt_up"
  - gesture: "RY>0.1"
    action: "camera_tilt_down"
    
  # Lights and tools
  - gesture: "A.press"
    action: "toggle_lights"
  - gesture: "B.press"
    action: "toggle_camera_recording"
  - gesture: "X.press"
    action: "manipulator_open"
  - gesture: "Y.press"
    action: "manipulator_close"
    
  # Emergency controls
  - gesture: "START.press"
    action: "emergency_surface"
  - gesture: "BACK.press"
    action: "all_stop"
```

### Debug and Development Profile
```yaml
schemaVersion: 1
name: "Debug Profile"
bindings:
  # Debug actions
  - gesture: "A.press"
    action: "debug_print_state"
  - gesture: "B.press"
    action: "debug_toggle_logging"
  - gesture: "X.press"
    action: "debug_take_screenshot"
  - gesture: "Y.press"
    action: "debug_save_data"
    
  # Test different thresholds
  - gesture: "LX>0.1"
    action: "test_low_threshold"
  - gesture: "LX>0.5"
    action: "test_medium_threshold"
  - gesture: "LX>0.9"
    action: "test_high_threshold"
    
  # Trigger sensitivity testing
  - gesture: "RT>0.05"
    action: "trigger_very_light"
  - gesture: "RT>0.25"
    action: "trigger_light"
  - gesture: "RT>0.5"
    action: "trigger_medium"
  - gesture: "RT>0.75"
    action: "trigger_heavy"
  - gesture: "RT>0.95"
    action: "trigger_full"
```

## Profile Loading and Validation

### Loading Profiles
```java
// Load from classpath resources
Profile profile = ProfileLoader.load("profiles/my-profile.yaml");

// Load from file system
Profile profile = ProfileLoader.load(Paths.get("config/custom-profile.yaml"));
```

### Validation Rules

The system validates profiles at load time:

1. **Schema Version:** Must be `1`
2. **Required Fields:** `name` and `bindings` must be present
3. **Gesture Syntax:** All gestures must follow valid syntax patterns
4. **Action Registration:** All referenced actions must be registered in ActionRegistry

### Common Validation Errors

#### Invalid Gesture Syntax
```yaml
# ❌ Invalid - missing operator
- gesture: "LX0.1"
  action: "move_right"

# ❌ Invalid - wrong button name
- gesture: "BUTTON_A.press"
  action: "jump"

# ✅ Valid
- gesture: "LX>0.1"
  action: "move_right"
- gesture: "A.press"
  action: "jump"
```

#### Unregistered Actions
```yaml
# ❌ Will fail if "nonexistent_action" is not registered
- gesture: "A.press"
  action: "nonexistent_action"

# ✅ Valid if action is registered
- gesture: "A.press"
  action: "registered_action"
```

## Best Practices

### Gesture Design

#### Use Appropriate Thresholds
```yaml
# Good: Small threshold for responsive movement
- gesture: "LX>0.05"
  action: "move_right"

# Good: Larger threshold for deliberate actions
- gesture: "RT>0.3"
  action: "fire_weapon"

# Avoid: Too small threshold (noise sensitive)
- gesture: "LX>0.01"
  action: "move_right"
```

#### Consider Hysteresis
```yaml
# The system automatically handles hysteresis
# These thresholds work well together:
- gesture: "LX>0.1"    # Triggers at 0.1
  action: "move_right"  # Stops triggering at 0.08 (0.1 - 0.02)
- gesture: "LX<-0.1"   # Triggers at -0.1
  action: "move_left"   # Stops triggering at -0.08
```

### Action Organization

#### Group Related Actions
```yaml
# Movement group
- gesture: "LX<-0.1"
  action: "move_left"
- gesture: "LX>0.1"
  action: "move_right"
- gesture: "LY<-0.1"
  action: "move_forward"
- gesture: "LY>0.1"
  action: "move_backward"

# Combat group
- gesture: "RT>0.1"
  action: "fire_primary"
- gesture: "LT>0.1"
  action: "fire_secondary"
- gesture: "RB.press"
  action: "reload"
```

#### Use Descriptive Action Names
```yaml
# ✅ Good: Descriptive names
- gesture: "A.press"
  action: "player_jump"
- gesture: "B.press"
  action: "player_crouch"

# ❌ Avoid: Generic names
- gesture: "A.press"
  action: "action1"
- gesture: "B.press"
  action: "do_something"
```

### Profile Management

#### Multiple Profiles
Create different profiles for different contexts:

```
profiles/
├── game-fps.yaml          # First-person shooter controls
├── game-racing.yaml       # Racing game controls
├── robotics-rov.yaml      # ROV control
├── debug-testing.yaml     # Development and testing
└── accessibility.yaml     # Accessibility-focused controls
```

#### Profile Switching
```java
public class ProfileManager {
    private final ActionRegistry registry;
    private BindingResolver currentResolver;
    
    public void switchProfile(String profileName) {
        try {
            Profile profile = ProfileLoader.load("profiles/" + profileName + ".yaml");
            currentResolver = new BindingResolver(profile, registry);
            System.out.println("Switched to profile: " + profile.name());
        } catch (ProfileLoadException e) {
            System.err.println("Failed to load profile: " + e.getMessage());
        }
    }
}
```

## Troubleshooting

### Common Issues

#### Profile Not Loading
```
Error: Profile validation failed: Action not registered: move_forward
```
**Solution:** Ensure all actions referenced in YAML are registered before loading the profile.

#### Gesture Not Triggering
```yaml
# Check threshold values and controller calibration
- gesture: "LX>0.1"  # Try different threshold
  action: "move_right"
```

#### Multiple Actions for Same Gesture
```yaml
# ❌ This creates two bindings for the same gesture
- gesture: "A.press"
  action: "jump"
- gesture: "A.press"
  action: "double_jump"

# ✅ Use composite action instead
- gesture: "A.press"
  action: "jump_combo"  # CompositeAction that calls both
```

### Debug Profile
Use this profile to test controller input:

```yaml
schemaVersion: 1
name: "Controller Debug Profile"
bindings:
  # Test all buttons
  - gesture: "A.press"
    action: "debug_button_a"
  - gesture: "B.press"
    action: "debug_button_b"
  - gesture: "X.press"
    action: "debug_button_x"
  - gesture: "Y.press"
    action: "debug_button_y"
    
  # Test all axes with low thresholds
  - gesture: "LX>0.05"
    action: "debug_left_stick_right"
  - gesture: "LX<-0.05"
    action: "debug_left_stick_left"
  - gesture: "LY>0.05"
    action: "debug_left_stick_down"
  - gesture: "LY<-0.05"
    action: "debug_left_stick_up"
    
  # Test triggers
  - gesture: "LT>0.05"
    action: "debug_left_trigger"
  - gesture: "RT>0.05"
    action: "debug_right_trigger"
```

Register corresponding debug actions:
```java
registry.register(new ConsoleAction("debug_button_a", "Button A pressed"));
registry.register(new ConsoleAction("debug_left_stick_right", "Left stick moved right"));
// ... etc
```