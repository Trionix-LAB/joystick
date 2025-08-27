package com.trionix.joystick.profile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.trionix.joystick.actions.ActionRegistry;
import com.trionix.joystick.events.Control;

/**
 * Loads and validates YAML profiles containing controller gesture-to-action bindings.
 * Supports schema validation and comprehensive error reporting.
 */
public class ProfileLoader {
    private static final Logger logger = LoggerFactory.getLogger(ProfileLoader.class);
    
    private final ObjectMapper yamlMapper;
    private final Set<String> validControls;
    
    // Regex patterns for supported gesture formats
    private static final Pattern BUTTON_GESTURE_PATTERN = Pattern.compile("^([A-Z0-9_]+)\\.(press|release)$");
    private static final Pattern AXIS_THRESHOLD_PATTERN = Pattern.compile("^([A-Z0-9_]+)([><])(.+)$");
    
    public ProfileLoader() {
        this.yamlMapper = new ObjectMapper(new YAMLFactory());
        
        // Cache valid Controls for validation
        this.validControls = Arrays.stream(Control.values())
            .map(Enum::name)
            .collect(Collectors.toSet());
    }
    
    /**
     * Loads a profile from a file path.
     * 
     * @param profilePath path to the YAML profile file
     * @return loaded and validated Profile
     * @throws ProfileLoadException if loading or validation fails
     */
    public Profile loadFromFile(Path profilePath) throws ProfileLoadException {
        try {
            if (!Files.exists(profilePath)) {
                throw new ProfileLoadException("Profile file does not exist: " + profilePath);
            }
            
            try (InputStream inputStream = Files.newInputStream(profilePath)) {
                return loadFromStream(inputStream);
            }
        } catch (IOException e) {
            throw new ProfileLoadException("Failed to read profile file: " + profilePath, e);
        }
    }
    
    /**
     * Loads a profile from an input stream.
     * 
     * @param inputStream stream containing YAML profile data
     * @return loaded and validated Profile
     * @throws ProfileLoadException if loading or validation fails
     */
    public Profile loadFromStream(InputStream inputStream) throws ProfileLoadException {
        try {
            Profile profile = yamlMapper.readValue(inputStream, Profile.class);
            validateProfile(profile);
            logger.info("Successfully loaded profile: {} with {} bindings", 
                       profile.name(), profile.bindings().size());
            return profile;
        } catch (IOException e) {
            throw new ProfileLoadException("Failed to parse YAML profile", e);
        }
    }
    
    /**
     * Loads a profile from an input stream with action registry validation.
     * 
     * @param inputStream stream containing YAML profile data
     * @param actionRegistry registry to validate actions against (optional)
     * @return loaded and validated Profile
     * @throws ProfileLoadException if loading or validation fails
     */
    public Profile loadFromStream(InputStream inputStream, ActionRegistry actionRegistry) throws ProfileLoadException {
        try {
            Profile profile = yamlMapper.readValue(inputStream, Profile.class);
            validateProfile(profile, actionRegistry);
            logger.info("Successfully loaded profile: {} with {} bindings", 
                       profile.name(), profile.bindings().size());
            return profile;
        } catch (IOException e) {
            throw new ProfileLoadException("Failed to parse YAML profile", e);
        }
    }
    
    /**
     * Validates a loaded profile for schema version and gesture formats.
     * 
     * @param profile the profile to validate
     * @throws ProfileLoadException if validation fails
     */
    private void validateProfile(Profile profile) throws ProfileLoadException {
        validateProfile(profile, null);
    }
    
    /**
     * Validates a loaded profile for schema version, gesture formats, and optionally action IDs.
     * 
     * @param profile the profile to validate
     * @param actionRegistry optional registry to validate actions against
     * @throws ProfileLoadException if validation fails
     */
    private void validateProfile(Profile profile, ActionRegistry actionRegistry) throws ProfileLoadException {
        if (profile == null) {
            throw new ProfileLoadException("Profile cannot be null");
        }
        
        // Validate schema version
        if (!profile.isSchemaVersionSupported()) {
            throw new ProfileLoadException(
                String.format("Unsupported schema version: %d. Expected: %d", 
                             profile.schemaVersion(), Profile.CURRENT_SCHEMA_VERSION));
        }
        
        // Validate profile has a name
        if (profile.name() == null || profile.name().trim().isEmpty()) {
            throw new ProfileLoadException("Profile name cannot be null or empty");
        }
        
        // Validate bindings exist
        if (profile.bindings() == null || profile.bindings().isEmpty()) {
            throw new ProfileLoadException("Profile must contain at least one binding");
        }
        
        // Validate each binding
        for (int i = 0; i < profile.bindings().size(); i++) {
            Binding binding = profile.bindings().get(i);
            try {
                validateBinding(binding, actionRegistry);
            } catch (ProfileLoadException e) {
                throw new ProfileLoadException(
                    String.format("Invalid binding at index %d: %s", i, e.getMessage()), e);
            }
        }
    }
    
