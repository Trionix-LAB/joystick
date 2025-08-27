package com.trionix.joystick.input;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.libsdl.SDL;
import org.libsdl.SDL_GameController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.EventBus;
import com.trionix.joystick.events.InputEvent;

/**
 * SDL-based controller polling system that initializes SDL, manages controller connections,
 * and continuously polls for input events. Integrates with Normalizer to convert raw SDL
 * input into standardized InputEvents published via EventBus.
 */
public class SdlPoller {
    private static final int POLL_INTERVAL_MS = 15; // 15ms = ~67Hz polling rate
    private static final int DEVICE_ID = 0; // Single controller support
    private static final Logger logger = LoggerFactory.getLogger(SdlPoller.class);
    
    private final EventBus eventBus;
    private final Normalizer normalizer;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean initialized = new AtomicBoolean(false);
    
    private SDL_GameController controller;
    private Thread pollingThread;
    
    /**
     * Creates an SdlPoller with the specified EventBus and Normalizer.
     * 
     * @param eventBus the event bus to publish InputEvents to
     * @param normalizer the normalizer to process raw SDL input
     */
    public SdlPoller(EventBus eventBus, Normalizer normalizer) {
        if (eventBus == null) {
            throw new IllegalArgumentException("EventBus cannot be null");
        }
        if (normalizer == null) {
            throw new IllegalArgumentException("Normalizer cannot be null");
        }
        
        this.eventBus = eventBus;
        this.normalizer = normalizer;
    }
    
    /**
     * Initializes SDL controller subsystem and opens the first available controller.
     * Loads gamecontrollerdb.txt if present for controller mappings.
     * 
     * @throws IllegalStateException if SDL initialization fails or no controller found
     */
    public void initialize() {
    // Mark as initialized; SDL init will happen in the polling thread.
    initialized.set(true);
    logger.info("SDL initialization will occur in polling thread");
    }
    
    /**
     * Starts the continuous polling loop in a separate thread.
     * Must call initialize() first.
     * 
     * @throws IllegalStateException if not initialized or already running
     */
    public void startPolling() {
        if (!initialized.get()) {
            throw new IllegalStateException("Must call initialize() before starting polling");
        }
        if (running.get()) {
            throw new IllegalStateException("Polling is already running");
        }
        
        running.set(true);
        pollingThread = new Thread(this::pollingLoop, "SDL-Poller");
        pollingThread.setDaemon(true);
        pollingThread.start();
        
    logger.info("SDL polling started");
    }
    
