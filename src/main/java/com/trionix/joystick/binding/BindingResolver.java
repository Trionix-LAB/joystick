package com.trionix.joystick.binding;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.trionix.joystick.actions.Action;
import com.trionix.joystick.actions.ActionRegistry;
import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.InputEvent;
import com.trionix.joystick.profile.Binding;
import com.trionix.joystick.profile.Profile;

/**
 * Resolves controller input events to actions based on configured gesture bindings.
 * Supports button press/release patterns and axis threshold crossing patterns.
 * Maintains state for axis threshold crossings with hysteresis to prevent oscillation.
 */
public class BindingResolver {
    
    // Regex patterns for gesture matching
    private static final Pattern BUTTON_PATTERN = Pattern.compile("^([A-Z_0-9]+)\\.(press|release)$");
    private static final Pattern AXIS_PATTERN = Pattern.compile("^([A-Z_0-9]+)([><])(-?\\d*\\.?\\d+)$");
    
    // Hysteresis threshold to prevent oscillation around threshold values
    private static final float HYSTERESIS_DELTA = 0.02f;
    
    private final Map<String, String> gestureToAction = new HashMap<>();
    private final Map<String, Boolean> thresholdStates = new HashMap<>();
    private final ActionRegistry actionRegistry;
    
    /**
     * Creates a new BindingResolver with the specified profile and action registry.
     * 
     * @param profile the profile containing gesture-to-action bindings
     * @param actionRegistry the registry containing available actions
     * @throws IllegalArgumentException if profile contains invalid gestures or actions
     */
    public BindingResolver(Profile profile, ActionRegistry actionRegistry) {
        if (profile == null) {
            throw new IllegalArgumentException("Profile cannot be null");
        }
        if (actionRegistry == null) {
            throw new IllegalArgumentException("ActionRegistry cannot be null");
        }
        
        this.actionRegistry = actionRegistry;
        loadBindings(profile.bindings());
    }
    
    /**
     * Processes an input event and returns any matching actions.
     * 
     * @param event the input event to process
     * @return list of actions that should be triggered, empty if no matches
     */
    public List<Action> resolve(InputEvent event) {
        if (event == null) {
            return Collections.emptyList();
        }
        
        List<Action> actions = new ArrayList<>();
        
        // Handle button events
        if (event.kind() == InputEvent.Kind.PRESS || event.kind() == InputEvent.Kind.RELEASE) {
            String gesture = event.control().name() + "." + event.kind().name().toLowerCase();
            String actionId = gestureToAction.get(gesture);
            if (actionId != null) {
                Action action = actionRegistry.get(actionId);
                if (action != null) {
                    actions.add(action);
                }
            }
        }
        
        // Handle axis events
        if (event.kind() == InputEvent.Kind.AXIS) {
            actions.addAll(resolveAxisThresholds(event));
        }
        
        return actions;
    }
    
    /**
     * Loads bindings from the profile and validates gesture patterns and action IDs.
     */
    private void loadBindings(List<Binding> bindings) {
        for (Binding binding : bindings) {
            validateAndStoreBinding(binding);
        }
    }
    
    /**
     * Validates a binding and stores it in the appropriate data structure.
     */
    private void validateAndStoreBinding(Binding binding) {
        String gesture = binding.gesture();
        String actionId = binding.action();
        
        // Validate action ID against registry
        if (!actionRegistry.isRegistered(actionId)) {
            throw new IllegalArgumentException("Action not registered: " + actionId);
        }
        
        // Validate and parse gesture
        if (isButtonGesture(gesture)) {
            validateButtonGesture(gesture);
            gestureToAction.put(gesture, actionId);
        } else if (isAxisGesture(gesture)) {
            validateAxisGesture(gesture);
            gestureToAction.put(gesture, actionId);
        } else {
            throw new IllegalArgumentException("Invalid gesture format: " + gesture);
        }
    }
    
    /**
     * Checks if a gesture is a button pattern (BUTTON.press or BUTTON.release).
     */
    private boolean isButtonGesture(String gesture) {
        return BUTTON_PATTERN.matcher(gesture).matches();
    }
    
    /**
     * Checks if a gesture is an axis pattern (AXIS>value or AXIS<value).
     */
    private boolean isAxisGesture(String gesture) {
        return AXIS_PATTERN.matcher(gesture).matches();
    }
    
    /**
     * Validates a button gesture and ensures the control exists.
     */
    private void validateButtonGesture(String gesture) {
        Matcher matcher = BUTTON_PATTERN.matcher(gesture);
        if (matcher.matches()) {
            String controlName = matcher.group(1);
            try {
                Control.valueOf(controlName);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Unknown control: " + controlName);
            }
        }
    }
    