    /**
     * Validates a single binding for correct gesture format and optionally action ID.
     * 
     * @param binding the binding to validate
     * @param actionRegistry optional registry to validate actions against
     * @throws ProfileLoadException if validation fails
     */
    private void validateBinding(Binding binding, ActionRegistry actionRegistry) throws ProfileLoadException {
        if (binding == null) {
            throw new ProfileLoadException("Binding cannot be null");
        }
        
        // Validate gesture format
        validateGestureFormat(binding.gesture());
        
        // Validate action ID if registry is provided
        if (actionRegistry != null) {
            validateActionId(binding.action(), actionRegistry);
        }
    }
    
    /**
     * Validates that a gesture string matches supported formats.
     * Supported formats:
     * - BUTTON.press (e.g., "A.press")
     * - BUTTON.release (e.g., "A.release") 
     * - AXIS>threshold (e.g., "LY>0.1")
     * - AXIS<threshold (e.g., "RX<-0.2")
     * 
     * @param gesture the gesture string to validate
     * @throws ProfileLoadException if gesture format is invalid
     */
    private void validateGestureFormat(String gesture) throws ProfileLoadException {
        if (gesture == null || gesture.trim().isEmpty()) {
            throw new ProfileLoadException("Gesture cannot be null or empty");
        }
        
        String trimmedGesture = gesture.trim();
        
        // Check button gesture format (BUTTON.press or BUTTON.release)
        var buttonMatcher = BUTTON_GESTURE_PATTERN.matcher(trimmedGesture);
        if (buttonMatcher.matches()) {
            String controlName = buttonMatcher.group(1);
            if (!validControls.contains(controlName)) {
                throw new ProfileLoadException(
                    String.format("Unknown control '%s' in gesture '%s'. Valid controls: %s", 
                                 controlName, gesture, validControls));
            }
            return;
        }
        
        // Check axis threshold format (AXIS>value or AXIS<value)
        var axisMatcher = AXIS_THRESHOLD_PATTERN.matcher(trimmedGesture);
        if (axisMatcher.matches()) {
            String controlName = axisMatcher.group(1);
            String operator = axisMatcher.group(2);
            String thresholdStr = axisMatcher.group(3);
            
            if (!validControls.contains(controlName)) {
                throw new ProfileLoadException(
                    String.format("Unknown control '%s' in gesture '%s'. Valid controls: %s", 
                                 controlName, gesture, validControls));
            }
            
            // Validate threshold value is a valid float
            try {
                float threshold = Float.parseFloat(thresholdStr);
                // Axis values should be in reasonable range [-2, 2] (allowing some margin beyond [-1, 1])
                if (threshold < -2.0f || threshold > 2.0f) {
                    throw new ProfileLoadException(
                        String.format("Threshold value %.2f in gesture '%s' is outside reasonable range [-2.0, 2.0]", 
                                     threshold, gesture));
                }
            } catch (NumberFormatException e) {
                throw new ProfileLoadException(
                    String.format("Invalid threshold value '%s' in gesture '%s'", thresholdStr, gesture));
            }
            return;
        }
        
        // If we get here, the gesture format is not recognized
        throw new ProfileLoadException(
            String.format("Invalid gesture format '%s'. Supported formats: " +
                         "BUTTON.press, BUTTON.release, AXIS>threshold, AXIS<threshold", gesture));
    }
    
    /**
     * Validates that an action string corresponds to a registered action.
     * 
     * @param action the action string to validate
     * @param actionRegistry the registry to validate against
     * @throws ProfileLoadException if action ID is invalid
     */
    private void validateActionId(String action, ActionRegistry actionRegistry) throws ProfileLoadException {
        if (action == null || action.trim().isEmpty()) {
            throw new ProfileLoadException("Action cannot be null or empty");
        }
        
        String trimmedAction = action.trim();
        if (!actionRegistry.isRegistered(trimmedAction)) {
            Set<String> validActions = actionRegistry.getRegisteredActions();
            throw new ProfileLoadException(
                String.format("Unknown action '%s'. Valid actions: %s", 
                             trimmedAction, validActions));
        }
    }
}