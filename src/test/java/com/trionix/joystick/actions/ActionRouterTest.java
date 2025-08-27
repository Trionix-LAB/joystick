package com.trionix.joystick.actions;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.InputEvent;

class ActionRouterTest {
    
    private ActionRouter router;
    private ActionRegistry registry;
    private InputEvent testEvent;
    private ActionContext testContext;
    
    // Test action that tracks invocations
    private static class TestAction implements Action {
        private final String actionId;
        private boolean wasInvoked = false;
        private ActionContext lastContext = null;
        private boolean shouldThrow = false;
        
        public TestAction(String actionId) {
            this.actionId = actionId;
        }
        
        @Override
        public String getId() {
            return actionId;
        }
        
        @Override
        public void invoke(ActionContext ctx) {
            wasInvoked = true;
            lastContext = ctx;
            if (shouldThrow) {
                throw new RuntimeException("Test exception");
            }
        }
        
        public boolean wasInvoked() {
            return wasInvoked;
        }
        
        public ActionContext getLastContext() {
            return lastContext;
        }
        
        public void setShouldThrow(boolean shouldThrow) {
            this.shouldThrow = shouldThrow;
        }
        
        public void reset() {
            wasInvoked = false;
            lastContext = null;
            shouldThrow = false;
        }
    }
    
    @BeforeEach
    void setUp() {
        registry = new ActionRegistry();
        router = new ActionRouter(registry);
        testEvent = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
    testContext = new ActionContext(testEvent, Map.of(), LoggerFactory.getLogger("test"), registry);
    }
    
    @Test
    void constructor_withEmptyRegistry_createsRouter() {
        ActionRegistry emptyRegistry = new ActionRegistry();
        ActionRouter emptyRouter = new ActionRouter(emptyRegistry);
        
        assertThat(emptyRouter.getActionRegistry()).isSameAs(emptyRegistry);
        assertThat(emptyRouter.getActionRegistry().getRegisteredActions()).isEmpty();
    }
    
    @Test
    void constructor_withRegistryContainingActions_createsRouter() {
        ActionRegistry registryWithActions = new ActionRegistry();
        Action testAction = new ConsoleAction("test_action", "Test message");
        registryWithActions.register(testAction);
        
        ActionRouter routerWithActions = new ActionRouter(registryWithActions);
        
        assertThat(routerWithActions.getActionRegistry()).isSameAs(registryWithActions);
        assertThat(routerWithActions.getActionRegistry().getRegisteredActions()).containsExactly("test_action");
    }
    
    @Test
    void constructor_withNullRegistry_throwsException() {
        assertThatThrownBy(() -> new ActionRouter(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("ActionRegistry cannot be null");
    }
    
    @Test
    void route_withValidActions_executesAllActions() {
        TestAction action1 = new TestAction("action1");
        TestAction action2 = new TestAction("action2");
        List<Action> actions = List.of(action1, action2);
        
        router.route(actions, testContext);
        
        assertThat(action1.wasInvoked()).isTrue();
        assertThat(action1.getLastContext()).isSameAs(testContext);
        assertThat(action2.wasInvoked()).isTrue();
        assertThat(action2.getLastContext()).isSameAs(testContext);
    }
    
    @Test
    void route_withNullActionList_logsWarningAndReturns() {
        // Should not throw exception, just log warning
        router.route(null, testContext);
        // Test passes if no exception is thrown
    }
    
    @Test
    void route_withNullContext_logsWarningAndReturns() {
        TestAction testAction = new TestAction("test_action");
        List<Action> actions = List.of(testAction);
        
        router.route(actions, null);
        
        assertThat(testAction.wasInvoked()).isFalse();
    }
    
    @Test
    void route_withNullActionInList_skipsNullAction() {
    TestAction validAction = new TestAction("valid_action");
    List<Action> actions = new java.util.ArrayList<>();
    actions.add(validAction);
    actions.add(null);
        
        router.route(actions, testContext);
        
        assertThat(validAction.wasInvoked()).isTrue();
        // Test passes if no exception is thrown for null action
    }
    
    @Test
    void route_withActionThatThrowsException_isolatesErrorAndContinues() {
        TestAction throwingAction = new TestAction("throwing_action");
        TestAction normalAction = new TestAction("normal_action");
        throwingAction.setShouldThrow(true);
        List<Action> actions = List.of(throwingAction, normalAction);
        
        router.route(actions, testContext);
        
        // Both actions should be invoked despite the exception
        assertThat(throwingAction.wasInvoked()).isTrue();
        assertThat(normalAction.wasInvoked()).isTrue();
    }
    
    @Test
    void routeAction_withValidAction_executesAction() {
        TestAction testAction = new TestAction("test_action");
        
        router.routeAction(testAction, testContext);
        
        assertThat(testAction.wasInvoked()).isTrue();
        assertThat(testAction.getLastContext()).isSameAs(testContext);
    }
    
    @Test
    void routeAction_withNullAction_logsWarningAndReturns() {
        // Should not throw exception, just log warning
        router.routeAction(null, testContext);
        // Test passes if no exception is thrown
    }
    
    @Test
    void routeAction_withNullContext_logsWarningAndReturns() {
        TestAction testAction = new TestAction("test_action");
        
        router.routeAction(testAction, null);
        
        assertThat(testAction.wasInvoked()).isFalse();
    }
    
    @Test
    void routeAction_withActionThatThrowsException_isolatesErrorAndContinues() {
        TestAction testAction = new TestAction("test_action");
        testAction.setShouldThrow(true);
        
        router.routeAction(testAction, testContext);
        
        // Action should be invoked despite the exception
        assertThat(testAction.wasInvoked()).isTrue();
    }
    
    @Test
    void getActionRegistry_returnsCorrectRegistry() {
        assertThat(router.getActionRegistry()).isSameAs(registry);
    }
    
    @Test
    void integrationTest_routeMultipleActionsFromRegistry() {
        // Register actions in the registry
        TestAction action1 = new TestAction("move_forward");
        TestAction action2 = new TestAction("turn_left");
        registry.register(action1);
        registry.register(action2);
        
        // Create list of actions to route
        List<Action> actions = List.of(action1, action2);
        
        // Route the actions
        router.route(actions, testContext);
        
        // Verify both actions were executed
        assertThat(action1.wasInvoked()).isTrue();
        assertThat(action1.getLastContext()).isSameAs(testContext);
        assertThat(action2.wasInvoked()).isTrue();
        assertThat(action2.getLastContext()).isSameAs(testContext);
    }
    
    @Test
    void integrationTest_routeEmptyActionList() {
        List<Action> emptyActions = List.of();
        
        // Should not throw exception
        router.route(emptyActions, testContext);
        // Test passes if no exception is thrown
    }
    
    @Test
    void integrationTest_routeMixedValidAndInvalidActions() {
    TestAction validAction = new TestAction("valid_action");
    TestAction throwingAction = new TestAction("throwing_action");
        throwingAction.setShouldThrow(true);
        
    List<Action> actions = new java.util.ArrayList<>();
    actions.add(validAction);
    actions.add(throwingAction);
    actions.add(null);
        
        router.route(actions, testContext);
        
        // Valid action should execute successfully
        assertThat(validAction.wasInvoked()).isTrue();
        // Throwing action should execute but throw exception (isolated)
        assertThat(throwingAction.wasInvoked()).isTrue();
        // Null action should be skipped without error
    }
}