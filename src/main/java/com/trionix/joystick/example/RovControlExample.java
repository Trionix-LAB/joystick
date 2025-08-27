package com.trionix.joystick.example;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.LoggerFactory;

import com.trionix.joystick.actions.Action;
import com.trionix.joystick.actions.ActionContext;
import com.trionix.joystick.actions.ActionRegistry;
import com.trionix.joystick.actions.ActionRegistryBuilder;
import com.trionix.joystick.actions.ActionRouter;
import com.trionix.joystick.actions.ConsoleAction;
import com.trionix.joystick.actions.LambdaAction;
import com.trionix.joystick.binding.BindingResolver;
import com.trionix.joystick.events.Control;
import com.trionix.joystick.events.InputEvent;
import com.trionix.joystick.profile.Profile;
import com.trionix.joystick.profile.ProfileLoader;

/**
 * Пример реализации маппинга джойстика для управления ROV (подводным роботом).
 * Демонстрирует полный набор функций управления движением, камерой, освещением и манипулятором.
 */
public class RovControlExample {

    public static void main(String[] args) throws Exception {
        System.out.println("=== ROV Control Mapping Example ===\n");

        // Создаем действия для управления ROV
        System.out.println("1. Создание действий для управления ROV...");
        ActionRegistry registry = createRovActions();

        // Загружаем профиль маппинга
        System.out.println("2. Загрузка профиля маппинга джойстика...");
        Profile profile = loadRovProfile();

        // Настраиваем систему привязок
        System.out.println("3. Настройка системы привязок...");
        BindingResolver resolver = new BindingResolver(profile, registry);
        ActionRouter router = new ActionRouter(registry);

        // Симулируем различные события джойстика
        System.out.println("4. Симуляция событий джойстика...\n");
        simulateRovControl(resolver, router, registry);

        System.out.println("\n=== Пример завершен ===");
    }

