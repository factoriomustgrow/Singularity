package org.example;

import java.util.Objects;

public class BaseLogic {

    private static final char QUOTE = (char) 34;

    // Вычисление логических связок: And (И), Or (Или), Not (Не) и сравнений
    public static boolean evalCondition(String cond, ExprEvaluator eval) {
        cond = cond.trim();

        if (cond.contains(" And ") || cond.contains(" И ")) {
            String[] p = cond.split("\\s+(And|И)\\s+", 2);
            return evalCondition(p[0], eval) && evalCondition(p[1], eval);
        }
        if (cond.contains(" Or ") || cond.contains(" Или ")) {
            String[] p = cond.split("\\s+(Or|Или)\\s+", 2);
            return evalCondition(p[0], eval) || evalCondition(p[1], eval);
        }
        if (cond.startsWith("Not ") || cond.startsWith("Не ")) {
            return !evalCondition(cond.replaceFirst("^(Not|Не)\\s+", ""), eval);
        }

        String[] ops = {"==", "!=", ">=", "<=", ">", "<"};
        for (String op : ops) {
            int idx = findOperatorOutsideQuotes(cond, op);
            if (idx != -1) {
                Object left = eval.evaluate(cond.substring(0, idx).trim());
                Object right = eval.evaluate(cond.substring(idx + op.length()).trim());
                return compareObjects(left, right, op);
            }
        }

        Object val = eval.evaluate(cond);
        return val instanceof Boolean b && b;
    }

    // Безопасное сравнение с защитой от пустоты DM (NullPointerException)
    public static boolean compareObjects(Object a, Object b, String op) {
        if (a == null || b == null) {
            return switch (op) {
                case "==" -> Objects.equals(a, b);
                case "!=" -> !Objects.equals(a, b);
                default -> false;
            };
        }
        if (a instanceof Number n1 && b instanceof Number n2) {
            double d1 = n1.doubleValue();
            double d2 = n2.doubleValue();
            return switch (op) {
                case "==" -> d1 == d2;
                case "!=" -> d1 != d2;
                case ">" -> d1 > d2;
                case "<" -> d1 < d2;
                case ">=" -> d1 >= d2;
                case "<=" -> d1 <= d2;
                default -> false;
            };
        }
        return switch (op) {
            case "==" -> Objects.equals(String.valueOf(a), String.valueOf(b));
            case "!=" -> !Objects.equals(String.valueOf(a), String.valueOf(b));
            default -> false;
        };
    }

    // Базовая арифметика AnyX (+, -, *, /) с иммунитетом от деления на ноль и пустоты DM
    public static Object calcMath(Object left, Object right, char op) {
        if (op == '+' && (left instanceof String || right instanceof String)) {
            return String.valueOf(left) + String.valueOf(right);
        }
        if (left == null || right == null) {
            return null; // Возвращает DM вместо краша
        }
        double l = ((Number) left).doubleValue();
        double r = ((Number) right).doubleValue();

        if (op == '/' && r == 0.0) {
            return null; // Иммунитет от деления на ноль -> возвращает DM
        }

        double res = switch (op) {
            case '+' -> l + r;
            case '-' -> l - r;
            case '/' -> l / r;
            default -> l * r;
        };

        boolean bothLong = (left instanceof Long && right instanceof Long);
        if (res == Math.floor(res) && bothLong && op != '/') {
            return (long) res;
        }
        return res;
    }

    // Высшая математика для рендера и физики: Sin, Cos, Sqrt
    public static Object calcTrig(String funcName, double value) {
        return switch (funcName) {
            case "Sin", "Синус" -> Math.sin(value);
            case "Cos", "Косинус" -> Math.cos(value);
            case "Sqrt", "Корень" -> value < 0 ? null : Math.sqrt(value);
            default -> null;
        };
    }

    public static int findOperatorOutsideQuotes(String s, String op) {
        boolean inQuotes = false;
        for (int i = 0; i <= s.length() - op.length(); i++) {
            if (s.charAt(i) == QUOTE) inQuotes = !inQuotes;
            if (!inQuotes && s.startsWith(op, i)) return i;
        }
        return -1;
    }

    @FunctionalInterface
    public interface ExprEvaluator {
        Object evaluate(String expr);
    }
}
