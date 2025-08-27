package com.trionix.joystick.binding;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.trionix.joystick.actions.Action;
import com.trionix.joystick.actions.ActionRegistry;
import com.trionix.joystick.actions.ConsoleAction;
import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.InputEvent;
import com.trionix.joystick.profile.Binding;
import com.trionix.joystick.profile.Profile;

class BindingResolverTest {
    
    private BindingResolver resolver;
    private ActionRegistry actionRegistry;
    private Profile testProfile;
    
    // Test actions
    private Action cycleSpeedAction;
    private Action toggleArmAction;
    private Action yawPosAction;
    private Action yawStopAction;
    private Action heaveAction;
    private Action surgeAction;
    private Action swayAction;
    private Action lightsAction;
    
    @BeforeEach
    void setUp() {
        // Create action registry and register test actions
        actionRegistry = new ActionRegistry();
        
        cycleSpeedAction = new ConsoleAction("cycle_speed", "Cycling speed mode");
        toggleArmAction = new ConsoleAction("toggle_arm", "Toggling arm mode");
        yawPosAction = new ConsoleAction("rotate_right", "Setting positive yaw");
        yawStopAction = new ConsoleAction("stop_rotation", "Stopping yaw");
        heaveAction = new ConsoleAction("move_up", "Setting heave");
        surgeAction = new ConsoleAction("move_forward", "Setting surge");
        swayAction = new ConsoleAction("move_right", "Setting sway");
        lightsAction = new ConsoleAction("toggle_lights", "Cycling lights");
        
        actionRegistry.register(cycleSpeedAction);
        actionRegistry.register(toggleArmAction);
        actionRegistry.register(yawPosAction);
        actionRegistry.register(yawStopAction);
        actionRegistry.register(heaveAction);
        actionRegistry.register(surgeAction);
        actionRegistry.register(swayAction);
        actionRegistry.register(lightsAction);
        
        // Create a test profile with various gesture types
        List<Binding> bindings = List.of(
            new Binding("A.press", "cycle_speed"),
            new Binding("A.release", "toggle_arm"),
            new Binding("RB.press", "rotate_right"),
            new Binding("RB.release", "stop_rotation"),
            new Binding("LY<-0.1", "move_up"),
            new Binding("RY<-0.1", "move_forward"),
            new Binding("RX>0.1", "move_right"),
            new Binding("LT>0.5", "toggle_lights")
        );
        
        testProfile = new Profile(1, "test-profile", bindings);
        resolver = new BindingResolver(testProfile, actionRegistry);
    }
    
    @Test
    void constructor_withNullProfile_throwsException() {
        assertThatThrownBy(() -> new BindingResolver(null, actionRegistry))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Profile cannot be null");
    }
    
