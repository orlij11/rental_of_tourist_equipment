package ru.vsu.cs.ui;

import ru.vsu.cs.exception.AppException;
import ru.vsu.cs.ui.command.Command;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class ConsoleUI {
    private final ConsoleHelper console;
    private final Map<String, Command> commands = new LinkedHashMap<>();
    private boolean running;

    public ConsoleUI(ConsoleHelper console) {
        this.console = console;
        register(new Command("help", "Показать список команд", this::showHelp));
        register(new Command("exit", "Завершить работу", () -> running = false));
    }

    public void register(Command command) {
        String key = normalize(command.name());

        if (key.isEmpty()) {
            throw new IllegalArgumentException("Имя команды не должно быть пустым");
        }

        if (commands.putIfAbsent(key, command) != null) {
            throw new IllegalArgumentException("Команда уже зарегистрирована: " + key);
        }
    }

    public void run() {
        running = true;
        console.printLine("Учёт туристического снаряжения");
        showHelp();

        while (running) {
            try {
                String name = normalize(console.readString("Команда: "));

                if (name.isEmpty()) {
                    continue;
                }

                Command command = commands.get(name);
                if (command == null) {
                    console.printLine("Неизвестная команда. Введите help.");
                    continue;
                }

                command.execute();
            } catch (AppException e) {
                console.printLine("Ошибка: " + e.getMessage());
            } catch (ConsoleHelper.EndOfInputException e) {
                running = false;
            }
        }

        console.printLine("Работа завершена.");
    }

    private void showHelp() {
        console.printLine("Доступные команды:");
        commands.forEach((name, command) ->
                console.printLine("  " + name + " | " + command.description()));
    }

    private String normalize(String name) {
        return name.strip().toLowerCase(Locale.ROOT);
    }
}
