package com.trionix.joystick.events;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for Control enum completeness and expected values.
 */
class ControlTest {

    @Test
    void shouldHaveAllFaceButtons() {
        // Verify face buttons exist
        assertThat(Control.A).isNotNull();
        assertThat(Control.B).isNotNull();
        assertThat(Control.X).isNotNull();
        assertThat(Control.Y).isNotNull();
    }
    
    @Test
    void shouldHaveAllShoulderButtonsAndTriggers() {
        // Verify shoulder buttons and triggers exist
        assertThat(Control.LB).isNotNull();
        assertThat(Control.RB).isNotNull();
        assertThat(Control.LT).isNotNull();
        assertThat(Control.RT).isNotNull();
    }
    
    @Test
    void shouldHaveAllSystemButtons() {
        // Verify system buttons exist
        assertThat(Control.BACK).isNotNull();
        assertThat(Control.START).isNotNull();
        assertThat(Control.GUIDE).isNotNull();
    }
    
    @Test
    void shouldHaveAnalogStickClicks() {
        // Verify stick clicks exist
        assertThat(Control.L3).isNotNull();
        assertThat(Control.R3).isNotNull();
    }
    
    @Test
    void shouldHaveAllDPadDirections() {
        // Verify all DPAD directions exist
        assertThat(Control.DPAD_UP).isNotNull();
        assertThat(Control.DPAD_DOWN).isNotNull();
        assertThat(Control.DPAD_LEFT).isNotNull();
        assertThat(Control.DPAD_RIGHT).isNotNull();
    }
    
    @Test
    void shouldHaveAllAnalogAxes() {
        // Verify all analog stick axes exist
        assertThat(Control.LX).isNotNull();
        assertThat(Control.LY).isNotNull();
        assertThat(Control.RX).isNotNull();
        assertThat(Control.RY).isNotNull();
    }
    
    @Test
    void shouldHaveExpectedTotalNumberOfControls() {
        // Verify total count matches expected controller inputs
        Control[] controls = Control.values();
        
        // 4 face buttons + 4 shoulder/triggers + 3 system + 2 stick clicks + 4 dpad + 4 axes = 21
        assertThat(controls).hasSize(21);
    }
    
    @Test
    void shouldHaveUniqueControlNames() {
        // Verify all control names are unique (enum guarantees this, but good to test)
        Control[] controls = Control.values();
        String[] names = new String[controls.length];
        
        for (int i = 0; i < controls.length; i++) {
            names[i] = controls[i].name();
        }
        
        assertThat(names).doesNotHaveDuplicates();
    }
    
    @Test
    void shouldSupportControlEnumInInputEvent() {
        // Verify Control enum works with InputEvent
        InputEvent event = new InputEvent(0, Control.RB, InputEvent.Kind.PRESS, 1.0f, 12345L);
        
        assertThat(event.control()).isEqualTo(Control.RB);
    }
}