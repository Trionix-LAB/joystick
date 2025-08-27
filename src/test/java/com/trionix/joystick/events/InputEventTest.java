package com.trionix.joystick.events;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for InputEvent record and Kind enum.
 */
class InputEventTest {

    @Test
    void shouldCreateInputEventWithAllFields() {
        // Given
        int deviceId = 0;
        Control control = Control.A;
        InputEvent.Kind kind = InputEvent.Kind.PRESS;
        float value = 1.0f;
        long timestamp = System.nanoTime();
        
        // When
        InputEvent event = new InputEvent(deviceId, control, kind, value, timestamp);
        
        // Then
        assertThat(event.deviceId()).isEqualTo(deviceId);
        assertThat(event.control()).isEqualTo(control);
        assertThat(event.kind()).isEqualTo(kind);
        assertThat(event.value()).isEqualTo(value);
        assertThat(event.monoNanos()).isEqualTo(timestamp);
    }
    
    @Test
    void shouldCreateInputEventForButtonPress() {
        // Given/When
        InputEvent event = new InputEvent(0, Control.B, InputEvent.Kind.PRESS, 1.0f, 12345L);
        
        // Then
        assertThat(event.kind()).isEqualTo(InputEvent.Kind.PRESS);
        assertThat(event.value()).isEqualTo(1.0f);
    }
    
    @Test
    void shouldCreateInputEventForButtonRelease() {
        // Given/When
        InputEvent event = new InputEvent(0, Control.X, InputEvent.Kind.RELEASE, 0.0f, 12345L);
        
        // Then
        assertThat(event.kind()).isEqualTo(InputEvent.Kind.RELEASE);
        assertThat(event.value()).isEqualTo(0.0f);
    }
    
    @Test
    void shouldCreateInputEventForAxisMovement() {
        // Given/When
        InputEvent event = new InputEvent(0, Control.LX, InputEvent.Kind.AXIS, 0.75f, 12345L);
        
        // Then
        assertThat(event.kind()).isEqualTo(InputEvent.Kind.AXIS);
        assertThat(event.value()).isEqualTo(0.75f);
        assertThat(event.control()).isEqualTo(Control.LX);
    }
    
    @Test
    void shouldHaveAllKindEnumValues() {
        // Verify all expected Kind enum values exist
        InputEvent.Kind[] kinds = InputEvent.Kind.values();
        
        assertThat(kinds).hasSize(3);
        assertThat(kinds).contains(
            InputEvent.Kind.PRESS,
            InputEvent.Kind.RELEASE,
            InputEvent.Kind.AXIS
        );
    }
    
    @Test
    void shouldSupportNegativeAxisValues() {
        // Given/When
        InputEvent event = new InputEvent(0, Control.LY, InputEvent.Kind.AXIS, -0.85f, 12345L);
        
        // Then
        assertThat(event.value()).isEqualTo(-0.85f);
    }
}