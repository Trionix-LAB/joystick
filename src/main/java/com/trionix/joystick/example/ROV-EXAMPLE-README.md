# ROV Control Examples

This directory contains examples demonstrating complete joystick mapping for ROV (Remotely Operated Vehicle) control using the generic action system.

## Available Examples

### 1. `RovControlExample.java` - Simulation Example
Demonstrates ROV control mapping with simulated input events (no physical joystick required).

### 2. `RealJoystickRovExample.java` - Real Joystick Example ⭐
**Recommended for real usage** - Uses actual SDL joystick input for ROV control.

## Control Mapping

### 🕹️ Analog Sticks
- **Left Stick Y (LY)** → Ascent/Descent
- **Right Stick Y (RY)** → Forward/Backward movement  
- **Right Stick X (RX)** → Port/Starboard movement

### 🎯 Bumpers (Rotation)
- **RB (Right Bumper)** → Rotate robot right (hold)
- **LB (Left Bumper)** → Rotate robot left (hold)

### 🎮 D-Pad
- **D-Pad Left/Right** → Trim adjustment
- **D-Pad Up/Down** → Camera rotation up/down

### 🔘 Face Buttons
- **Y** → Manipulator mode (grip ↔ grip rotation)
- **Start** → Speed mode (1 → 2 → 3)
- **A** → Depth and trim hold (on/off)
- **Back** → Heading hold (on/off)
- **X** → Lights: off → low → medium → high
- **B** → Take photo

### 🎚️ Triggers (Manipulator)
- **LT (Left Trigger)** → Grip: open / rotate left (depends on mode)
- **RT (Right Trigger)** → Grip: close / rotate right (depends on mode)

### ⚙️ System
- **Guide/Home** → Exit system

## Running Examples

### Real Joystick Example (Recommended)
**Prerequisites:** Physical gamepad connected to your system

```bash
# Using batch file (recommended)
run-real-joystick-rov.bat

# Manual execution
mvn compile
mvn dependency:copy-dependencies -DoutputDirectory=target/dependency
java -cp "target/classes;target/dependency/*" com.trionix.joystick.example.RealJoystickRovExample
```

### Simulation Example (No Hardware Required)
```bash
# Using batch file
run-rov-example.bat

# Manual execution
java -cp "target/classes;target/dependency/*" com.trionix.joystick.example.RovControlExample
```

## What the Examples Demonstrate

### Real Joystick Example Features
1. **SDL Integration** - Real-time joystick input via SDL2
2. **Event Processing** - Live input event handling and routing
3. **ROV Actions** - 20+ different actions for underwater robot control
4. **State Management** - Tracking modes (speed, manipulator, lighting)
5. **Graceful Shutdown** - Proper SDL cleanup and exit handling
6. **Input Filtering** - Deadzone handling and noise reduction

### Simulation Example Features
1. **ROV Action Creation** - 20 different actions for underwater robot control
2. **YAML Configuration** - Complete profile mapping all control elements
3. **Event Simulation** - Demonstration of different input types (buttons, axes, triggers)
4. **System State** - Tracking modes (speed, manipulator, lighting)
5. **Console Output** - Visual display of all actions

## Code Structure

### Real Joystick Example Components
- `createRovActions()` - Creates all ROV actions with state management
- `loadRovProfile()` - Loads YAML profile with complete mapping
- `RovInputHandler` - Event subscriber that processes real joystick input
- `formatEventDescription()` - Formats input event descriptions

### Simulation Example Components  
- `createRovActions()` - Creates all ROV actions with state
- `loadRovProfile()` - Loads YAML profile with mapping
- `simulateRovControl()` - Simulates various joystick events
- `formatEventDescription()` - Formats event descriptions

### Action Types Used
- **LambdaAction** - Simple actions with lambda functions
- **ConsoleAction** - Actions with console output
- **Stateful Actions** - Actions with internal state (counters, toggles)

## Extending the Examples

To adapt the examples for your needs:

1. **Replace Actions** - Create your own Action classes instead of console output
2. **Modify Mapping** - Edit the YAML profile for your requirements
3. **Add State** - Use AtomicInteger/AtomicBoolean for state tracking
4. **Integrate Hardware** - Connect to actual ROV hardware instead of console output
5. **Add Networking** - Send commands over network to ROV systems

## Hardware Requirements

### Real Joystick Example
- **Required:** SDL-compatible gamepad (Xbox, PlayStation, etc.)
- **Optional:** `gamecontrollerdb.txt` file for additional controller support
- **OS Support:** Windows, Linux, macOS (via SDL2)

### Simulation Example
- **Required:** None - works without any hardware
- **Purpose:** Testing and development without physical controller

## Troubleshooting

### Common Issues
1. **"No controller detected"** - Ensure gamepad is connected and recognized by system
2. **SDL initialization failed** - Check SDL2 libraries are available
3. **Actions not triggering** - Verify YAML profile matches registered action IDs
4. **High CPU usage** - Normal for real-time input polling (15ms intervals)

### Performance Notes
- Real joystick example polls at ~67Hz (15ms intervals) for responsive control
- Input filtering reduces noise from analog sticks and triggers
- Event processing is optimized for real-time ROV control requirements
- System state is thread-safe for concurrent access