    private static ActionRegistry createRovActions() {
        AtomicInteger speedMode = new AtomicInteger(1); // Режим скорости 1-3
        AtomicBoolean manipulatorMode = new AtomicBoolean(false); // false = схват, true = вращение
        AtomicInteger lightIntensity = new AtomicInteger(0); // 0-3 (выкл, слабо, средне, сильно)
        AtomicBoolean depthHold = new AtomicBoolean(false);
        AtomicBoolean headingHold = new AtomicBoolean(false);

        ActionRegistry registry = new ActionRegistryBuilder()
                // === Движение ===
                .add(new LambdaAction("heave_control", ctx -> {
                    float value = ctx.getInputEvent().value();
                    if (Math.abs(value) > 0.1f) {
                        String direction = value < 0 ? "ВСПЛЫТИЕ" : "ПОГРУЖЕНИЕ";
                        System.out.printf("🔄 %s: интенсивность %.2f\n", direction, Math.abs(value));
                    }
                }))
                
                .add(new LambdaAction("surge_control", ctx -> {
                    float value = ctx.getInputEvent().value();
                    if (Math.abs(value) > 0.1f) {
                        String direction = value < 0 ? "ВПЕРЕД" : "НАЗАД";
                        System.out.printf("➡️ Движение %s: интенсивность %.2f\n", direction, Math.abs(value));
                    }
                }))
                
                .add(new LambdaAction("sway_control", ctx -> {
                    float value = ctx.getInputEvent().value();
                    if (Math.abs(value) > 0.1f) {
                        String direction = value > 0 ? "ПРАВЫЙ БОРТ" : "ЛЕВЫЙ БОРТ";
                        System.out.printf("↔️ Движение %s: интенсивность %.2f\n", direction, Math.abs(value));
                    }
                }))

                // === Поворот ===
                .add(new ConsoleAction("yaw_right_start", "🔄 Начало поворота ВПРАВО"))
                .add(new ConsoleAction("yaw_right_stop", "⏹️ Остановка поворота вправо"))
                .add(new ConsoleAction("yaw_left_start", "🔄 Начало поворота ВЛЕВО"))
                .add(new ConsoleAction("yaw_left_stop", "⏹️ Остановка поворота влево"))

                // === Дифферент ===
                .add(new ConsoleAction("trim_left", "⬅️ Дифферент ВЛЕВО"))
                .add(new ConsoleAction("trim_right", "➡️ Дифферент ВПРАВО"))

                // === Камера ===
                .add(new ConsoleAction("camera_up", "📹 Камера ВВЕРХ"))
                .add(new ConsoleAction("camera_down", "📹 Камера ВНИЗ"))
                .add(new ConsoleAction("take_photo", "📸 ФОТО сделано!"))

                // === Режимы ===
                .add(new LambdaAction("toggle_manipulator_mode", ctx -> {
                    manipulatorMode.set(!manipulatorMode.get());
                    String mode = manipulatorMode.get() ? "ВРАЩЕНИЕ СХВАТА" : "СХВАТ";
                    System.out.println("🔧 Режим манипулятора: " + mode);
                }))

                .add(new LambdaAction("cycle_speed_mode", ctx -> {
                    int newSpeed = (speedMode.get() % 3) + 1;
                    speedMode.set(newSpeed);
                    System.out.println("⚡ Режим скорости: " + newSpeed);
                }))

                .add(new LambdaAction("toggle_depth_hold", ctx -> {
                    depthHold.set(!depthHold.get());
                    String status = depthHold.get() ? "ВКЛЮЧЕНО" : "ВЫКЛЮЧЕНО";
                    System.out.println("📏 Удержание глубины и дифферента: " + status);
                }))

                .add(new LambdaAction("toggle_heading_hold", ctx -> {
                    headingHold.set(!headingHold.get());
                    String status = headingHold.get() ? "ВКЛЮЧЕНО" : "ВЫКЛЮЧЕНО";
                    System.out.println("🧭 Удержание курса: " + status);
                }))

                // === Освещение ===
                .add(new LambdaAction("cycle_lights", ctx -> {
                    lightIntensity.set((lightIntensity.get() + 1) % 4);
                    String[] levels = {"ВЫКЛЮЧЕНО", "СЛАБО", "СРЕДНЕ", "СИЛЬНО"};
                    System.out.println("💡 Прожекторы: " + levels[lightIntensity.get()]);
                }))

                // === Манипулятор ===
                .add(new LambdaAction("manipulator_left", ctx -> {
                    String action = manipulatorMode.get() ? "Поворот схвата ВЛЕВО" : "ОТКРЫТЬ схват";
                    System.out.println("🤖 " + action);
                }))

                .add(new LambdaAction("manipulator_right", ctx -> {
                    String action = manipulatorMode.get() ? "Поворот схвата ВПРАВО" : "ЗАКРЫТЬ схват";
                    System.out.println("🤖 " + action);
                }))

                // === Система ===
                .add(new ConsoleAction("joystick_toggle", "🎮 Переключение состояния джойстика"))

                .build();

        System.out.println("   ✓ Зарегистрировано " + registry.getRegisteredActions().size() + " действий ROV");
        return registry;
    } 
   private static Profile loadRovProfile() throws Exception {
        String yamlContent = """
                schemaVersion: 1
                name: "ROV Control Profile"
                bindings:
                  # === Движение ===
                  # Left Stick Y - Всплытие/погружение
                  - gesture: "LY<-0.1"
                    action: "heave_control"
                  - gesture: "LY>0.1"
                    action: "heave_control"
                    
                  # Right Stick Y - Движение вперед/назад
                  - gesture: "RY<-0.1"
                    action: "surge_control"
                  - gesture: "RY>0.1"
                    action: "surge_control"
                    
                  # Right Stick X - Движение лагом (левый/правый борт)
                  - gesture: "RX<-0.1"
                    action: "sway_control"
                  - gesture: "RX>0.1"
                    action: "sway_control"

                  # === Поворот ===
                  # RB - Поворот вправо
                  - gesture: "RB.press"
                    action: "yaw_right_start"
                  - gesture: "RB.release"
                    action: "yaw_right_stop"
                    
                  # LB - Поворот влево
                  - gesture: "LB.press"
                    action: "yaw_left_start"
                  - gesture: "LB.release"
                    action: "yaw_left_stop"

                  # === Дифферент ===
                  # D-Pad Left/Right - Изменение дифферента
                  - gesture: "DPAD_LEFT.press"
                    action: "trim_left"
                  - gesture: "DPAD_RIGHT.press"
                    action: "trim_right"

                  # === Камера ===
                  # D-Pad Up/Down - Поворот камеры
                  - gesture: "DPAD_UP.press"
                    action: "camera_up"
                  - gesture: "DPAD_DOWN.press"
                    action: "camera_down"

                  # === Основные кнопки ===
                  # Y - Режим манипулятора
                  - gesture: "Y.press"
                    action: "toggle_manipulator_mode"
                    
                  # Start - Режим скорости
                  - gesture: "START.press"
                    action: "cycle_speed_mode"
                    
                  # A - Удержание глубины и дифферента
                  - gesture: "A.press"
                    action: "toggle_depth_hold"
                    
                  # Back - Удержание курса
                  - gesture: "BACK.press"
                    action: "toggle_heading_hold"
                    
                  # X - Прожекторы
                  - gesture: "X.press"
                    action: "cycle_lights"
                    
                  # B - Фото
                  - gesture: "B.press"
                    action: "take_photo"

                  # === Триггеры - Манипулятор ===
                  # LT - Схват открыть / поворот влево
                  - gesture: "LT>0.3"
                    action: "manipulator_left"
                    
                  # RT - Схват закрыть / поворот вправо
                  - gesture: "RT>0.3"
                    action: "manipulator_right"

                  # === Система ===
                  # Guide - Включение/выключение джойстика
                  - gesture: "GUIDE.press"
                    action: "joystick_toggle"
                """;

        ProfileLoader loader = new ProfileLoader();
        ByteArrayInputStream inputStream = new ByteArrayInputStream(yamlContent.getBytes(StandardCharsets.UTF_8));
        Profile profile = loader.loadFromStream(inputStream);
        System.out.println("   ✓ Загружен профиль: " + profile.name());
        return profile;
    }

