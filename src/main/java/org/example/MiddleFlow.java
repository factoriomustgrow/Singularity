package org.example;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Semaphore;

public class MiddleFlow {

    // По умолчанию берём половину ядер процессора («среднепоточность»)
    private static int maxThreads = Math.max(1, Runtime.getRuntime().availableProcessors() / 2);
    private static Semaphore limiter = new Semaphore(maxThreads);
    private static final List<Thread> activeFlows = new CopyOnWriteArrayList<>();

    // Установка точного количества ядер из кода Singularity: Cores(4) / Ядра(4)
    public static void setCores(int count) {
        int totalCores = Runtime.getRuntime().availableProcessors();
        maxThreads = Math.max(1, Math.min(count, totalCores));
        limiter = new Semaphore(maxThreads);
        System.out.println("[MiddleFlow] Выделено ядер: " + maxThreads + " из " + totalCores);
    }

    // Запуск фоновой задачи (орбиты) в лёгком виртуальном потоке
    public static void runParallel(Runnable task) {
        Thread vThread = Thread.startVirtualThread(() -> {
            try {
                limiter.acquire();
                task.run();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                limiter.release();
            }
        });
        activeFlows.add(vThread);
    }

    // Ожидание завершения всех фоновых потоков перед BigRip
    public static void awaitAll() {
        for (Thread t : activeFlows) {
            try {
                t.join();
            } catch (InterruptedException ignored) {}
        }
        activeFlows.clear();
    }

    public static int getFlowLimit() {
        return maxThreads;
    }
}