    /**
     * Stops the polling loop and waits for the thread to finish.
     */
    public void stopPolling() {
        if (!running.get()) {
            return;
        }
        
        running.set(false);
        
        if (pollingThread != null) {
            try {
                pollingThread.join(1000); // Wait up to 1 second
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
    logger.info("SDL polling stopped");
    }
    
    /**
     * Shuts down SDL and releases all resources.
     * Automatically stops polling if running.
     */
    public void shutdown() {
        stopPolling();
        // SDL cleanup now happens in the polling thread
    initialized.set(false);
    logger.info("SDL shutdown complete");
    }
    
    /**
     * Main polling loop that runs in a separate thread.
     * Continuously polls SDL for controller input and publishes normalized events.
     * SDL initialization also happens here to ensure thread safety.
     */
    private void pollingLoop() {
        try {
            // Initialize SDL in the polling thread
            initializeSdlInPollingThread();
            
            while (running.get()) {
                try {
                    // Update SDL controller state
                    SDL.SDL_GameControllerUpdate();
                    
                    // Poll all controller inputs and generate events
                    pollControllerInput();
                    
                    // Sleep for the polling interval
                    Thread.sleep(POLL_INTERVAL_MS);
                    
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    logger.error("Error in polling loop", e);
                    // Continue polling despite errors
                }
            }
        } finally {
            // Clean up SDL in the same thread
            cleanupSdlInPollingThread();
        }
    }
    
    /**
     * Initialize SDL and controller in the polling thread for thread safety.
     */
    private void initializeSdlInPollingThread() {
    logger.info("🔧 Initializing SDL in polling thread...");
        
        // Initialize SDL controller subsystem
        int rc = SDL.SDL_Init(SDL.SDL_INIT_GAMECONTROLLER);
        if (rc != 0) {
            throw new IllegalStateException("SDL_Init failed: " + SDL.SDL_GetError());
        }
        
        // Load controller mappings if available
        try {
            SDL_GameController.addMappingsFromFile("gamecontrollerdb.txt");
            logger.info("✓ Controller mappings loaded");
        } catch (Exception e) {
            logger.warn("Could not load gamecontrollerdb.txt", e);
        }
        
        // Check how many controllers are available
    int numControllers = SDL.SDL_NumJoysticks();
    logger.info("Number of joysticks detected: {}", numControllers);
        
        // Open first available controller
        controller = SDL_GameController.GameControllerOpen(DEVICE_ID);
        if (controller == null) {
            SDL.SDL_Quit();
            throw new IllegalStateException("No controller detected at index " + DEVICE_ID);
        }
        
    logger.info("✓ SDL controller initialized successfully in polling thread");
        
        // Test a few buttons immediately after initialization
        SDL.SDL_GameControllerUpdate();
        if (logger.isDebugEnabled()) {
            logger.debug("Testing buttons after initialization:");
            logger.debug("  A button: {}", controller.getButton(SDL.SDL_CONTROLLER_BUTTON_A));
            logger.debug("  B button: {}", controller.getButton(SDL.SDL_CONTROLLER_BUTTON_B));
            logger.debug("  GUIDE button: {}", controller.getButton(SDL.SDL_CONTROLLER_BUTTON_GUIDE));
        }
    }
    
    /**
     * Clean up SDL resources in the polling thread.
     */
    private void cleanupSdlInPollingThread() {
    logger.info("🔧 Cleaning up SDL in polling thread...");
        
        if (controller != null) {
            controller = null;
        }
        
        SDL.SDL_Quit();
    logger.info("✓ SDL cleanup complete");
    }
    
    /**
     * Polls all controller inputs and publishes normalized events via EventBus.
     */
    private void pollControllerInput() {
        // Poll face buttons
        pollButton(Control.A, SDL.SDL_CONTROLLER_BUTTON_A);
        pollButton(Control.B, SDL.SDL_CONTROLLER_BUTTON_B);
        pollButton(Control.X, SDL.SDL_CONTROLLER_BUTTON_X);
        pollButton(Control.Y, SDL.SDL_CONTROLLER_BUTTON_Y);
        
        // Poll shoulder buttons
        pollButton(Control.LB, SDL.SDL_CONTROLLER_BUTTON_LEFTSHOULDER);
        pollButton(Control.RB, SDL.SDL_CONTROLLER_BUTTON_RIGHTSHOULDER);
        
        // Poll system buttons
        pollButton(Control.BACK, SDL.SDL_CONTROLLER_BUTTON_BACK);
        pollButton(Control.START, SDL.SDL_CONTROLLER_BUTTON_START);
        pollButton(Control.GUIDE, SDL.SDL_CONTROLLER_BUTTON_GUIDE);
        
        // Poll stick clicks
        pollButton(Control.L3, SDL.SDL_CONTROLLER_BUTTON_LEFTSTICK);
        pollButton(Control.R3, SDL.SDL_CONTROLLER_BUTTON_RIGHTSTICK);
        
        // Poll DPAD buttons
        pollButton(Control.DPAD_UP, SDL.SDL_CONTROLLER_BUTTON_DPAD_UP);
        pollButton(Control.DPAD_DOWN, SDL.SDL_CONTROLLER_BUTTON_DPAD_DOWN);
        pollButton(Control.DPAD_LEFT, SDL.SDL_CONTROLLER_BUTTON_DPAD_LEFT);
        pollButton(Control.DPAD_RIGHT, SDL.SDL_CONTROLLER_BUTTON_DPAD_RIGHT);
        
        // Poll analog axes
        pollAxis(Control.LX, SDL.SDL_CONTROLLER_AXIS_LEFTX);
        pollAxis(Control.LY, SDL.SDL_CONTROLLER_AXIS_LEFTY);
        pollAxis(Control.RX, SDL.SDL_CONTROLLER_AXIS_RIGHTX);
        pollAxis(Control.RY, SDL.SDL_CONTROLLER_AXIS_RIGHTY);
        
        // Poll triggers as axes
        pollAxis(Control.LT, SDL.SDL_CONTROLLER_AXIS_TRIGGERLEFT);
        pollAxis(Control.RT, SDL.SDL_CONTROLLER_AXIS_TRIGGERRIGHT);
    }
    
    /**
     * Polls a button and publishes any state change events.
     */
    private void pollButton(Control control, int sdlButton) {
        boolean pressed = controller.getButton(sdlButton);
        List<InputEvent> events = normalizer.processButton(DEVICE_ID, control, pressed);
        
        for (InputEvent event : events) {
            eventBus.publish(event);
        }
    }
    
    /**
     * Polls an axis and publishes the normalized event.
     */
    private void pollAxis(Control control, int sdlAxis) {
        float rawValue = controller.getAxis(sdlAxis);
        InputEvent event = normalizer.processAxis(DEVICE_ID, control, rawValue);
        
        if (event != null) {
            eventBus.publish(event);
        }
    }
    
    /**
     * Checks if the poller is currently running.
     */
    public boolean isRunning() {
        return running.get();
    }
    
    /**
     * Checks if SDL and controller are initialized.
     */
    public boolean isInitialized() {
    return initialized.get();
    }
}