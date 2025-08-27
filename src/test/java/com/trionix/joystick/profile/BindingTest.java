package com.trionix.joystick.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;

class BindingTest {
    
    @Test
    void shouldCreateBindingWithValidData() {
        // When
        Binding binding = new Binding("A.press", "take_screenshot");
        
        // Then
        assertThat(binding.gesture()).isEqualTo("A.press");
        assertThat(binding.action()).isEqualTo("take_screenshot");
    }
    
    @Test
    void shouldThrowExceptionForNullGesture() {
        // When & Then
        assertThatThrownBy(() -> new Binding(null, "take_screenshot"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Gesture cannot be null or empty");
    }
    
    @Test
    void shouldThrowExceptionForEmptyGesture() {
        // When & Then
        assertThatThrownBy(() -> new Binding("", "take_screenshot"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Gesture cannot be null or empty");
    }
    
    @Test
    void shouldThrowExceptionForWhitespaceOnlyGesture() {
        // When & Then
        assertThatThrownBy(() -> new Binding("   ", "take_screenshot"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Gesture cannot be null or empty");
    }
    
    @Test
    void shouldThrowExceptionForNullAction() {
        // When & Then
        assertThatThrownBy(() -> new Binding("A.press", null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Action cannot be null or empty");
    }
    
    @Test
    void shouldThrowExceptionForEmptyAction() {
        // When & Then
        assertThatThrownBy(() -> new Binding("A.press", ""))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Action cannot be null or empty");
    }
    
    @Test
    void shouldThrowExceptionForWhitespaceOnlyAction() {
        // When & Then
        assertThatThrownBy(() -> new Binding("A.press", "   "))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Action cannot be null or empty");
    }
}