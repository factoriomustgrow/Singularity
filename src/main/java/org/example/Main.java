package org.example;

import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws Exception {
        String target = (args.length > 0) ? args[0] : "main.sing";
        Path filePath = Path.of(target).toAbsolutePath();

        if (!Files.exists(filePath)) {
            System.err.println("[Ошибка] Файл не найден по пути: " + filePath);
            return;
        }

        System.out.println("[Singularity Loader] Запуск файла: " + filePath);

        do {
            SingularitySystem.shouldBounce = false;
            SingularitySystem.resetMemory();
            String singCode = Files.readString(filePath);

            try {
                SingularityTranspiler.execute(singCode);
            } catch (SingularitySystem.BounceSignal ignored) {
            }
        } while (SingularitySystem.shouldBounce);
    }
}