    /**
     * Validates an axis gesture and ensures the control exists and is an axis.
     */
    private void validateAxisGesture(String gesture) {
        Matcher matcher = AXIS_PATTERN.matcher(gesture);
        if (matcher.matches()) {
            String controlName = matcher.group(1);
            Control control;
            try {
                control = Control.valueOf(controlName);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Unknown control: " + controlName);
            }
            
            // Verify it's an axis control
            if (!isAxisControl(control)) {
                throw new IllegalArgumentException("Control " + controlName + " is not an axis");
            }
        }
    }
    
    /**
     * Checks if a control is an axis (analog input).
     */
    private boolean isAxisControl(Control control) {
        return control == Control.LX || control == Control.LY || 
               control == Control.RX || control == Control.RY ||
               control == Control.LT || control == Control.RT;
    }
    
    /**
     * Resolves axis threshold crossings with hysteresis.
     */
    private List<Action> resolveAxisThresholds(InputEvent event) {
        List<Action> actions = new ArrayList<>();
        Control control = event.control();
        float value = event.value();
        
        // Check all registered axis thresholds for this control
        for (Map.Entry<String, String> entry : gestureToAction.entrySet()) {
            String gesture = entry.getKey();
            String actionId = entry.getValue();
            
            if (isAxisGesture(gesture) && gestureMatchesControl(gesture, control)) {
                Matcher matcher = AXIS_PATTERN.matcher(gesture);
                if (matcher.matches()) {
                    String operator = matcher.group(2);
                    float threshold = Float.parseFloat(matcher.group(3));
                    
                    if (checkAxisThresholdCrossing(control, value, operator, threshold)) {
                        Action action = actionRegistry.get(actionId);
                        if (action != null) {
                            actions.add(action);
                        }
                    }
                }
            }
        }
        
        return actions;
    }
    
    /**
     * Checks if a gesture pattern matches the given control.
     */
    private boolean gestureMatchesControl(String gesture, Control control) {
        Matcher matcher = AXIS_PATTERN.matcher(gesture);
        if (matcher.matches()) {
            String controlName = matcher.group(1);
            return control.name().equals(controlName);
        }
        return false;
    }
    
    /**
     * Checks if an axis value crosses a threshold with hysteresis.
     */
    private boolean checkAxisThresholdCrossing(Control control, float value, String operator, float threshold) {
        String key = control.name() + operator + threshold;
        
        if (">".equals(operator)) {
            return checkThresholdCrossingAbove(value, threshold, key);
        } else if ("<".equals(operator)) {
            return checkThresholdCrossingBelow(value, threshold, key);
        }
        
        return false;
    }
    
    /**
     * Checks threshold crossing for "greater than" conditions with hysteresis.
     */
    private boolean checkThresholdCrossingAbove(float value, float threshold, String key) {
        Boolean wasAbove = thresholdStates.get(key);
        boolean isAbove = value > threshold;
        boolean crossedUp = false;
        
        if (wasAbove == null || !wasAbove) {
            // Was not above threshold, check if we crossed up
            if (isAbove) {
                crossedUp = true;
                thresholdStates.put(key, true);
            }
        } else {
            // Was above threshold, check if we fell below with hysteresis
            if (value < threshold - HYSTERESIS_DELTA) {
                thresholdStates.put(key, false);
            }
        }
        
        return crossedUp;
    }
    
    /**
     * Checks threshold crossing for "less than" conditions with hysteresis.
     */
    private boolean checkThresholdCrossingBelow(float value, float threshold, String key) {
        Boolean wasBelow = thresholdStates.get(key);
        boolean isBelow = value < threshold;
        boolean crossedDown = false;
        
        if (wasBelow == null || !wasBelow) {
            // Was not below threshold, check if we crossed down
            if (isBelow) {
                crossedDown = true;
                thresholdStates.put(key, true);
            }
        } else {
            // Was below threshold, check if we rose above with hysteresis
            if (value > threshold + HYSTERESIS_DELTA) {
                thresholdStates.put(key, false);
            }
        }
        
        return crossedDown;
    }
    
    /**
     * Gets all configured gesture patterns.
     * 
     * @return set of all gesture patterns
     */
    public Set<String> getConfiguredGestures() {
        return Collections.unmodifiableSet(gestureToAction.keySet());
    }
    
    /**
     * Gets the action ID mapped to a specific gesture.
     * 
     * @param gesture the gesture pattern
     * @return the mapped action ID, or null if not found
     */
    public String getActionIdForGesture(String gesture) {
        return gestureToAction.get(gesture);
    }
    
    /**
     * Gets the action mapped to a specific gesture.
     * 
     * @param gesture the gesture pattern
     * @return the mapped action, or null if not found
     */
    public Action getActionForGesture(String gesture) {
        String actionId = gestureToAction.get(gesture);
        return actionId != null ? actionRegistry.get(actionId) : null;
    }
}