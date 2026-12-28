package org.example;

import org.example.SingularityModule;
import java.util.Map;

public class TextModule implements SingularityModule {
    @Override
    public void registerCommands(Map<String, CommandHandler> registry) {
        // Приводит текст к нижнему регистру и убирает точки, запятые, !, ? и лишние пробелы
        registry.put("Нормализовать", args -> {
            String raw = String.valueOf(args.get(0));
            return raw.toLowerCase()
                    .replaceAll("[.,!?;:\"'()\\-]", "")
                    .trim();
        });
        registry.put("Normalize", registry.get("Нормализовать"));

        // Проверяет, есть ли нужное слово внутри длинной фразы (возвращает 1 или 0)
        registry.put("Содержит", args -> {
            String fullText = String.valueOf(args.get(0)).toLowerCase();
            String word = String.valueOf(args.get(1)).toLowerCase();
            return fullText.contains(word) ? 1 : 0;
        });
        registry.put("Contains", registry.get("Содержит"));
    }
}
