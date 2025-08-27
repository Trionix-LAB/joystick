package com.trionix.joystick.example;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

import com.trionix.joystick.actions.ActionRegistry;
import com.trionix.joystick.actions.ActionRegistryBuilder;
import com.trionix.joystick.actions.ConsoleAction;
import com.trionix.joystick.actions.LambdaAction;
import com.trionix.joystick.profile.Profile;
import com.trionix.joystick.profile.ProfileLoader;

/**
 * Tests for GenericJoystickDemo to verify custom action creation and YAML binding.
 */
class GenericJoystickDemoTest {
    
    @Test
    void shouldCreateCustomActionsWithRegistry() {
        // Create action registry with custom actions like the demo
        ActionRegistry registry = new ActionRegistryBuilder()
            .add(new ConsoleAction("say_hello", "Hello from custom action!"))
            .add(new ConsoleAction("show_status", "System status: OK"))
            .add(new LambdaAction("increment_counter", ctx -> {
                System.out.println("Counter incremented");
            }))
            .add(new LambdaAction("toggle_lights", ctx -> {
                System.out.println("Lights toggled");
            }))
            .build();
        
        // Verify actions are registered
        assertThat(registry.getRegisteredActions()).containsExactlyInAnyOrder(
            "say_hello", "show_status", "increment_counter", "toggle_lights"
        );
        
        // Verify actions can be retrieved
        assertThat(registry.get("say_hello")).isNotNull();
        assertThat(registry.get("say_hello").getId()).isEqualTo("say_hello");
        
        assertThat(registry.get("increment_counter")).isNotNull();
        assertThat(registry.get("increment_counter").getId()).isEqualTo("increment_counter");
    }
    
    @Test
    void shouldLoadDemoYamlProfile() throws Exception {
        // Create action registry first
        ActionRegistry registry = new ActionRegistryBuilder()
            .add(new ConsoleAction("say_hello", "Hello"))
            .add(new ConsoleAction("increment_counter", "Counter"))
            .add(new ConsoleAction("toggle_lights", "Lights"))
            .add(new ConsoleAction("show_status", "Status"))
            .add(new ConsoleAction("move_forward", "Forward"))
            .add(new ConsoleAction("move_backward", "Backward"))
            .add(new ConsoleAction("turn_left", "Left"))
            .add(new ConsoleAction("turn_right", "Right"))
            .add(new ConsoleAction("demo_action", "Demo"))
            .build();
        
        // Create YAML content like the demo
        String yamlContent = """
            schemaVersion: 1
            name: "Generic Demo Profile"
            bindings:
              # Button press actions
              - gesture: "A.press"
                action: "say_hello"
              - gesture: "B.press"
                action: "increment_counter"
              - gesture: "X.press"
                action: "toggle_lights"
              - gesture: "Y.press"
                action: "show_status"
              
              # Analog stick movement actions
              - gesture: "LY<-0.3"
                action: "move_forward"
              - gesture: "LY>0.3"
                action: "move_backward"
              - gesture: "RX<-0.3"
                action: "turn_left"
              - gesture: "RX>0.3"
                action: "turn_right"
              
              # Custom demo action
              - gesture: "START.press"
                action: "demo_action"
            """;
        
        // Load profile from string
        ProfileLoader loader = new ProfileLoader();
        InputStream yamlStream = new ByteArrayInputStream(yamlContent.getBytes(StandardCharsets.UTF_8));
        Profile profile = loader.loadFromStream(yamlStream, registry);
        
        // Verify profile loaded correctly
        assertThat(profile.name()).isEqualTo("Generic Demo Profile");
        assertThat(profile.schemaVersion()).isEqualTo(1);
        assertThat(profile.bindings()).hasSize(9);
        
        // Verify specific bindings
        assertThat(profile.bindings().stream()
            .filter(b -> b.gesture().equals("A.press"))
            .findFirst()
            .map(b -> b.action()))
            .hasValue("say_hello");
            
        assertThat(profile.bindings().stream()
            .filter(b -> b.gesture().equals("LY<-0.3"))
            .findFirst()
            .map(b -> b.action()))
            .hasValue("move_forward");
    }
    
    @Test
    void shouldDemonstrateCompleteActionPipeline() throws Exception {
        // This test verifies the complete pipeline works as shown in the demo
        
        // Step 1: Create custom actions
        ActionRegistry registry = new ActionRegistryBuilder()
            .add(new ConsoleAction("test_action", "Test message"))
            .build();
        
        // Step 2: Create YAML profile
        String yamlContent = """
            schemaVersion: 1
            name: "Test Profile"
            bindings:
              - gesture: "A.press"
                action: "test_action"
            """;
        
        ProfileLoader loader = new ProfileLoader();
        InputStream yamlStream = new ByteArrayInputStream(yamlContent.getBytes(StandardCharsets.UTF_8));
        Profile profile = loader.loadFromStream(yamlStream, registry);
        
        // Step 3: Verify binding resolution would work
        // (We can't test the full pipeline without SDL, but we can verify the components)
        assertThat(profile.bindings()).hasSize(1);
        assertThat(profile.bindings().get(0).gesture()).isEqualTo("A.press");
        assertThat(profile.bindings().get(0).action()).isEqualTo("test_action");
        
        // Verify action exists in registry
        assertThat(registry.get("test_action")).isNotNull();
        assertThat(registry.get("test_action").getId()).isEqualTo("test_action");
    }
}