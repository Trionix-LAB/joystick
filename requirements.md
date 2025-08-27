
# ТЗ для AI-кодинг-агента: «Мини-ввод на sdl2gdx (без LibGDX), один контроллер»

## 0) Цель

Сделать небольшой модуль и демо, который:

1. Инициализирует SDL контроллеры и опрашивает **один** геймпад.
2. Нормализует ввод в нашу модель (`InputEvent`, `Control`).
3. По YAML-профилю сопоставляет «жест» → `ActionId` и вызывает `Action.invoke(ctx)`.
4. Жесты только двух типов: `press/release` для кнопок/DPAD и `axis > / < threshold` для стиков/триггеров.

> Основания: sdl2gdx предоставляет три слоя, включая «чистую» обёртку **SDL** (`org.libsdl`) и работу в приложениях **без LibGDX**; LibGDX Controllers имеют оси в диапазоне `[-1..1]` и отдельное событие **POV** (DPAD). ([electronstudio.github.io][1], [GitHub][2], [javadoc.io][3])

---

## 1) Технологии и зависимости (Maven)

* Java 23.
* **sdl2gdx** через **JitPack** (в Central нет; JitPack — стандартный способ тянуть артефакты с GitHub):

---

## 2) Архитектура (минимум)

```
SdlPoller (org.libsdl.*) ──▶ Normalizer(deadzone, invertY)
                         └─▶ EventBus (в памяти)
BindingResolver (press/release, axis-threshold) ─▶ ActionRouter(ActionId → Action)
Profile(YAML) ──▶ ProfileLoader/Validator
```

* **SDL слой**: используем API `org.libsdl.SDL` / `org.libsdl.SDL_GameController` (чистая обёртка без LibGDX). sdl2gdx позволяет это официально. ([electronstudio.github.io][1])
* **Диапазоны/POV**: оси читаются `[-1..1]`; DPAD читается через POV (аналог `povMoved` в Controllers API). ([javadoc.io][3])
* **Маппинги контроллеров**: загрузить `gamecontrollerdb.txt` (SDL GameController DB). ([GitHub][5])

---

## 3) Интерфейсы и модель данных

```java
// Нормализованное событие
public record InputEvent(int deviceId, Control control, Kind kind, float value, long monoNanos) {
  public enum Kind { PRESS, RELEASE, AXIS }
}

public enum Control {
  A,B,X,Y, LB,RB, LT,RT, BACK,START, GUIDE, L3,R3,
  DPAD_UP,DPAD_DOWN,DPAD_LEFT,DPAD_RIGHT,
  LX,LY,RX,RY
}

public enum ActionId {
  DRIVE_SET_HEAVE, DRIVE_SET_SURGE, DRIVE_SET_SWAY,
  DRIVE_SET_YAW_POS, DRIVE_SET_YAW_NEG, DRIVE_SET_YAW_STOP,
  HOLD_DEPTH_TRIM_ON, HOLD_HEADING_ON, UI_CYCLE_SPEED_MODE, UI_TOGGLE_ARM_MODE,
  LIGHTS_CYCLE_INTENSITY, CAMERA_SNAPSHOT,
  CAMERA_TILT_UP_CONT, CAMERA_TILT_DOWN_CONT,
  GRIP_OPEN, GRIP_CLOSE
}

public interface Action { ActionId id(); void invoke(ActionContext ctx); }
```

---

## 4) YAML-профиль (минимальная схема)

* Поддержать синтаксис:

    * Кнопки/DPAD: `BTN.press` / `BTN.release` (генерятся из опроса `getButton` и POV-переходов).
    * Оси/триггеры: `AXIS>0.20`, `AXIS< -0.10` (порог с гистерезисом необязателен).
* Пример, покрывающий «поворот пока удерживаю», оси движения и кнопки:

