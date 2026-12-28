package org.example;

import java.util.List;
import java.util.Map;

public interface SingularityModule {
    // Регистрирует команды модуля в общую карту движка
    void registerCommands(Map<String, CommandHandler> registry);

    @FunctionalInterface
    interface CommandHandler {
        Object execute(List<Object> args) throws Exception;
    }
}
