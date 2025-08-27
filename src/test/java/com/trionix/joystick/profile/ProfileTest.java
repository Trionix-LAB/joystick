package com.trionix.joystick.profile;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class ProfileTest {
    
    @Test
    void shouldCreateProfileWithValidData() {
        // Given
        List<Binding> bindings = List.of(
            new Binding("A.press", "take_screenshot"),
            new Binding("LY<-0.1", "move_up")
        );
        
        // When
        Profile profile = new Profile(1, "Test Profile", bindings);
        
        // Then
        assertThat(profile.schemaVersion()).isEqualTo(1);
        assertThat(profile.name()).isEqualTo("Test Profile");
        assertThat(profile.bindings()).hasSize(2);
        assertThat(profile.bindings().get(0).gesture()).isEqualTo("A.press");
        assertThat(profile.bindings().get(0).action()).isEqualTo("take_screenshot");
    }
    
    @Test
    void shouldReturnTrueForSupportedSchemaVersion() {
        // Given
        Profile profile = new Profile(Profile.CURRENT_SCHEMA_VERSION, "Test", List.of());
        
        // When & Then
        assertThat(profile.isSchemaVersionSupported()).isTrue();
    }
    
    @Test
    void shouldReturnFalseForUnsupportedSchemaVersion() {
        // Given
        Profile profile = new Profile(999, "Test", List.of());
        
        // When & Then
        assertThat(profile.isSchemaVersionSupported()).isFalse();
    }
}