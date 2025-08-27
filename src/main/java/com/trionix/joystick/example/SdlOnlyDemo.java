package com.trionix.joystick.example;

import org.libsdl.SDL;
import org.libsdl.SDL_GameController;

public class SdlOnlyDemo {
    public static void main(String[] args) throws Exception {
        // Инициализация подсистемы контроллеров
        int rc = SDL.SDL_Init(SDL.SDL_INIT_GAMECONTROLLER);
        if (rc != 0)
            throw new IllegalStateException("SDL_Init failed: " + SDL.SDL_GetError());

        // (Необязательно) Подтянуть базу маппингов SDL
        SDL_GameController.addMappingsFromFile("gamecontrollerdb.txt"); // см. ссылку ниже

        // Открываем первый контроллер
        SDL_GameController pad = SDL_GameController.GameControllerOpen(0);
        if (pad == null)
            throw new IllegalStateException("No controller detected");

        while (!Thread.currentThread().isInterrupted()) {
            SDL.SDL_GameControllerUpdate(); // опрос событий SDL

            // Читаем оси и кнопки
            float lx = pad.getAxis(SDL.SDL_CONTROLLER_AXIS_LEFTX); // оси/триггеры
            float ly = pad.getAxis(SDL.SDL_CONTROLLER_AXIS_LEFTY);
            boolean a = pad.getButton(SDL.SDL_CONTROLLER_BUTTON_A); // кнопка A

            System.out.printf("Left stick: (%.2f, %.2f), A: %s%n", lx, ly, a ? "pressed" : "released");

            // ...здесь отправляете команды роботу, применяете deadzone/инверсию и т.п.
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

    }
}
