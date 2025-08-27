package com.trionix.joystick.events;

/**
 * Enumeration of all supported controller inputs including buttons, axes, and DPAD.
 * Maps to standard gamepad controls as defined by SDL GameController API.
 */
public enum Control {
    // Face buttons (right side of controller)
    A,
    B, 
    X,
    Y,
    
    // Shoulder buttons and triggers
    LB,  // Left bumper
    RB,  // Right bumper
    LT,  // Left trigger
    RT,  // Right trigger
    
    // System/menu buttons
    BACK,   // Back/Select button
    START,  // Start/Menu button
    GUIDE,  // Guide/Home button
    
    // Analog stick clicks
    L3,  // Left stick click
    R3,  // Right stick click
    
    // D-Pad (directional pad)
    DPAD_UP,
    DPAD_DOWN,
    DPAD_LEFT,
    DPAD_RIGHT,
    
    // Analog stick axes
    LX,  // Left stick X-axis
    LY,  // Left stick Y-axis
    RX,  // Right stick X-axis
    RY   // Right stick Y-axis
}