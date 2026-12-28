package org.example;

import org.example.SingularityModule;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class StringToolsModule implements SingularityModule {

    @Override
    public void registerCommands(Map<String, CommandHandler> registry) {
        // Разбить текст на список строк
        registry.put("РазбитьСтроки", args -> {
            String text = String.valueOf(args.get(0));
            return Arrays.asList(text.split("\\r?\\n"));
        });

        // Количество элементов в списке строк
        registry.put("ЧислоСтрок", args -> {
            if (args.get(0) instanceof List<?> list) {
                return (long) list.size();
            }
            return 0L;
        });

        // Получить строку по индексу (с 1, как принято в Singularity!)
        registry.put("ВзятьСтроку", args -> {
            if (args.get(0) instanceof List<?> list) {
                int idx = ((Number) args.get(1)).intValue();
                if (idx < 1 || idx > list.size()) return "";
                return list.get(idx - 1);
            }
            return "";
        });

        // Убрать пробелы по краям
        registry.put("Обрезать", args -> String.valueOf(args.get(0)).trim());

        // Проверка начала строки (возвращает 1 или 0)
        registry.put("НачинаетсяС", args -> {
            String s = String.valueOf(args.get(0));
            String prefix = String.valueOf(args.get(1));
            return s.startsWith(prefix) ? 1L : 0L;
        });

        // Проверка наличия подстроки (возвращает 1 или 0)
        registry.put("СодержитТекст", args -> {
            String s = String.valueOf(args.get(0));
            String sub = String.valueOf(args.get(1));
            return s.contains(sub) ? 1L : 0L;
        });

        // Замена текста
        registry.put("ЗаменитьТекст", args -> {
            String s = String.valueOf(args.get(0));
            String target = String.valueOf(args.get(1));
            String replacement = String.valueOf(args.get(2));
            return s.replace(target, replacement);
        });

        // Длина текста
        registry.put("ДлинаТекста", args -> (long) String.valueOf(args.get(0)).length());

        // Поиск позиции подстроки
        registry.put("ИндексТекста", args -> (long) String.valueOf(args.get(0)).indexOf(String.valueOf(args.get(1))));

        // Взять кусок строки (от start до end)
        registry.put("Подстрока", args -> {
            String s = String.valueOf(args.get(0));
            int start = ((Number) args.get(1)).intValue();
            if (args.size() >= 3) {
                int end = ((Number) args.get(2)).intValue();
                return s.substring(Math.max(0, start), Math.min(s.length(), end));
            }
            return s.substring(Math.max(0, Math.min(s.length(), start)));
        });
    }
}
