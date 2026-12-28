package org.example;

import java.awt.Toolkit;
import java.io.File;
import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.net.InetAddress;
import java.util.Map;

public class HardwareModule implements SingularityModule {

    @Override
    public void registerCommands(Map<String, CommandHandler> registry) {
        // Реальное количество потоков/ядер процессора
        registry.put("ЖелезоЯдра", args -> (long) Runtime.getRuntime().availableProcessors());

        // Загрузка процессора (в процентах, если поддерживается ОС)
        registry.put("ЖелезоНагрузкаЦП", args -> {
            OperatingSystemMXBean os = ManagementFactory.getOperatingSystemMXBean();
            double load = os.getSystemLoadAverage();
            return load < 0 ? 0L : Math.round(load * 100.0);
        });

        // Свободная оперативная память JVM (в мегабайтах)
        registry.put("ЖелезоСвободноОЗУ", args -> Runtime.getRuntime().freeMemory() / (1024 * 1024));

        // Вся выделенная оперативная память (в мегабайтах)
        registry.put("ЖелезоВсегоОЗУ", args -> Runtime.getRuntime().totalMemory() / (1024 * 1024));

        // Свободное место на основном диске (в гигабайтах)
        registry.put("ЖелезоСвободноДиск", args -> new File(".").getFreeSpace() / (1024 * 1024 * 1024));

        // Полный объём основного диска (в гигабайтах)
        registry.put("ЖелезоВсегоДиск", args -> new File(".").getTotalSpace() / (1024 * 1024 * 1024));

        // Имя компьютера и архитектура процессора
        registry.put("ЖелезоИнфо", args -> {
            String osName = System.getProperty("os.name");
            String arch = System.getProperty("os.arch");
            String host = "Unknown";
            try {
                host = InetAddress.getLocalHost().getHostName();
            } catch (Exception ignored) {}
            return "Узел: " + host + " | ОС: " + osName + " (" + arch + ") | Ядер: " + Runtime.getRuntime().availableProcessors();
        });

        // Аппаратный системный сигнал (бип)
        registry.put("ЖелезоСигнал", args -> {
            Toolkit.getDefaultToolkit().beep();
            return 1L;
        });

        // Диагностический отчёт по всему железу сразу
        registry.put("ЖелезоОтчёт", args -> {
            long cores = Runtime.getRuntime().availableProcessors();
            long freeRam = Runtime.getRuntime().freeMemory() / (1024 * 1024);
            long totalRam = Runtime.getRuntime().totalMemory() / (1024 * 1024);
            long freeDisk = new File(".").getFreeSpace() / (1024 * 1024 * 1024);
            long totalDisk = new File(".").getTotalSpace() / (1024 * 1024 * 1024);
            String report = "[HARDWARE BRIDGE] Ядер ЦП: " + cores +
                    " | ОЗУ: " + freeRam + "/" + totalRam + " МБ" +
                    " | Диск: " + freeDisk + "/" + totalDisk + " ГБ";
            System.out.println(report);
            return report;
        });
    }
}