    @Test
    void constructor_withNullActionRegistry_throwsException() {
        assertThatThrownBy(() -> new BindingResolver(testProfile, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("ActionRegistry cannot be null");
    }
    
    @Test
    void constructor_withUnregisteredAction_throwsException() {
        List<Binding> bindings = List.of(
            new Binding("A.press", "UNREGISTERED_ACTION")
        );
        Profile profile = new Profile(1, "test", bindings);
        
        assertThatThrownBy(() -> new BindingResolver(profile, actionRegistry))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Action not registered: UNREGISTERED_ACTION");
    }
    
    @Test
    void constructor_withInvalidControl_throwsException() {
        List<Binding> bindings = List.of(
            new Binding("INVALID_CONTROL.press", "cycle_speed")
        );
        Profile profile = new Profile(1, "test", bindings);
        
        assertThatThrownBy(() -> new BindingResolver(profile, actionRegistry))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Unknown control: INVALID_CONTROL");
    }
    
    @Test
    void constructor_withInvalidGestureFormat_throwsException() {
        List<Binding> bindings = List.of(
            new Binding("A.invalid", "cycle_speed")
        );
        Profile profile = new Profile(1, "test", bindings);
        
        assertThatThrownBy(() -> new BindingResolver(profile, actionRegistry))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Invalid gesture format: A.invalid");
    }
    
    @Test
    void constructor_withNonAxisControlInAxisGesture_throwsException() {
        List<Binding> bindings = List.of(
            new Binding("A>0.5", "cycle_speed")
        );
        Profile profile = new Profile(1, "test", bindings);
        
        assertThatThrownBy(() -> new BindingResolver(profile, actionRegistry))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Control A is not an axis");
    }
    
    @Test
    void resolve_withNullEvent_returnsEmptyList() {
        List<Action> actions = resolver.resolve(null);
        assertThat(actions).isEmpty();
    }
    
    @Test
    void resolve_buttonPress_returnsMatchingAction() {
        InputEvent event = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        
        List<Action> actions = resolver.resolve(event);
        
        assertThat(actions).containsExactly(cycleSpeedAction);
    }
    
    @Test
    void resolve_buttonRelease_returnsMatchingAction() {
        InputEvent event = new InputEvent(0, Control.A, InputEvent.Kind.RELEASE, 0.0f, System.nanoTime());
        
        List<Action> actions = resolver.resolve(event);
        
        assertThat(actions).containsExactly(toggleArmAction);
    }
    
    @Test
    void resolve_buttonPressWithoutBinding_returnsEmptyList() {
        InputEvent event = new InputEvent(0, Control.B, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        
        List<Action> actions = resolver.resolve(event);
        
        assertThat(actions).isEmpty();
    }
    
    @Test
    void resolve_axisThresholdCrossingAbove_returnsMatchingAction() {
        // First event below threshold - should not trigger
        InputEvent event1 = new InputEvent(0, Control.RX, InputEvent.Kind.AXIS, 0.05f, System.nanoTime());
        List<Action> actions1 = resolver.resolve(event1);
        assertThat(actions1).isEmpty();
        
        // Second event above threshold - should trigger
        InputEvent event2 = new InputEvent(0, Control.RX, InputEvent.Kind.AXIS, 0.15f, System.nanoTime());
        List<Action> actions2 = resolver.resolve(event2);
        assertThat(actions2).containsExactly(swayAction);
        
        // Third event still above threshold - should not trigger again
        InputEvent event3 = new InputEvent(0, Control.RX, InputEvent.Kind.AXIS, 0.2f, System.nanoTime());
        List<Action> actions3 = resolver.resolve(event3);
        assertThat(actions3).isEmpty();
    }
    
    @Test
    void resolve_axisThresholdCrossingBelow_returnsMatchingAction() {
        // First event above threshold - should not trigger
        InputEvent event1 = new InputEvent(0, Control.LY, InputEvent.Kind.AXIS, 0.05f, System.nanoTime());
        List<Action> actions1 = resolver.resolve(event1);
        assertThat(actions1).isEmpty();
        
        // Second event below threshold - should trigger
        InputEvent event2 = new InputEvent(0, Control.LY, InputEvent.Kind.AXIS, -0.15f, System.nanoTime());
        List<Action> actions2 = resolver.resolve(event2);
        assertThat(actions2).containsExactly(heaveAction);
        
        // Third event still below threshold - should not trigger again
        InputEvent event3 = new InputEvent(0, Control.LY, InputEvent.Kind.AXIS, -0.2f, System.nanoTime());
        List<Action> actions3 = resolver.resolve(event3);
        assertThat(actions3).isEmpty();
    }
    
    @Test
    void resolve_axisHysteresis_preventsOscillation() {
        // Cross above threshold
        InputEvent event1 = new InputEvent(0, Control.RX, InputEvent.Kind.AXIS, 0.15f, System.nanoTime());
        List<Action> actions1 = resolver.resolve(event1);
        assertThat(actions1).containsExactly(swayAction);
        
        // Small movement back but not enough to cross hysteresis
        InputEvent event2 = new InputEvent(0, Control.RX, InputEvent.Kind.AXIS, 0.09f, System.nanoTime());
        List<Action> actions2 = resolver.resolve(event2);
        assertThat(actions2).isEmpty();
        
        // Move back above threshold - should not trigger again
        InputEvent event3 = new InputEvent(0, Control.RX, InputEvent.Kind.AXIS, 0.12f, System.nanoTime());
        List<Action> actions3 = resolver.resolve(event3);
        assertThat(actions3).isEmpty();
        
        // Cross below hysteresis threshold (0.1 - 0.02 = 0.08)
        InputEvent event4 = new InputEvent(0, Control.RX, InputEvent.Kind.AXIS, 0.07f, System.nanoTime());
        List<Action> actions4 = resolver.resolve(event4);
        assertThat(actions4).isEmpty();
        
        // Now cross above threshold again - should trigger
        InputEvent event5 = new InputEvent(0, Control.RX, InputEvent.Kind.AXIS, 0.15f, System.nanoTime());
        List<Action> actions5 = resolver.resolve(event5);
        assertThat(actions5).containsExactly(swayAction);
    }
    
    @Test
    void resolve_holdToRotateRightBehavior_worksCorrectly() {
        // Press RB - should start positive yaw rotation
        InputEvent pressEvent = new InputEvent(0, Control.RB, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        List<Action> pressActions = resolver.resolve(pressEvent);
        assertThat(pressActions).containsExactly(yawPosAction);
        
        // Release RB - should stop rotation
        InputEvent releaseEvent = new InputEvent(0, Control.RB, InputEvent.Kind.RELEASE, 0.0f, System.nanoTime());
        List<Action> releaseActions = resolver.resolve(releaseEvent);
        assertThat(releaseActions).containsExactly(yawStopAction);
    }
    
    @Test
    void resolve_holdToRotateLeftBehavior_worksCorrectly() {
        // Register additional action for this test
        Action yawNegAction = new ConsoleAction("rotate_left", "Setting negative yaw");
        actionRegistry.register(yawNegAction);
        
        // Create profile with LB bindings
        List<Binding> bindings = List.of(
            new Binding("LB.press", "rotate_left"),
            new Binding("LB.release", "stop_rotation")
        );
        Profile profile = new Profile(1, "lb-test", bindings);
        BindingResolver lbResolver = new BindingResolver(profile, actionRegistry);
        
        // Press LB - should start negative yaw rotation
        InputEvent pressEvent = new InputEvent(0, Control.LB, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        List<Action> pressActions = lbResolver.resolve(pressEvent);
        assertThat(pressActions).containsExactly(yawNegAction);
        
        // Release LB - should stop rotation
        InputEvent releaseEvent = new InputEvent(0, Control.LB, InputEvent.Kind.RELEASE, 0.0f, System.nanoTime());
        List<Action> releaseActions = lbResolver.resolve(releaseEvent);
        assertThat(releaseActions).containsExactly(yawStopAction);
    }
    
    @Test
    void resolve_holdToRotateStateTransitions_workCorrectly() {
        // Register additional action for this test
        Action yawNegAction = new ConsoleAction("rotate_left", "Setting negative yaw");
        actionRegistry.register(yawNegAction);
        
        // Create profile with both RB and LB bindings
        List<Binding> bindings = List.of(
            new Binding("RB.press", "rotate_right"),
            new Binding("RB.release", "stop_rotation"),
            new Binding("LB.press", "rotate_left"),
            new Binding("LB.release", "stop_rotation")
        );
        Profile profile = new Profile(1, "yaw-test", bindings);
        BindingResolver yawResolver = new BindingResolver(profile, actionRegistry);
        
        // Test sequence: RB press → RB release → LB press → LB release
        
        // 1. Press RB - start positive rotation
        InputEvent rbPress = new InputEvent(0, Control.RB, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        List<Action> rbPressActions = yawResolver.resolve(rbPress);
        assertThat(rbPressActions).containsExactly(yawPosAction);
        
        // 2. Release RB - stop rotation
        InputEvent rbRelease = new InputEvent(0, Control.RB, InputEvent.Kind.RELEASE, 0.0f, System.nanoTime());
        List<Action> rbReleaseActions = yawResolver.resolve(rbRelease);
        assertThat(rbReleaseActions).containsExactly(yawStopAction);
        
        // 3. Press LB - start negative rotation
        InputEvent lbPress = new InputEvent(0, Control.LB, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        List<Action> lbPressActions = yawResolver.resolve(lbPress);
        assertThat(lbPressActions).containsExactly(yawNegAction);
        
        // 4. Release LB - stop rotation
        InputEvent lbRelease = new InputEvent(0, Control.LB, InputEvent.Kind.RELEASE, 0.0f, System.nanoTime());
        List<Action> lbReleaseActions = yawResolver.resolve(lbRelease);
        assertThat(lbReleaseActions).containsExactly(yawStopAction);
    }
    
    @Test
    void resolve_simultaneousHoldToRotateButtons_workIndependently() {
        // Register additional action for this test
        Action yawNegAction = new ConsoleAction("rotate_left", "Setting negative yaw");
        actionRegistry.register(yawNegAction);
        
        // Create profile with both RB and LB bindings
        List<Binding> bindings = List.of(
            new Binding("RB.press", "rotate_right"),
            new Binding("RB.release", "stop_rotation"),
            new Binding("LB.press", "rotate_left"),
            new Binding("LB.release", "stop_rotation")
        );
        Profile profile = new Profile(1, "simultaneous-test", bindings);
        BindingResolver simultaneousResolver = new BindingResolver(profile, actionRegistry);
        
        // Press both buttons simultaneously (edge case)
        InputEvent rbPress = new InputEvent(0, Control.RB, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        InputEvent lbPress = new InputEvent(0, Control.LB, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        
        List<Action> rbActions = simultaneousResolver.resolve(rbPress);
        List<Action> lbActions = simultaneousResolver.resolve(lbPress);
        
        // Each button should trigger its own action independently
        assertThat(rbActions).containsExactly(yawPosAction);
        assertThat(lbActions).containsExactly(yawNegAction);
        
        // Release both buttons
        InputEvent rbRelease = new InputEvent(0, Control.RB, InputEvent.Kind.RELEASE, 0.0f, System.nanoTime());
        InputEvent lbRelease = new InputEvent(0, Control.LB, InputEvent.Kind.RELEASE, 0.0f, System.nanoTime());
        
        List<Action> rbReleaseActions = simultaneousResolver.resolve(rbRelease);
        List<Action> lbReleaseActions = simultaneousResolver.resolve(lbRelease);
        
        // Both should trigger stop action
        assertThat(rbReleaseActions).containsExactly(yawStopAction);
        assertThat(lbReleaseActions).containsExactly(yawStopAction);
    }
    
    @Test
    void resolve_multipleAxisThresholds_canTriggerSimultaneously() {
        // Register additional action for this test
    Action depthTrimAction = new ConsoleAction("hold_depth", "Enabling depth trim");
        actionRegistry.register(depthTrimAction);
        
        // Create profile with multiple thresholds for same axis
        List<Binding> bindings = List.of(
            new Binding("LY<-0.1", "move_up"),
            new Binding("LY<-0.5", "hold_depth")
        );
        Profile profile = new Profile(1, "multi-threshold", bindings);
        BindingResolver multiResolver = new BindingResolver(profile, actionRegistry);
        
        // Cross both thresholds at once
        InputEvent event = new InputEvent(0, Control.LY, InputEvent.Kind.AXIS, -0.6f, System.nanoTime());
        List<Action> actions = multiResolver.resolve(event);
        
        assertThat(actions).containsExactlyInAnyOrder(heaveAction, depthTrimAction);
    }
    
    @Test
    void getConfiguredGestures_returnsAllGestures() {
        var gestures = resolver.getConfiguredGestures();
        
        assertThat(gestures).containsExactlyInAnyOrder(
            "A.press", "A.release", "RB.press", "RB.release",
            "LY<-0.1", "RY<-0.1", "RX>0.1", "LT>0.5"
        );
    }
    
    @Test
    void getActionForGesture_returnsCorrectAction() {
        assertThat(resolver.getActionForGesture("A.press")).isEqualTo(cycleSpeedAction);
        assertThat(resolver.getActionForGesture("RB.release")).isEqualTo(yawStopAction);
        assertThat(resolver.getActionForGesture("LY<-0.1")).isEqualTo(heaveAction);
        assertThat(resolver.getActionForGesture("nonexistent")).isNull();
    }
    
    @Test
    void getActionIdForGesture_returnsCorrectActionId() {
        assertThat(resolver.getActionIdForGesture("A.press")).isEqualTo("cycle_speed");
        assertThat(resolver.getActionIdForGesture("RB.release")).isEqualTo("stop_rotation");
        assertThat(resolver.getActionIdForGesture("LY<-0.1")).isEqualTo("move_up");
        assertThat(resolver.getActionIdForGesture("nonexistent")).isNull();
    }
    
    @Test
    void resolve_triggerAxisThresholds_workCorrectly() {
        // Test LT trigger axis (should work like other axes)
        InputEvent event1 = new InputEvent(0, Control.LT, InputEvent.Kind.AXIS, 0.3f, System.nanoTime());
        List<Action> actions1 = resolver.resolve(event1);
        assertThat(actions1).isEmpty();
        
        InputEvent event2 = new InputEvent(0, Control.LT, InputEvent.Kind.AXIS, 0.6f, System.nanoTime());
        List<Action> actions2 = resolver.resolve(event2);
        assertThat(actions2).containsExactly(lightsAction);
    }
    
    @Test
    void resolve_negativeThresholds_workCorrectly() {
        // Register additional action for this test
        Action cameraTiltAction = new ConsoleAction("camera_up", "Tilting camera up");
        actionRegistry.register(cameraTiltAction);
        
        // Test negative threshold values
        List<Binding> bindings = List.of(
            new Binding("LY>-0.5", "camera_up")
        );
        Profile profile = new Profile(1, "negative-threshold", bindings);
        BindingResolver negativeResolver = new BindingResolver(profile, actionRegistry);
        
        // Start below threshold
        InputEvent event1 = new InputEvent(0, Control.LY, InputEvent.Kind.AXIS, -0.8f, System.nanoTime());
        List<Action> actions1 = negativeResolver.resolve(event1);
        assertThat(actions1).isEmpty();
        
        // Cross above threshold
        InputEvent event2 = new InputEvent(0, Control.LY, InputEvent.Kind.AXIS, -0.3f, System.nanoTime());
        List<Action> actions2 = negativeResolver.resolve(event2);
        assertThat(actions2).containsExactly(cameraTiltAction);
    }
    
    @Test
    void resolve_actionUnregisteredAfterBinding_returnsEmptyList() {
        // Create a binding and then unregister the action
        InputEvent event = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
        
        // First resolve should work
        List<Action> actions1 = resolver.resolve(event);
        assertThat(actions1).containsExactly(cycleSpeedAction);
        
        // Unregister the action
        actionRegistry.unregister("cycle_speed");
        
        // Second resolve should return empty list
        List<Action> actions2 = resolver.resolve(event);
        assertThat(actions2).isEmpty();
    }
}