```yaml
schemaVersion: 1
name: rov-default-min
bindings:
  # оси (учтите, что Y обычно "вверх" = отриц.)
  - gesture: "LY< -0.10"        # всплытие/погружение
    action:  "DRIVE_SET_HEAVE"
  - gesture: "RY< -0.10"        # движение вперёд/назад
    action:  "DRIVE_SET_SURGE"
  - gesture: "RX> 0.10"         # лагом
    action:  "DRIVE_SET_SWAY"

  # поворот корпуса (hold)
  - gesture: "RB.press"         # задать +ω
    action:  "DRIVE_SET_YAW_POS"
  - gesture: "RB.release"       # сброс ω=0
    action:  "DRIVE_SET_YAW_STOP"
  - gesture: "LB.press"         # задать −ω
    action:  "DRIVE_SET_YAW_NEG"
  - gesture: "LB.release"       # сброс ω=0
    action:  "DRIVE_SET_YAW_STOP"

  # режимы/сервис
  - gesture: "Y.press"          # режим манипулятора
    action:  "UI_TOGGLE_ARM_MODE"
  - gesture: "START.press"      # скорость 1/2/3
    action:  "UI_CYCLE_SPEED_MODE"
  - gesture: "A.press"          # удержание глубины/дифферента
    action:  "HOLD_DEPTH_TRIM_ON"
  - gesture: "BACK.press"       # удержание курса
    action:  "HOLD_HEADING_ON"
  - gesture: "X.press"          # прожекторы: цикл
    action:  "LIGHTS_CYCLE_INTENSITY"
  - gesture: "B.press"          # фото
    action:  "CAMERA_SNAPSHOT"

  # D-Pad (POV)
  - gesture: "DPAD_UP.press"
    action:  "CAMERA_TILT_UP_CONT"
  - gesture: "DPAD_DOWN.press"
    action:  "CAMERA_TILT_DOWN_CONT"
```

---

## 5) Реализация (пошагово)

### 5.1 SdlPoller (один контроллер)

* Инициализировать SDL подсистему контроллеров и подгрузить базу маппингов:

  ```java
  SDL.SDL_Init(SDL.SDL_INIT_GAMECONTROLLER);
  SDL_GameController.addMappingsFromFile("gamecontrollerdb.txt");
  var pad = SDL_GameController.GameControllerOpen(0); // первый
  ```

  (Официальные строки для загрузки базы — из SDL GameController DB.) ([GitHub][5])
* В цикле `poll` (каждые 10–20 мс):

    * `SDL.SDL_GameControllerUpdate();`
    * прочитать состояние осей `getAxis(...)` (в т.ч. LT/RT — **оси**), кнопок `getButton(...)`, POV → DPAD (сгенерировать PRESS/RELEASE на фронтах).
    * Нормализовать: deadzone по осям (дефолт 0.12), инвертировать `LY/RY` (вверх = отрицательно).
* Транслировать в `InputEvent` и публиковать в локальную шину.

> Подтверждения по API слоям и классам sdl2gdx (есть `org.libsdl`, `SDL2ControllerManager/SDL2Controller` также доступны, но мы берём «чистый SDL»): см. overview и пакетный список. ([electronstudio.github.io][1])
> Диапазон осей и наличие POV-события подтверждены в документации Controllers API, на которой базируется поведение: `value ∈ [-1,1]`, есть `povMoved`. ([javadoc.io][3])

### 5.2 BindingResolver

* Разобрать `gesture`:

    * `BTN.press` → при `PRESS` вызвать `ActionId`.
    * `BTN.release` → при `RELEASE` вызвать `ActionId`.
    * `AXIS>(thr)` / `AXIS<(thr)` → при пересечении порога вызвать действие и передать `value` (после deadzone/инверсии).
* Для `DRIVE_SET_YAW_*`:

    * `RB.press` → отправить `+ω`, `RB.release` → `0`.
    * `LB.press` → `−ω`, `LB.release` → `0`.

### 5.3 ActionRouter

* Реестр `ActionId → Action`. В демо — заглушки, печатающие команду.
* Для осевых действий (`*_SET_*`) пробрасывать амплитуду `value` из `InputEvent`.

