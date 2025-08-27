package com.trionix.joystick.profile;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProfileLoaderTest {
    
    private ProfileLoader profileLoader;
    
    @BeforeEach
    void setUp() {
        profileLoader = new ProfileLoader();
    }
    
    @Test
    void shouldLoadValidProfileFromFile(@TempDir Path tempDir) throws Exception {
        // Given
        String yamlContent = """
            schemaVersion: 1
            name: "Test Profile"
            bindings:
              - gesture: "A.press"
                action: "take_screenshot"
              - gesture: "LY<-0.1"
                action: "move_up"
            """;
        
        Path profileFile = tempDir.resolve("test-profile.yaml");
        Files.writeString(profileFile, yamlContent);
        
        // When
        Profile profile = profileLoader.loadFromFile(profileFile);
        
        // Then
        assertThat(profile.schemaVersion()).isEqualTo(1);
        assertThat(profile.name()).isEqualTo("Test Profile");
        assertThat(profile.bindings()).hasSize(2);
        assertThat(profile.bindings().get(0).gesture()).isEqualTo("A.press");
        assertThat(profile.bindings().get(0).action()).isEqualTo("take_screenshot");
        assertThat(profile.bindings().get(1).gesture()).isEqualTo("LY<-0.1");
        assertThat(profile.bindings().get(1).action()).isEqualTo("move_up");
    }
    
    @Test
    void shouldLoadValidProfileFromStream() throws Exception {
        // Given
        String yamlContent = """
            schemaVersion: 1
            name: "Stream Profile"
            bindings:
              - gesture: "B.release"
                action: "toggle_lights"
            """;
        
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes());
        
        // When
        Profile profile = profileLoader.loadFromStream(inputStream);
        
        // Then
        assertThat(profile.schemaVersion()).isEqualTo(1);
        assertThat(profile.name()).isEqualTo("Stream Profile");
        assertThat(profile.bindings()).hasSize(1);
        assertThat(profile.bindings().get(0).gesture()).isEqualTo("B.release");
        assertThat(profile.bindings().get(0).action()).isEqualTo("toggle_lights");
    }
    
    @Test
    void shouldThrowExceptionForNonExistentFile(@TempDir Path tempDir) {
        // Given
        Path nonExistentFile = tempDir.resolve("non-existent.yaml");
        
        // When & Then
        assertThatThrownBy(() -> profileLoader.loadFromFile(nonExistentFile))
            .isInstanceOf(ProfileLoadException.class)
            .hasMessageContaining("Profile file does not exist");
    }
    
    @Test
    void shouldThrowExceptionForInvalidYaml() {
        // Given
        String invalidYaml = "invalid: yaml: content: [unclosed";
        ByteArrayInputStream inputStream = new ByteArrayInputStream(invalidYaml.getBytes());
        
        // When & Then
        assertThatThrownBy(() -> profileLoader.loadFromStream(inputStream))
            .isInstanceOf(ProfileLoadException.class)
            .hasMessageContaining("Failed to parse YAML profile");
    }
    
    @Test
    void shouldThrowExceptionForUnsupportedSchemaVersion() {
        // Given
        String yamlContent = """
            schemaVersion: 999
            name: "Future Profile"
            bindings:
              - gesture: "A.press"
                action: "take_screenshot"
            """;
        
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes());
        
        // When & Then
        assertThatThrownBy(() -> profileLoader.loadFromStream(inputStream))
            .isInstanceOf(ProfileLoadException.class)
            .hasMessageContaining("Unsupported schema version: 999");
    }
    
    @Test
    void shouldThrowExceptionForMissingName() {
        // Given
        String yamlContent = """
            schemaVersion: 1
            bindings:
              - gesture: "A.press"
                action: "take_screenshot"
            """;
        
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes());
        
        // When & Then
        assertThatThrownBy(() -> profileLoader.loadFromStream(inputStream))
            .isInstanceOf(ProfileLoadException.class)
            .hasMessageContaining("Profile name cannot be null or empty");
    }
    
    @Test
    void shouldThrowExceptionForEmptyBindings() {
        // Given
        String yamlContent = """
            schemaVersion: 1
            name: "Empty Profile"
            bindings: []
            """;
        
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes());
        
        // When & Then
        assertThatThrownBy(() -> profileLoader.loadFromStream(inputStream))
            .isInstanceOf(ProfileLoadException.class)
            .hasMessageContaining("Profile must contain at least one binding");
    }
    
    @Test
    void shouldThrowExceptionForInvalidGestureFormat() {
        // Given
        String yamlContent = """
            schemaVersion: 1
            name: "Invalid Gesture Profile"
            bindings:
              - gesture: "INVALID_GESTURE"
                action: "take_screenshot"
            """;
        
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes());
        
        // When & Then
        assertThatThrownBy(() -> profileLoader.loadFromStream(inputStream))
            .isInstanceOf(ProfileLoadException.class)
            .hasMessageContaining("Invalid gesture format 'INVALID_GESTURE'");
    }
    
    @Test
    void shouldThrowExceptionForUnknownControl() {
        // Given
        String yamlContent = """
            schemaVersion: 1
            name: "Unknown Control Profile"
            bindings:
              - gesture: "UNKNOWN_BUTTON.press"
                action: "take_screenshot"
            """;
        
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes());
        
        // When & Then
        assertThatThrownBy(() -> profileLoader.loadFromStream(inputStream))
            .isInstanceOf(ProfileLoadException.class)
            .hasMessageContaining("Unknown control 'UNKNOWN_BUTTON'");
    }
    
    @Test
    void shouldThrowExceptionForUnknownActionWhenActionRegistryProvided() {
        // Given
        String yamlContent = """
            schemaVersion: 1
            name: "Unknown Action Profile"
            bindings:
              - gesture: "A.press"
                action: "UNKNOWN_ACTION"
            """;
        
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes());
        
        // Create an empty ActionRegistry (no actions registered)
        com.trionix.joystick.actions.ActionRegistry actionRegistry = new com.trionix.joystick.actions.ActionRegistry();
        
        // When & Then
        assertThatThrownBy(() -> profileLoader.loadFromStream(inputStream, actionRegistry))
            .isInstanceOf(ProfileLoadException.class)
            .hasMessageContaining("Unknown action 'UNKNOWN_ACTION'");
    }
    
    @Test
    void shouldLoadProfileWithoutActionValidationWhenNoRegistryProvided() throws Exception {
        // Given
        String yamlContent = """
            schemaVersion: 1
            name: "Unknown Action Profile"
            bindings:
              - gesture: "A.press"
                action: "UNKNOWN_ACTION"
            """;
        
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes());
        
        // When & Then - should not throw exception when no ActionRegistry is provided
        assertThat(profileLoader.loadFromStream(inputStream))
            .isNotNull()
            .satisfies(profile -> {
                assertThat(profile.name()).isEqualTo("Unknown Action Profile");
                assertThat(profile.bindings()).hasSize(1);
                assertThat(profile.bindings().get(0).action()).isEqualTo("UNKNOWN_ACTION");
            });
    }
    
    @Test
    void shouldValidateButtonPressGestures() throws Exception {
        // Given
        String yamlContent = """
            schemaVersion: 1
            name: "Button Press Profile"
            bindings:
              - gesture: "A.press"
                action: "take_screenshot"
              - gesture: "B.release"
                action: "toggle_lights"
              - gesture: "LB.press"
                action: "rotate_left"
              - gesture: "DPAD_UP.press"
                action: "camera_up"
            """;
        
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes());
        
        // When
        Profile profile = profileLoader.loadFromStream(inputStream);
        
        // Then
        assertThat(profile.bindings()).hasSize(4);
        assertThat(profile.bindings().get(0).gesture()).isEqualTo("A.press");
        assertThat(profile.bindings().get(1).gesture()).isEqualTo("B.release");
        assertThat(profile.bindings().get(2).gesture()).isEqualTo("LB.press");
        assertThat(profile.bindings().get(3).gesture()).isEqualTo("DPAD_UP.press");
    }
    
    @Test
    void shouldValidateAxisThresholdGestures() throws Exception {
        // Given
        String yamlContent = """
            schemaVersion: 1
            name: "Axis Threshold Profile"
            bindings:
              - gesture: "LY<-0.1"
                action: "move_up"
              - gesture: "RX>0.2"
                action: "move_right"
              - gesture: "LX<-0.5"
                action: "move_left"
              - gesture: "RY>1.0"
                action: "move_forward"
            """;
        
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes());
        
        // When
        Profile profile = profileLoader.loadFromStream(inputStream);
        
        // Then
        assertThat(profile.bindings()).hasSize(4);
        assertThat(profile.bindings().get(0).gesture()).isEqualTo("LY<-0.1");
        assertThat(profile.bindings().get(1).gesture()).isEqualTo("RX>0.2");
        assertThat(profile.bindings().get(2).gesture()).isEqualTo("LX<-0.5");
        assertThat(profile.bindings().get(3).gesture()).isEqualTo("RY>1.0");
    }
    
    @Test
    void shouldThrowExceptionForInvalidThresholdValue() {
        // Given
        String yamlContent = """
            schemaVersion: 1
            name: "Invalid Threshold Profile"
            bindings:
              - gesture: "LY<invalid"
                action: "move_up"
            """;
        
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes());
        
        // When & Then
        assertThatThrownBy(() -> profileLoader.loadFromStream(inputStream))
            .isInstanceOf(ProfileLoadException.class)
            .hasMessageContaining("Invalid threshold value 'invalid'");
    }
    
    @Test
    void shouldThrowExceptionForOutOfRangeThreshold() {
        // Given
        String yamlContent = """
            schemaVersion: 1
            name: "Out of Range Threshold Profile"
            bindings:
              - gesture: "LY<-5.0"
                action: "move_up"
            """;
        
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes());
        
        // When & Then
        assertThatThrownBy(() -> profileLoader.loadFromStream(inputStream))
            .isInstanceOf(ProfileLoadException.class)
            .hasMessageContaining("Threshold value -5.00 in gesture 'LY<-5.0' is outside reasonable range");
    }
    
    @Test
    void shouldProvideDetailedErrorForInvalidBinding() {
        // Given
        String yamlContent = """
            schemaVersion: 1
            name: "Invalid Binding Profile"
            bindings:
              - gesture: "A.press"
                action: "take_screenshot"
              - gesture: "INVALID"
                action: "UNKNOWN_ACTION"
            """;
        
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes());
        
        // When & Then
        assertThatThrownBy(() -> profileLoader.loadFromStream(inputStream))
            .isInstanceOf(ProfileLoadException.class)
            .hasMessageContaining("Invalid binding at index 1");
    }
}