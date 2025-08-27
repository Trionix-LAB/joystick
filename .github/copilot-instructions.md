# Copilot Instructions for Trionix Joystick

## Project Overview
- **Domain:** Java 23 library for single SDL gamepad input, with a generic, profile-driven action system.
- **Architecture:** Modular pipeline: SDL polling → normalization → event bus → gesture binding → action registry → action routing.
- **Extensibility:** All custom logic is implemented via the `Action` interface and registered at runtime; no core code changes required.

## Key Components & Data Flow
- `SdlPoller`: Reads controller state, publishes normalized `InputEvent`s.
- `Normalizer`: Applies deadzone, Y-inversion, tracks button/axis states.
- `EventBus`: Synchronous delivery of events to subscribers.
- `BindingResolver`: Maps gestures (button/axis) from YAML profiles to actions.
- `ActionRegistry`: Thread-safe registry for user-defined actions (string IDs).
- `ActionRouter`: Dispatches actions, isolates errors, preserves performance.

## Developer Workflows
- Build:
  - `mvn -q -DskipTests package` (skip tests)
  - `mvn -q package` (with tests)
- Run examples (no extra scripts in repo; use Maven exec):
  - No hardware: `mvn -q -Dexec.mainClass=com.trionix.joystick.example.SimpleActionExample exec:java`
  - Generic demo (SDL required): `mvn -q -Dexec.mainClass=com.trionix.joystick.example.GenericJoystickDemo exec:java`
  - ROV example (SDL required): `mvn -q -Dexec.mainClass=com.trionix.joystick.example.RealJoystickRovExample exec:java`
  - SDL-only sanity check: `mvn -q -Dexec.mainClass=com.trionix.joystick.example.SdlOnlyDemo exec:java`
- Test:
  - All: `mvn -q test`
  - Single: `mvn -q -Dtest=GenericSystemIntegrationTest test` (or `NormalizerTest`, `BindingResolverTest`, `EventBusTest`)

## Patterns & Conventions
- Actions: implement `Action`; IDs are descriptive, lowercase with underscores (e.g., `move_forward`).
- Registration: prefer `ActionRegistryBuilder` for batch adds; or `ActionRegistry.register(...)` directly. Register before loading profiles.
- YAML profiles: gesture→action mapping is validated on load (unknown actions or malformed gestures fail fast in `BindingResolver`).
- Gesture syntax:
  - Buttons: `A.press`, `B.release`, `START.press`
  - Axes/Triggers: `LY<-0.1`, `RX>0.5`, `RT>0.5` (hysteresis delta 0.02 to prevent oscillation)
- Error handling: `ActionRouter` isolates exceptions; use `ActionContext.getLogger()` (SLF4J) inside actions.
- Tests live in `src/test/java/com/trionix/joystick/` (see `NormalizerTest`, `BindingResolverTest`, `EventBusTest`, `GenericSystemIntegrationTest`).

## Integration Points
- External libs: SDL2 via `sdl2gdx` (JNI), YAML via Jackson. Logging uses SLF4J across the library.
- Profiles: place YAML in `src/main/resources/profiles/` (runtime) or `src/test/resources/profiles/` (tests).
- GameControllerDB: optional `gamecontrollerdb.txt` is auto-loaded by `SdlPoller` if present.

## Debugging & Customization
- Deadzone/Y-inversion: construct `new Normalizer(0.12f, true)` (defaults). Tune per needs where you wire the pipeline (see examples such as `GenericJoystickDemo`).
- Event subscribers: implement `EventSubscriber<InputEvent>` and `EventBus.subscribe(...)`. Delivery is synchronous; keep handlers fast.
- Profile validation: load via `ProfileLoader`; `BindingResolver` throws on unknown actions/controls or invalid gestures.

## Documentation
- See `docs/README.md` for navigation.
- Key guides: `docs/Generic-Action-System-Guide.md`, `docs/ActionRegistry-API.md`, `docs/YAML-Configuration-Guide.md`.
- Examples: `src/main/java/com/trionix/joystick/example/SimpleActionExample.java`, `GenericJoystickDemo.java`.

---
**For AI agents:**
- Always register actions before loading profiles.
- Validate YAML profile references against registered actions.
- Use `ActionContext` logger for diagnostics inside actions; avoid blocking calls and `System.out` in critical paths.
- Keep action execution fast and non-blocking; `EventBus` delivery is synchronous.
- Reference docs and tests for concrete patterns; follow existing file structure and naming.