---

## 6) Тесты

* **Принцип**: покрываем тестами только то, что прямо используется в текущем инкременте. Никаких целей по проценту покрытия, никаких «запасных» тестов. Когда функционал расширится — допишем тесты вместе с кодом. Это соответствует YAGNI и итеративной стратегии «tracer bullet» (быстрый каркас под реальные условия). ([martinfowler.com][1], [Built In][2])
* **Что тестируем сейчас**:

    * Парсер YAML-профиля и базовую валидацию (жест распознан, `ActionId` существует).
    * Маршрутизацию кнопок `press/release` и осевых порогов (`AXIS >/< threshold`) с deadzone.
    * Поведение «поворот пока удерживаю» (`RB/LB.press → YAW±`, `RB/LB.release → YAW_STOP`) — как единичные кейсы.
* **Что не требуем**: property-based, нагрузочных/долгих интеграционных тестов, целей по покрытию, «пирамидальной» полноты — пока это избыточно. (При масштабировании можно постепенно расширить портфель тестов, начиная с юнит-уровня.) ([martinfowler.com][3])

---

## 7) Definition of Done (приёмка)

* `mvn -q -DskipTests=false test` зелёный.
* Демо (CLI) запускается, открывает контроллер `0`, печатает события кнопок и осей; реагирует на профиль выше:

    * LY/RY/RX управляют `DRIVE_SET_HEAVE/SURGE/SWAY`.
    * RB/LB держат поворот; отпускание — стоп.
    * DPAD/кнопки вызывают соответствующие действия.
* Поддерживается загрузка `gamecontrollerdb.txt` из рядом лежащего файла (или ресурсов). ([GitHub][5])

---

## 8) Что не делаем в этой версии (осознанно)

* Нет многоконтроллерности.
* Нет хотплага.
* Нет «Learn this control».
* Нет сложных жестов (`doubleTap/hold/chord`) — только `press/release` и `axis-threshold`.

---

## 9) Полезные ссылки (подтверждения)

* **sdl2gdx — 3 слоя API, можно без LibGDX; overview & README**. ([electronstudio.github.io][1], [GitHub][2])
* **JitPack** — как подключить GitHub-артефакт в Maven. ([docs.jitpack.io][4])
* **LibGDX Controllers API** — `axis ∈ [-1,1]`, `povMoved` (DPAD). ([javadoc.io][3])
* **SDL GameController DB** — где взять `gamecontrollerdb.txt` и как грузить. ([GitHub][5])

---

### Как запустить локально (мини-гайд)

1. Положите `gamecontrollerdb.txt` рядом с JAR/классами и подключите загрузку `SDL_GameControllerAddMappingsFromFile(...)`. ([GitHub][5])
2. Соберите и запустите `DemoMain` — в консоли увидите эхо-события и срабатывание Actions.

Если нужно, сразу сгенерирую каркас Maven-проекта с `SdlPoller`, `ProfileLoader`, `BindingResolver` и тестами — скажите, и я выдам готовые файлы.

[1]: https://electronstudio.github.io/sdl2gdx/overview-summary.html?utm_source=chatgpt.com "Overview (sdl2gdx API)"
[2]: https://github.com/electronstudio/sdl2gdx?utm_source=chatgpt.com "electronstudio/sdl2gdx: Java wrapper for SDL and LibGDX ..."
[3]: https://javadoc.io/static/com.badlogicgames.gdx/gdx-controllers/1.9.4/com/badlogic/gdx/controllers/ControllerAdapter.html "ControllerAdapter (libGDX Controllers 1.9.4 API)"
[4]: https://docs.jitpack.io/?utm_source=chatgpt.com ":: Documentation for JitPack.io"
[5]: https://github.com/mdqinc/SDL_GameControllerDB?utm_source=chatgpt.com "mdqinc/SDL_GameControllerDB: A community sourced ..."
