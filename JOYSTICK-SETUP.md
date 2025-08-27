# Joystick ROV Control Setup Guide

## Quick Start

### 1. Connect Your Gamepad
- Connect any SDL-compatible gamepad (Xbox, PlayStation, etc.)
- Ensure it's recognized by your system

### 2. Run the Real Joystick Example
```bash
run-real-joystick-rov.bat
```

### 3. Test Controls
- **Move sticks** → See movement commands
- **Press buttons** → See mode changes and functions
- **Press GUIDE button** → Exit system

## Control Reference Card

```
🎮 ROV CONTROL MAPPING

MOVEMENT:
├─ Left Stick Y     → Ascent/Descent
├─ Right Stick Y    → Forward/Backward  
└─ Right Stick X    → Port/Starboard

ROTATION:
├─ RB (hold)        → Rotate Right
└─ LB (hold)        → Rotate Left

CAMERA & TRIM:
├─ D-Pad Up/Down    → Camera Up/Down
└─ D-Pad Left/Right → Trim Left/Right

MODES & FUNCTIONS:
├─ Y                → Manipulator Mode Toggle
├─ Start            → Speed Mode (1→2→3)
├─ A                → Depth Hold Toggle
├─ Back             → Heading Hold Toggle
├─ X                → Lights Cycle
└─ B                → Take Photo

MANIPULATOR:
├─ LT (30%+)        → Open Grip / Rotate Left
└─ RT (30%+)        → Close Grip / Rotate Right

SYSTEM:
└─ Guide            → Exit System
```

## Files Overview

| File | Purpose |
|------|---------|
| `RealJoystickRovExample.java` | **Main example** - Real SDL joystick input |
| `RovControlExample.java` | Simulation example (no hardware needed) |
| `run-real-joystick-rov.bat` | **Launch script** for real joystick |
| `run-rov-example.bat` | Launch script for simulation |
| `ROV-EXAMPLE-README.md` | Detailed documentation |

## Troubleshooting

### No Controller Detected
1. Check gamepad is connected and powered on
2. Test gamepad in Windows Game Controllers settings
3. Try different USB port
4. Ensure gamepad drivers are installed

### SDL Initialization Failed
1. Restart the application
2. Disconnect and reconnect gamepad
3. Check Windows permissions for the application

### Actions Not Working
1. Verify you're using the real joystick example (not simulation)
2. Check console output for input events
3. Ensure gamepad is the first controller (index 0)

## Advanced Usage

### Custom Actions
Replace console output actions with your own implementations:

```java
.add(new LambdaAction("heave_control", ctx -> {
    float value = ctx.getInputEvent().value();
    // Send actual ROV command here
    rovSystem.setHeave(value);
}))
```

### Network Integration
Send commands over network to ROV:

```java
.add(new LambdaAction("take_photo", ctx -> {
    rovNetwork.sendCommand("CAMERA_CAPTURE");
}))
```

### State Persistence
Save/load ROV settings:

```java
.add(new LambdaAction("toggle_depth_hold", ctx -> {
    boolean enabled = !depthHold.get();
    depthHold.set(enabled);
    rovSettings.save("depth_hold", enabled);
}))
```

## Performance Notes

- Input polling: ~67Hz (15ms intervals)
- Deadzone: 0.12 (12% of stick range)
- Y-axis: Inverted (up = negative)
- Trigger threshold: 30% for activation
- Thread-safe state management
- Graceful SDL cleanup on exit