    private static void simulateRovControl(BindingResolver resolver, ActionRouter router, ActionRegistry registry) {
        System.out.println("=== Демонстрация управления ROV ===\n");

        // Создаем различные события для демонстрации
        InputEvent[] events = {
                // Движение
                new InputEvent(0, Control.LY, InputEvent.Kind.AXIS, -0.8f, System.nanoTime()), // Всплытие
                new InputEvent(0, Control.RY, InputEvent.Kind.AXIS, -0.6f, System.nanoTime()), // Вперед
                new InputEvent(0, Control.RX, InputEvent.Kind.AXIS, 0.5f, System.nanoTime()),  // Правый борт
                
                // Поворот
                new InputEvent(0, Control.RB, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()),   // Начало поворота вправо
                new InputEvent(0, Control.RB, InputEvent.Kind.RELEASE, 0.0f, System.nanoTime()), // Остановка поворота
                
                // Камера
                new InputEvent(0, Control.DPAD_UP, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()),   // Камера вверх
                new InputEvent(0, Control.DPAD_DOWN, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()), // Камера вниз
                
                // Режимы
                new InputEvent(0, Control.Y, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()),     // Режим манипулятора
                new InputEvent(0, Control.START, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()), // Режим скорости
                new InputEvent(0, Control.A, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()),     // Удержание глубины
                
                // Освещение и фото
                new InputEvent(0, Control.X, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()), // Прожекторы
                new InputEvent(0, Control.X, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()), // Прожекторы (еще раз)
                new InputEvent(0, Control.B, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()), // Фото
                
                // Манипулятор
                new InputEvent(0, Control.LT, InputEvent.Kind.AXIS, 0.8f, System.nanoTime()), // Левый триггер
                new InputEvent(0, Control.RT, InputEvent.Kind.AXIS, 0.9f, System.nanoTime()), // Правый триггер
                
                // Дифферент
                new InputEvent(0, Control.DPAD_LEFT, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()),  // Дифферент влево
                new InputEvent(0, Control.DPAD_RIGHT, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()), // Дифферент вправо
                
                // Система
                new InputEvent(0, Control.GUIDE, InputEvent.Kind.PRESS, 1.0f, System.nanoTime()), // Джойстик
        };

        for (InputEvent event : events) {
            String eventDescription = formatEventDescription(event);
            System.out.println("🎮 " + eventDescription);

            // Разрешаем событие в действия
            List<Action> actions = resolver.resolve(event);

            if (!actions.isEmpty()) {
                // Создаем контекст действия
                ActionContext context = new ActionContext(
                        event,
                        java.util.Map.of(),
                        LoggerFactory.getLogger("RovControl"),
                        registry);

                // Выполняем действия
                router.route(actions, context);
            } else {
                System.out.println("   (нет привязанных действий)");
            }

            System.out.println();
            
            // Небольшая пауза для читаемости
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private static String formatEventDescription(InputEvent event) {
        String controlName = getControlDisplayName(event.control());
        
        switch (event.kind()) {
            case PRESS:
                return controlName + " НАЖАТА";
            case RELEASE:
                return controlName + " ОТПУЩЕНА";
            case AXIS:
                String direction = "";
                if (event.control().name().contains("Y")) {
                    direction = event.value() < 0 ? " (вверх)" : " (вниз)";
                } else if (event.control().name().contains("X")) {
                    direction = event.value() < 0 ? " (влево)" : " (вправо)";
                } else if (event.control().name().contains("T")) {
                    direction = " (нажатие " + String.format("%.0f%%", event.value() * 100) + ")";
                }
                return controlName + " = " + String.format("%.2f", event.value()) + direction;
            default:
                return controlName + " " + event.kind();
        }
    }

    private static String getControlDisplayName(Control control) {
        return switch (control) {
            case LY -> "Левый стик Y";
            case LX -> "Левый стик X";
            case RY -> "Правый стик Y";
            case RX -> "Правый стик X";
            case LT -> "Левый триггер";
            case RT -> "Правый триггер";
            case LB -> "Левый бампер";
            case RB -> "Правый бампер";
            case A -> "Кнопка A";
            case B -> "Кнопка B";
            case X -> "Кнопка X";
            case Y -> "Кнопка Y";
            case START -> "Кнопка Start";
            case BACK -> "Кнопка Back";
            case GUIDE -> "Кнопка Guide";
            case DPAD_UP -> "D-Pad Вверх";
            case DPAD_DOWN -> "D-Pad Вниз";
            case DPAD_LEFT -> "D-Pad Влево";
            case DPAD_RIGHT -> "D-Pad Вправо";
            default -> control.name();
        };
    }
}