package com.trionix.joystick.input;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.InputEvent;

/**
 * Normalizes raw controller input into standardized InputEvents.
 * Handles deadzone filtering, Y-axis inversion, button state tracking,
 * and DPAD state management from POV input.
 */
public class Normalizer {
    private final float deadzone;
    private final boolean invertYAxis;
    
    // State tracking for button press/release events
    private final Map<Control, Boolean> buttonStates = new EnumMap<>(Control.class);
    
    // State tracking for DPAD from POV input
    private final Map<Control, Boolean> dpadStates = new EnumMap<>(Control.class);
    
    // No axis de-duplication: always emit events for provided values
    
    /**
     * Creates a Normalizer with default settings.
     * Default deadzone: 0.12, Y-axis inversion: enabled
     */
    public Normalizer() {
        this(0.12f, true);
    }
    
    /**
     * Creates a Normalizer with custom settings.
     * 
     * @param deadzone threshold below which axis values are treated as zero
     * @param invertYAxis whether to invert Y-axis values (up = negative)
     */
    public Normalizer(float deadzone, boolean invertYAxis) {
        this.deadzone = deadzone;
        this.invertYAxis = invertYAxis;
        
        // Initialize button states
        for (Control control : Control.values()) {
            if (isButton(control)) {
                buttonStates.put(control, false);
            }
        }
        
        // Initialize DPAD states
        dpadStates.put(Control.DPAD_UP, false);
        dpadStates.put(Control.DPAD_DOWN, false);
        dpadStates.put(Control.DPAD_LEFT, false);
        dpadStates.put(Control.DPAD_RIGHT, false);
    }
    
    /**
     * Processes a button input and generates PRESS/RELEASE events if state changed.
     * 
     * @param deviceId controller device ID
     * @param control button control
     * @param pressed current button state
     * @return list of generated events (empty if no state change)
     */
    public List<InputEvent> processButton(int deviceId, Control control, boolean pressed) {
        List<InputEvent> events = new ArrayList<>();
        
        Boolean previousState = buttonStates.get(control);
        if (previousState == null || previousState != pressed) {
            buttonStates.put(control, pressed);
            
            InputEvent.Kind kind = pressed ? InputEvent.Kind.PRESS : InputEvent.Kind.RELEASE;
            events.add(new InputEvent(deviceId, control, kind, pressed ? 1.0f : 0.0f, System.nanoTime()));
        }
        
        return events;
    }
    
    /**
     * Processes an axis input with deadzone filtering and Y-axis inversion.
     * 
     * @param deviceId controller device ID
     * @param control axis control
     * @param rawValue raw axis value from SDL
     * @return InputEvent with normalized value, or null if within deadzone
     */
    public InputEvent processAxis(int deviceId, Control control, float rawValue) {
        // Apply deadzone filtering
        float normalizedValue = Math.abs(rawValue) <= deadzone ? 0.0f : rawValue;

        // Apply Y-axis inversion if enabled
        if (invertYAxis && isYAxis(control)) {
            normalizedValue = -normalizedValue;
        }

        // Always emit AXIS event (tests expect non-null even for same value)
        return new InputEvent(deviceId, control, InputEvent.Kind.AXIS, normalizedValue, System.nanoTime());
    }
    
    /**
     * Processes POV (Point of View) hat input and generates DPAD events.
     * POV values are typically in degrees: 0=up, 90=right, 180=down, 270=left, -1=centered
     * 
     * @param deviceId controller device ID
     * @param povValue POV hat value in degrees (-1 for centered)
     * @return list of DPAD events for state changes
     */
    public List<InputEvent> processPov(int deviceId, int povValue) {
        List<InputEvent> events = new ArrayList<>();
        
        // Determine current DPAD states from POV value
        boolean up = false, down = false, left = false, right = false;
        
        if (povValue != -1) {
            // POV can have diagonal values, so check ranges
            if (povValue >= 315 || povValue <= 45) up = true;
            if (povValue >= 45 && povValue <= 135) right = true;
            if (povValue >= 135 && povValue <= 225) down = true;
            if (povValue >= 225 && povValue < 315) left = true;
        }
        
        // Generate events for state changes
        events.addAll(updateDpadState(deviceId, Control.DPAD_UP, up));
        events.addAll(updateDpadState(deviceId, Control.DPAD_DOWN, down));
        events.addAll(updateDpadState(deviceId, Control.DPAD_LEFT, left));
        events.addAll(updateDpadState(deviceId, Control.DPAD_RIGHT, right));
        
        return events;
    }
    
    /**
     * Updates DPAD state and generates events if changed.
     */
    private List<InputEvent> updateDpadState(int deviceId, Control control, boolean pressed) {
        List<InputEvent> events = new ArrayList<>();
        
        Boolean previousState = dpadStates.get(control);
        if (previousState == null || previousState != pressed) {
            dpadStates.put(control, pressed);
            
            InputEvent.Kind kind = pressed ? InputEvent.Kind.PRESS : InputEvent.Kind.RELEASE;
            events.add(new InputEvent(deviceId, control, kind, pressed ? 1.0f : 0.0f, System.nanoTime()));
        }
        
        return events;
    }
    
    /**
     * Checks if a control is a button (not an axis).
     */
    private boolean isButton(Control control) {
        return switch (control) {
            case LX, LY, RX, RY -> false;  // Axes
            default -> true;  // All others are buttons
        };
    }
    
    /**
     * Checks if a control is a Y-axis that should be inverted.
     */
    private boolean isYAxis(Control control) {
        return control == Control.LY || control == Control.RY;
    }
    
    /**
     * Gets the current deadzone threshold.
     */
    public float getDeadzone() {
        return deadzone;
    }
    
    /**
     * Gets whether Y-axis inversion is enabled.
     */
    public boolean isYAxisInverted() {
        return invertYAxis;
    }
}