package com.trionix.joystick.profile;

import java.util.List;

/**
 * Represents a YAML profile containing controller gesture-to-action bindings.
 * Includes schema version for compatibility checking and a list of gesture bindings.
 */
public record Profile(
    int schemaVersion,
    String name,
    List<Binding> bindings
) {
    /**
     * Current supported schema version.
     */
    public static final int CURRENT_SCHEMA_VERSION = 1;
    
    /**
     * Validates that this profile has a supported schema version.
     * 
     * @return true if schema version is supported
     */
    public boolean isSchemaVersionSupported() {
        return schemaVersion == CURRENT_SCHEMA_VERSION;
    }
}