package com.trionix.joystick.input;

import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.InputEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for Normalizer class covering deadzone filtering,
 * Y-axis inversion, button state tracking, and DPAD state management.
 */
class NormalizerTest {
    
    private Normalizer normalizer;
    private static final int DEVICE_ID = 0;
    
    @BeforeEach
    void setUp() {
        normalizer = new Normalizer(); // Default: deadzone=0.12, invertYAxis=true
    }
    
    @Test
    void constructor_defaultSettings() {
        assertThat(normalizer.getDeadzone()).isEqualTo(0.12f);
        assertThat(normalizer.isYAxisInverted()).isTrue();
    }
    
    @Test
    void constructor_customSettings() {
        Normalizer custom = new Normalizer(0.05f, false);
        assertThat(custom.getDeadzone()).isEqualTo(0.05f);
        assertThat(custom.isYAxisInverted()).isFalse();
    }
    
    // Deadzone filtering tests
    
    @Test
    void processAxis_belowDeadzone_returnsZero() {
        InputEvent event = normalizer.processAxis(DEVICE_ID, Control.LX, 0.10f);
        
        assertThat(event.deviceId()).isEqualTo(DEVICE_ID);
        assertThat(event.control()).isEqualTo(Control.LX);
        assertThat(event.kind()).isEqualTo(InputEvent.Kind.AXIS);
        assertThat(event.value()).isEqualTo(0.0f);
    }
    
    @Test
    void processAxis_aboveDeadzone_returnsOriginalValue() {
        InputEvent event = normalizer.processAxis(DEVICE_ID, Control.LX, 0.15f);
        
        assertThat(event.value()).isEqualTo(0.15f);
    }
    
    @Test
    void processAxis_negativeValueBelowDeadzone_returnsZero() {
        InputEvent event = normalizer.processAxis(DEVICE_ID, Control.LX, -0.08f);
        
        assertThat(event.value()).isEqualTo(0.0f);
    }
    
    @Test
    void processAxis_negativeValueAboveDeadzone_returnsOriginalValue() {
        InputEvent event = normalizer.processAxis(DEVICE_ID, Control.LX, -0.20f);
        
        assertThat(event.value()).isEqualTo(-0.20f);
    }
    
    @Test
    void processAxis_exactlyAtDeadzone_returnsZero() {
        InputEvent event = normalizer.processAxis(DEVICE_ID, Control.LX, 0.12f);
        
        assertThat(event.value()).isEqualTo(0.0f);
    }
    
    // Y-axis inversion tests
    
    @Test
    void processAxis_leftYAxis_invertsValue() {
        InputEvent event = normalizer.processAxis(DEVICE_ID, Control.LY, 0.5f);
        
        assertThat(event.value()).isEqualTo(-0.5f);
    }
    
    @Test
    void processAxis_rightYAxis_invertsValue() {
        InputEvent event = normalizer.processAxis(DEVICE_ID, Control.RY, -0.3f);
        
        assertThat(event.value()).isEqualTo(0.3f);
    }
    
    @Test
    void processAxis_xAxis_doesNotInvert() {
        InputEvent event = normalizer.processAxis(DEVICE_ID, Control.LX, 0.5f);
        
        assertThat(event.value()).isEqualTo(0.5f);
    }
    
    @Test
    void processAxis_yAxisInversionDisabled_doesNotInvert() {
        Normalizer noInvert = new Normalizer(0.12f, false);
        InputEvent event = noInvert.processAxis(DEVICE_ID, Control.LY, 0.5f);
        
        assertThat(event.value()).isEqualTo(0.5f);
    }
    
    @Test
    void processAxis_yAxisBelowDeadzoneAndInverted_returnsZero() {
        InputEvent event = normalizer.processAxis(DEVICE_ID, Control.LY, 0.08f);
        
        assertThat(event.value()).isEqualTo(0.0f);
    }
    
    // Button state tracking tests
    
    @Test
    void processButton_firstPress_generatesPressEvent() {
        List<InputEvent> events = normalizer.processButton(DEVICE_ID, Control.A, true);
        
        assertThat(events).hasSize(1);
        InputEvent event = events.get(0);
        assertThat(event.control()).isEqualTo(Control.A);
        assertThat(event.kind()).isEqualTo(InputEvent.Kind.PRESS);
        assertThat(event.value()).isEqualTo(1.0f);
    }
    
    @Test
    void processButton_release_generatesReleaseEvent() {
        // First press
        normalizer.processButton(DEVICE_ID, Control.A, true);
        
        // Then release
        List<InputEvent> events = normalizer.processButton(DEVICE_ID, Control.A, false);
        
        assertThat(events).hasSize(1);
        InputEvent event = events.get(0);
        assertThat(event.kind()).isEqualTo(InputEvent.Kind.RELEASE);
        assertThat(event.value()).isEqualTo(0.0f);
    }
    
    @Test
    void processButton_sameStateRepeated_noEvents() {
        // First press
        normalizer.processButton(DEVICE_ID, Control.A, true);
        
        // Same state again
        List<InputEvent> events = normalizer.processButton(DEVICE_ID, Control.A, true);
        
        assertThat(events).isEmpty();
    }
    
    @Test
    void processButton_multipleButtons_independentStates() {
        List<InputEvent> eventsA = normalizer.processButton(DEVICE_ID, Control.A, true);
        List<InputEvent> eventsB = normalizer.processButton(DEVICE_ID, Control.B, true);
        
        assertThat(eventsA).hasSize(1);
        assertThat(eventsB).hasSize(1);
        assertThat(eventsA.get(0).control()).isEqualTo(Control.A);
        assertThat(eventsB.get(0).control()).isEqualTo(Control.B);
    }
    
