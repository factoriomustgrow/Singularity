package org.example;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class SingularitySystem {

    public static boolean shouldBounce = false;
    public static final Map<String, Object> memory = new HashMap<>();
    public static final Scanner scanner = new Scanner(System.in);

    public static void resetMemory() {
        memory.clear();
        memory.put("Norespond", false);
        memory.put("НеОтвечает", false);
        memory.put("True", true);
        memory.put("False", false);
        // Фундаментальные константы
        memory.put("C", 299792458L); // Скорость света
        memory.put("DM", null);       // Тёмная материя
        memory.put("DE", 0.68);       // Тёмная энергия
    }

    public static void bigRip() {
        System.out.println("\n[Singularity] BigRip: Программа штатно завершена.");
        System.exit(0);
    }

    public static void bigCrunch() {
        System.err.println("\n[Singularity] BigCrunch: АВАРИЙНЫЙ КОЛЛАПС!");
        System.exit(1);
    }

    public static void bigBounce() {
        System.out.println("\n[Singularity] BigBounce: Перезапуск вселенной...");
        shouldBounce = true;
        throw new BounceSignal();
    }

    public static void bigFreeze(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {}
    }

    public static long random(long min, long max) {
        return ThreadLocalRandom.current().nextLong(min, max + 1);
    }

    public static long time() {
        return System.currentTimeMillis();
    }

    public static boolean fileWrite(String path, String content) {
        try {
            Files.writeString(Path.of(path), content);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static String fileRead(String path) {
        try {
            return Files.readString(Path.of(path));
        } catch (Exception e) {
            return null;
        }
    }

    public static class BounceSignal extends RuntimeException {}
}
