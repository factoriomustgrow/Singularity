package org.example;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.HashMap;
import java.util.Map;

public class ModuleLoader {
    public static final Map<String, SingularityModule.CommandHandler> COMMANDS = new HashMap<>();

    public static void autoDiscover(String packageName, File pluginsDir) {
        try {
            // 1. Автопоиск всех встроенных модулей в пакете org.example.modules
            String path = packageName.replace('.', '/');
            URL resource = Thread.currentThread().getContextClassLoader().getResource(path);
            if (resource != null) {
                File dir = new File(resource.toURI());
                for (File file : dir.listFiles()) {
                    if (file.getName().endsWith(".class") && !file.getName().contains("$")) {
                        String className = packageName + "." + file.getName().replace(".class", "");
                        loadModuleClass(Class.forName(className));
                    }
                }
            }

            // 2. Автопоиск внешних модулей из папки plugins/ (можно закидывать готовые .jar без пересборки!)
            if (pluginsDir.exists() && pluginsDir.isDirectory()) {
                for (File jar : pluginsDir.listFiles((d, name) -> name.endsWith(".jar"))) {
                    URLClassLoader loader = new URLClassLoader(new URL[]{jar.toURI().toURL()});
                    // Читаем имя главного класса модуля из манифеста или конфига
                }
            }
        } catch (Exception e) {
            System.out.println("[ModuleLoader] Ошибка автопоиска модулей: " + e.getMessage());
        }
    }

    private static void loadModuleClass(Class<?> clazz) throws Exception {
        if (SingularityModule.class.isAssignableFrom(clazz) && !clazz.isInterface()) {
            SingularityModule module = (SingularityModule) clazz.getDeclaredConstructor().newInstance();
            module.registerCommands(COMMANDS);
        }
    }
}