    // POV/DPAD state tracking tests
    
    @Test
    void processPov_centered_noEvents() {
        List<InputEvent> events = normalizer.processPov(DEVICE_ID, -1);
        
        assertThat(events).isEmpty();
    }
    
    @Test
    void processPov_up_generatesDpadUpPress() {
        List<InputEvent> events = normalizer.processPov(DEVICE_ID, 0);
        
        assertThat(events).hasSize(1);
        InputEvent event = events.get(0);
        assertThat(event.control()).isEqualTo(Control.DPAD_UP);
        assertThat(event.kind()).isEqualTo(InputEvent.Kind.PRESS);
    }
    
    @Test
    void processPov_right_generatesDpadRightPress() {
        List<InputEvent> events = normalizer.processPov(DEVICE_ID, 90);
        
        assertThat(events).hasSize(1);
        assertThat(events.get(0).control()).isEqualTo(Control.DPAD_RIGHT);
    }
    
    @Test
    void processPov_down_generatesDpadDownPress() {
        List<InputEvent> events = normalizer.processPov(DEVICE_ID, 180);
        
        assertThat(events).hasSize(1);
        assertThat(events.get(0).control()).isEqualTo(Control.DPAD_DOWN);
    }
    
    @Test
    void processPov_left_generatesDpadLeftPress() {
        List<InputEvent> events = normalizer.processPov(DEVICE_ID, 270);
        
        assertThat(events).hasSize(1);
        assertThat(events.get(0).control()).isEqualTo(Control.DPAD_LEFT);
    }
    
    @Test
    void processPov_diagonal_generatesMultipleEvents() {
        // Up-right diagonal (45 degrees)
        List<InputEvent> events = normalizer.processPov(DEVICE_ID, 45);
        
        assertThat(events).hasSize(2);
        assertThat(events).extracting(InputEvent::control)
                .containsExactlyInAnyOrder(Control.DPAD_UP, Control.DPAD_RIGHT);
    }
    
    @Test
    void processPov_releaseAfterPress_generatesReleaseEvents() {
        // First press up
        normalizer.processPov(DEVICE_ID, 0);
        
        // Then center (release)
        List<InputEvent> events = normalizer.processPov(DEVICE_ID, -1);
        
        assertThat(events).hasSize(1);
        InputEvent event = events.get(0);
        assertThat(event.control()).isEqualTo(Control.DPAD_UP);
        assertThat(event.kind()).isEqualTo(InputEvent.Kind.RELEASE);
    }
    
    @Test
    void processPov_changeDirection_releasesOldPressesNew() {
        // First press up
        normalizer.processPov(DEVICE_ID, 0);
        
        // Then press right
        List<InputEvent> events = normalizer.processPov(DEVICE_ID, 90);
        
        assertThat(events).hasSize(2);
        // Should have release for UP and press for RIGHT
        assertThat(events).extracting(InputEvent::control)
                .containsExactlyInAnyOrder(Control.DPAD_UP, Control.DPAD_RIGHT);
        assertThat(events).extracting(InputEvent::kind)
                .containsExactlyInAnyOrder(InputEvent.Kind.RELEASE, InputEvent.Kind.PRESS);
    }
    
    @Test
    void processPov_sameDirection_noEvents() {
        // First press up
        normalizer.processPov(DEVICE_ID, 0);
        
        // Same direction again
        List<InputEvent> events = normalizer.processPov(DEVICE_ID, 0);
        
        assertThat(events).isEmpty();
    }
    
    // Edge cases and boundary tests
    
    @Test
    void processPov_boundaryAngles_correctMapping() {
        // Test boundary angles for each direction
        
        // Up: 315-45 degrees
        assertThat(normalizer.processPov(DEVICE_ID, 315).get(0).control()).isEqualTo(Control.DPAD_UP);
        normalizer.processPov(DEVICE_ID, -1); // Reset
        assertThat(normalizer.processPov(DEVICE_ID, 0).get(0).control()).isEqualTo(Control.DPAD_UP);
        normalizer.processPov(DEVICE_ID, -1); // Reset
        assertThat(normalizer.processPov(DEVICE_ID, 45)).extracting(InputEvent::control).contains(Control.DPAD_UP);
        
        // Reset state
        normalizer.processPov(DEVICE_ID, -1);
        
        // Right: 45-135 degrees  
        assertThat(normalizer.processPov(DEVICE_ID, 90).get(0).control()).isEqualTo(Control.DPAD_RIGHT);
        normalizer.processPov(DEVICE_ID, -1); // Reset
        assertThat(normalizer.processPov(DEVICE_ID, 135)).extracting(InputEvent::control).contains(Control.DPAD_RIGHT);
    }
    
    @Test
    void processAxis_timestampSet() {
        long beforeTime = System.nanoTime();
        InputEvent event = normalizer.processAxis(DEVICE_ID, Control.LX, 0.5f);
        long afterTime = System.nanoTime();
        
        assertThat(event.monoNanos()).isBetween(beforeTime, afterTime);
    }
    
    @Test
    void processButton_timestampSet() {
        long beforeTime = System.nanoTime();
        List<InputEvent> events = normalizer.processButton(DEVICE_ID, Control.A, true);
        long afterTime = System.nanoTime();
        
        assertThat(events.get(0).monoNanos()).isBetween(beforeTime, afterTime);
    }
}