# Trionix Joystick

A compact Java 23 library for single SDL‑compatible gamepad input: polls via sdl2gdx (no LibGDX), normalizes axes, publishes InputEvents, and maps YAML gestures to your actions.

## Installation

- Minimum requirements: Java 23+, Maven 3.9+ (or Gradle 8+). On Windows, VC++ runtime may be required; sdl2gdx pulls native libraries automatically.
- Build and install locally:

```powershell
mvn -q -DskipTests install
```

- Use in your project:
  - Maven (after local install):
    ```xml
    <dependency>
      <groupId>com.trionix</groupId>
      <artifactId>trionix-joystick</artifactId>
      <version>1.0-SNAPSHOT</version>
    </dependency>
    ```
  - Gradle (after local install):
    ```groovy
    dependencies {
      implementation 'com.trionix:trionix-joystick:1.0-SNAPSHOT'
    }
    ```

## 5‑minute example

Minimal working sample without a physical gamepad: register actions, load YAML, resolve two events, and execute actions.

```java
import com.trionix.joystick.actions.*;
import com.trionix.joystick.binding.BindingResolver;
import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.InputEvent;
import com.trionix.joystick.profile.Profile;
import com.trionix.joystick.profile.ProfileLoader;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

// 1) Register actions
ActionRegistry registry = new ActionRegistryBuilder()
    .add(new ConsoleAction("say_hello", "Hello World!"))
    .add(new LambdaAction("increment", ctx -> System.out.println("Counter++")))
    .build();

// 2) Load profile from YAML
String yaml = """
schemaVersion: 1
name: Quickstart
bindings:
  - gesture: "A.press"
    action: "say_hello"
  - gesture: "B.press"
    action: "increment"
""";
Profile profile = new ProfileLoader().loadFromStream(
    new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8))
);

// 3) Prepare resolver and router
BindingResolver resolver = new BindingResolver(profile, registry);
ActionRouter router = new ActionRouter(registry);

// 4) Simulate input events (A and B pressed)
InputEvent a = new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
InputEvent b = new InputEvent(0, Control.B, InputEvent.Kind.PRESS, 1.0f, System.nanoTime());
for (InputEvent ev : new InputEvent[]{a, b}) {
  List<Action> actions = resolver.resolve(ev);
  router.route(actions, new ActionContext(ev, java.util.Map.of(),
      org.slf4j.LoggerFactory.getLogger("Quickstart"), registry));
}
```

Expected output (console):
- for A.press → "Hello World!"
- for B.press → "Counter++"

## What’s next

- Quickstart and navigation: `docs/README.md`
- Step‑by‑step guide (Generic Action System): `docs/Generic-Action-System-Guide.md`
- API and best practices (ActionRegistry): `docs/ActionRegistry-API.md`
- YAML configuration (gestures, schema): `docs/YAML-Configuration-Guide.md`
- Action types and examples: `docs/Action-Types-Examples.md`
- Minimal runnable example in code: `src/main/java/com/trionix/joystick/example/SimpleActionExample.java`

## Compatibility and platforms

- Java: 23 (records, switch expressions)
- Build: Maven 3.9+; Gradle 8+ can consume the artifact
- OS: Windows / macOS / Linux (developed on Windows 11)
- SDL layer: sdl2gdx 1.0.5 (JNI to SDL2 GameController API)
- Serialization: Jackson 2.17.x (databind/yaml/jsr310)
- Logging: SLF4J 2.0.x; application chooses backend (Logback, Log4j2, etc.)
- Jakarta: not used
- 64‑bit JDK and compatible SDL natives required on your platform

Note: This README is intentionally brief and avoids duplication; full documentation is in `docs/`.