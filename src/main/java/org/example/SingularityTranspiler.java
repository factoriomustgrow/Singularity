package org.example;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SuppressWarnings({"unchecked", "rawtypes", "unused"})
public class SingularityTranspiler {

    private static final char QUOTE = (char) 34;
    private static final char MUL = (char) 42;
    private static final String GALACTIC_ELSEIF = "-⌋∴‖⊢∏∫";
    private static final Map functions = new HashMap();

    public static void execute(String singCode) {
        singCode = singCode.replace("\uFEFF", "");
        functions.clear();
        List lines = new ArrayList();

        List state = new ArrayList();
        state.add(false); // 0: hasBigBang
        state.add(false); // 1: hasEndCode

        loadLinesRecursive(singCode, lines, state);

        if (!(Boolean) state.get(1)) throw new RuntimeException("Ошибка Singularity: нет 'EndCode' / 'ЗакончитьКод'!");
        if (!(Boolean) state.get(0)) throw new RuntimeException("Ошибка Singularity: нет 'BigBang' / 'БольшойВзрыв'!");

        runBlock(lines, 0, lines.size());
    }

    private static void loadLinesRecursive(String code, List lines, List state) {
        for (String raw : code.replace("\uFEFF", "").split("\\r?\\n")) {
            String t = raw.trim();
            if (t.isEmpty() || t.startsWith("//")) continue;

            if (t.startsWith("Orbit ") || t.startsWith("Орбита ")) {
                String modFile = t.replaceFirst("^(Orbit|Орбита)\\s+", "").replace(String.valueOf(QUOTE), "").trim();
                try {
                    Path p = Path.of(modFile);
                    if (!Files.exists(p) && SingularitySystem.memory.containsKey("__PROJECT_DIR__")) {
                        p = Path.of(String.valueOf(SingularitySystem.memory.get("__PROJECT_DIR__")), modFile);
                    }
                    String modCode = Files.readString(p);
                    loadLinesRecursive(modCode, lines, state);
                } catch (Exception e) {
                    throw new RuntimeException("Ошибка Orbit: не удалось загрузить модуль " + modFile);
                }
                continue;
            }
            if (t.equals("BigBang") || t.equals("БольшойВзрыв")) state.set(0, true);
            if (t.equals("EndCode") || t.equals("ЗакончитьКод")) {
                state.set(1, true);
                continue;
            }
            lines.add(t);
        }
    }

    private static boolean isBlockStarter(String l) {
        return ((l.startsWith("If ") || l.startsWith("Если ") || l.startsWith("While ") || l.startsWith("Пока ")) &&
                (l.endsWith(" Do") || l.endsWith(" Сделать"))) ||
                l.equals("Flow Do") || l.equals("Поток Сделать") ||
                l.startsWith("Func ") || l.startsWith("Функция ") ||
                l.startsWith("Command ") || l.startsWith("Команда ") ||
                l.startsWith("Module ") || l.startsWith("Модуль ") ||
                l.startsWith("Interface ") || l.startsWith("Интерфейс ");
    }

    private static boolean isElseIfLine(String line) {
        return line.startsWith("ElseIf ") || line.startsWith("Elseif ") ||
                line.startsWith("ИначеЕсли ") || line.startsWith("Иначеесли ") ||
                line.startsWith(GALACTIC_ELSEIF + " ");
    }

    private static String extractElseIfCondition(String line) {
        if (line.startsWith(GALACTIC_ELSEIF + " ")) {
            return line.substring(GALACTIC_ELSEIF.length()).trim().replaceFirst("\\s+(Do|Сделать)$", "");
        }
        return line.replaceFirst("^(ElseIf|Elseif|ИначеЕсли|Иначеесли)\\s+", "").replaceFirst("\\s+(Do|Сделать)$", "");
    }

    private static void runBlock(List lines, int start, int end) {
        int i = start;
        while (i < end) {
            String line = String.valueOf(lines.get(i));

            if (line.startsWith("Window(") || line.startsWith("Окно(")) {
                List args = splitArgs(line.substring(line.indexOf('(') + 1, line.lastIndexOf(')')));
                RenderScreen.open(
                        String.valueOf(evalExpr(String.valueOf(args.get(0)))),
                        ((Number) evalExpr(String.valueOf(args.get(1)))).intValue(),
                        ((Number) evalExpr(String.valueOf(args.get(2)))).intValue()
                );
                i++;
                continue;
            }
            if (line.equals("ClearScreen()") || line.equals("ОчиститьЭкран()")) {
                RenderScreen.clear();
                i++;
                continue;
            }
            if (line.startsWith("DrawLine(") || line.startsWith("Линия(")) {
                List args = splitArgs(line.substring(line.indexOf('(') + 1, line.lastIndexOf(')')));
                RenderScreen.line(
                        ((Number) evalExpr(String.valueOf(args.get(0)))).intValue(),
                        ((Number) evalExpr(String.valueOf(args.get(1)))).intValue(),
                        ((Number) evalExpr(String.valueOf(args.get(2)))).intValue(),
                        ((Number) evalExpr(String.valueOf(args.get(3)))).intValue()
                );
                i++;
                continue;
            }

            if (line.startsWith("Speak(") || line.startsWith("Сказать(")) {
                List args = splitArgs(line.substring(line.indexOf('(') + 1, line.lastIndexOf(')')));
                SingularityAI.speak(
                        String.valueOf(evalExpr(String.valueOf(args.get(0)))),
                        String.valueOf(evalExpr(String.valueOf(args.get(1))))
                );
                i++;
                continue;
            }

            if (line.equals("RenderFrame()") || line.equals("Кадр()")) {
                RenderScreen.update();
                i++;
                continue;
            }

            if (line.equals("BigBang") || line.equals("БольшойВзрыв")) {
                List blocks = analyzeCityBlocks();
                System.out.println("[Singularity] BigBang: Система запущена | Активные ситиблоки: " + blocks);
                i++;
                continue;
            }
            if (line.equals("BigRip") || line.equals("БольшойРазрыв")) {
                MiddleFlow.awaitAll();
                SingularitySystem.bigRip();
            }
            if (line.equals("BigCrunch") || line.equals("БольшоеСжатие")) {
                SingularitySystem.bigCrunch();
            }
            if (line.equals("BigBounce") || line.equals("БольшойОтскок")) {
                SingularitySystem.bigBounce();
            }

            if (line.equals("Return") || line.equals("Вернуть")) {
                throw new ReturnSignal(null);
            }
            if (line.startsWith("Return ") || line.startsWith("Вернуть ")) {
                String expr = line.replaceFirst("^(Return|Вернуть)\\s+", "");
                throw new ReturnSignal(evalExpr(expr));
            }

            // Регистрация функций и пользовательских команд (.sing)
            if (line.startsWith("Func ") || line.startsWith("Функция ") ||
                    line.startsWith("Command ") || line.startsWith("Команда ")) {
                String header = line.replaceFirst("^(Func|Функция|Command|Команда)\\s+", "").trim();
                int openP = header.indexOf('(');
                int closeP = header.lastIndexOf(')');
                String funcName = header.substring(0, openP).trim();
                String paramsRaw = header.substring(openP + 1, closeP).trim();
                List paramNames = new ArrayList();
                if (!paramsRaw.isEmpty()) {
                    for (Object p : splitArgs(paramsRaw)) {
                        paramNames.add(String.valueOf(p).trim());
                    }
                }
                int endIdx = findMatchingEnd(lines, i + 1);
                List body = new ArrayList(lines.subList(i + 1, endIdx));
                functions.put(funcName, new SingFunction(paramNames, body));
                i = endIdx + 1;
                continue;
            }

            // Блоки Модуль (Module) и Интерфейс (Interface)
            if (line.startsWith("Module ") || line.startsWith("Модуль ")) {
                String modName = line.replaceFirst("^(Module|Модуль)\\s+", "").trim();
                int endIdx = findMatchingEnd(lines, i + 1);
                System.out.println("[Singularity] Подключён модуль: " + modName);
                runBlock(lines, i + 1, endIdx);
                i = endIdx + 1;
                continue;
            }
            if (line.startsWith("Interface ") || line.startsWith("Интерфейс ")) {
                int endIdx = findMatchingEnd(lines, i + 1);
                i = endIdx + 1;
                continue;
            }

            if (line.startsWith("Cores(") || line.startsWith("Ядра(")) {
                String arg = line.substring(line.indexOf('(') + 1, line.lastIndexOf(')'));
                int count = ((Number) evalExpr(arg)).intValue();
                MiddleFlow.setCores(count);
                i++;
                continue;
            }

            if (line.startsWith("BigFreeze(") || line.startsWith("БольшоеЗамерзание(")) {
                String arg = line.substring(line.indexOf('(') + 1, line.lastIndexOf(')'));
                long ms = ((Number) evalExpr(arg)).longValue();
                SingularitySystem.bigFreeze(ms);
                i++;
                continue;
            }

            if (line.startsWith("Print(") || line.startsWith("Принт(")) {
                String arg = line.substring(line.indexOf('(') + 1, line.lastIndexOf(')'));
                Object val = evalExpr(arg);
                System.out.println(String.valueOf(val).replace("\\n", "\n"));
                i++;
                continue;
            }

            if (line.startsWith("FileWrite(") || line.startsWith("ФайлЗаписать(")) {
                String inside = line.substring(line.indexOf('(') + 1, line.lastIndexOf(')'));
                List args = splitArgs(inside);
                SingularitySystem.fileWrite(
                        String.valueOf(evalExpr(String.valueOf(args.get(0)))),
                        String.valueOf(evalExpr(String.valueOf(args.get(1))))
                );
                i++;
                continue;
            }
// Однострочный If
            if ((line.startsWith("If ") || line.startsWith("Если ")) &&
                    !(line.endsWith(" Do") || line.endsWith(" Сделать"))) {
                String clean = line.replaceFirst("^(If|Если)\s+", "");
                int doIdx = clean.indexOf(" Do ");
                int doLen = 4;
                if (doIdx == -1) {
                    doIdx = clean.indexOf(" Сделать ");
                    doLen = 9;
                }
                if (doIdx != -1) {
                    String condPart = clean.substring(0, doIdx).trim();
                    String actionPart = clean.substring(doIdx + doLen).trim();
                    if (BaseLogic.evalCondition(condPart, SingularityTranspiler::evalExpr)) {
                        runBlock(List.of(actionPart), 0, 1);
                    }
                }
                i++;
                continue;
            }
// Многострочный If / ElseIf (-⌋∴‖⊢∏∫) / Else / End
            if ((line.startsWith("If ") || line.startsWith("Если ")) &&
                    (line.endsWith(" Do") || line.endsWith(" Сделать"))) {
                int endIdx = findMatchingEnd(lines, i + 1);
                List<Integer> branchStarts = new ArrayList<>();
                List<String> branchConds = new ArrayList<>();
                int elseIdx = -1;
                branchStarts.add(i);
                branchConds.add(line.replaceFirst("^(If|Если)\s+", "").replaceFirst("\s+(Do|Сделать)$", ""));
                int depth = 1;
                for (int j = i + 1; j < endIdx; j++) {
                    String l = String.valueOf(lines.get(j));
                    if (isBlockStarter(l)) {
                        depth++;
                    } else if (l.equals("End") || l.equals("Конец")) {
                        depth--;
                    } else if (depth == 1) {
                        if (isElseIfLine(l) && (l.endsWith(" Do") || l.endsWith(" Сделать"))) {
                            branchStarts.add(j);
                            branchConds.add(extractElseIfCondition(l));
                        } else if (l.equals("Else") || l.equals("Иначе")) {
                            elseIdx = j;
                        }
                    }
                }
                boolean executed = false;
                for (int b = 0; b < branchStarts.size(); b++) {
                    if (BaseLogic.evalCondition(branchConds.get(b), SingularityTranspiler::evalExpr)) {
                        int blockStart = branchStarts.get(b) + 1;
                        int blockEnd = (b + 1 < branchStarts.size()) ? branchStarts.get(b + 1) : (elseIdx != -1 ? elseIdx : endIdx);
                        runBlock(lines, blockStart, blockEnd);
                        executed = true;
                        break;
                    }
                }
                if (!executed && elseIdx != -1) {
                    runBlock(lines, elseIdx + 1, endIdx);
                }
                i = endIdx + 1;
                continue;
            }
            if (line.equals("Flow Do") || line.equals("Поток Сделать")) {
                int endIdx = findMatchingEnd(lines, i + 1);
                final int blockStart = i + 1;
                final int blockEnd = endIdx;
                MiddleFlow.runParallel(() -> runBlock(lines, blockStart, blockEnd));
                i = endIdx + 1;
                continue;
            }
            if ((line.startsWith("While ") || line.startsWith("Пока ")) &&
                    (line.endsWith(" Do") || line.endsWith(" Сделать"))) {
                String cond = line.replaceFirst("^(While|Пока)\s+", "").replaceFirst("\s+(Do|Сделать)$", "");
                int endIdx = findMatchingEnd(lines, i + 1);
                while (BaseLogic.evalCondition(cond, SingularityTranspiler::evalExpr)) {
                    runBlock(lines, i + 1, endIdx);
                }
                i = endIdx + 1;
                continue;
            }
            if (line.startsWith("Massif ") || line.startsWith("Массив ")) {
                String rest = line.replaceFirst("^(Massif|Массив)\s+", "");
                int eqIdx = rest.indexOf('=');
                String varName = rest.substring(0, eqIdx).trim();
                String arrText = rest.substring(eqIdx + 1).trim();
                if (arrText.startsWith(String.valueOf((char) 91)) && arrText.endsWith(String.valueOf((char) 93))) {
                    arrText = arrText.substring(1, arrText.length() - 1);
                    List list = new ArrayList();
                    if (!arrText.isBlank()) {
                        for (Object item : splitArgs(arrText)) {
                            list.add(evalExpr(String.valueOf(item).trim()));
                        }
                    }
                    SingularitySystem.memory.put(varName, list);
                } else {
                    SingularitySystem.memory.put(varName, evalExpr(arrText));
                }
                i++;
                continue;
            }
            if (line.contains("=") && !isComparisonLine(line)) {
                String clean = line.replaceFirst("^(LQG|ПКГ|Any|Любое|Text|Текст)\s+", "");
                int eqIdx = clean.indexOf('=');
                String varName = clean.substring(0, eqIdx).trim();
                Object val = evalExpr(clean.substring(eqIdx + 1).trim());
                if ((line.startsWith("LQG ") || line.startsWith("ПКГ ")) && val instanceof Number n) {
                    val = n.longValue();
                } else if (line.startsWith("Text ") || line.startsWith("Текст ")) {
                    val = String.valueOf(val);
                }
                SingularitySystem.memory.put(varName, val);
                i++;
                continue;
            }
// Универсальный вызов любой функции, .sing-команды или плагина ModuleLoader
            if (line.contains("(") && line.endsWith(")")) {
                evalExpr(line);
                i++;
                continue;
            }
            i++;
        }
    }
    private static boolean isComparisonLine(String line) {
        return line.contains("==") || line.contains("!=") || line.contains(">=") || line.contains("<=");
    }
    private static int findMatchingEnd(List lines, int start) {
        int depth = 1;
        for (int j = start; j < lines.size(); j++) {
            String l = String.valueOf(lines.get(j));
            if (isBlockStarter(l)) {
                depth++;
            } else if (l.equals("End") || l.equals("Конец")) {
                depth--;
                if (depth == 0) return j;
            }
        }
        throw new RuntimeException("Ошибка Singularity: не найден закрывающий 'End' / 'Конец'!");
    }
    private static Object evalExpr(String expr) {
        expr = expr.trim();
        while (expr.startsWith("(") && expr.endsWith(")") && isBalancedParens(expr.substring(1, expr.length() - 1))) {
            expr = expr.substring(1, expr.length() - 1).trim();
        }
        int plusMinusIdx = findTopLevelOp(expr, '+', '-');
        if (plusMinusIdx != -1) {
            char op = expr.charAt(plusMinusIdx);
            Object left = evalExpr(expr.substring(0, plusMinusIdx));
            Object right = evalExpr(expr.substring(plusMinusIdx + 1));
            return BaseLogic.calcMath(left, right, op);
        }
        int mulDivIdx = findTopLevelOp(expr, MUL, '/');
        if (mulDivIdx != -1) {
            char op = expr.charAt(mulDivIdx);
            Object left = evalExpr(expr.substring(0, mulDivIdx));
            Object right = evalExpr(expr.substring(mulDivIdx + 1));
            return BaseLogic.calcMath(left, right, op);
        }
        if (expr.length() >= 2 && expr.charAt(0) == QUOTE && expr.charAt(expr.length() - 1) == QUOTE) {
            return expr.substring(1, expr.length() - 1);
        }
        if (expr.startsWith("Sin(") || expr.startsWith("Синус(")) {
            double v = ((Number) evalExpr(expr.substring(expr.indexOf('(') + 1, expr.lastIndexOf(')')))).doubleValue();
            return BaseLogic.calcTrig("Sin", v);
        }
        if (expr.startsWith("Cos(") || expr.startsWith("Косинус(")) {
            double v = ((Number) evalExpr(expr.substring(expr.indexOf('(') + 1, expr.lastIndexOf(')')))).doubleValue();
            return BaseLogic.calcTrig("Cos", v);
        }
        if (expr.startsWith("Sqrt(") || expr.startsWith("Корень(")) {
            double v = ((Number) evalExpr(expr.substring(expr.indexOf('(') + 1, expr.lastIndexOf(')')))).doubleValue();
            return BaseLogic.calcTrig("Sqrt", v);
        }
        if (expr.startsWith("Input(") || expr.startsWith("Ввод(")) {
            String prompt = String.valueOf(evalExpr(expr.substring(expr.indexOf('(') + 1, expr.lastIndexOf(')'))));
            System.out.print(prompt);
            return SingularitySystem.scanner.nextLine();
        }
        if (expr.startsWith("Random(") || expr.startsWith("Рандом(")) {
            List args = splitArgs(expr.substring(expr.indexOf('(') + 1, expr.lastIndexOf(')')));
            long min = ((Number) evalExpr(String.valueOf(args.get(0)))).longValue();
            long max = ((Number) evalExpr(String.valueOf(args.get(1)))).longValue();
            return SingularitySystem.random(min, max);
        }
        if (expr.equals("Time()") || expr.equals("Время()")) {
            return SingularitySystem.time();
        }
        if (expr.equals("Blocks()") || expr.equals("Блоки()")) {
            return analyzeCityBlocks();
        }
        if (expr.startsWith("FileRead(") || expr.startsWith("ФайлПрочитать(")) {
            String path = String.valueOf(evalExpr(expr.substring(expr.indexOf('(') + 1, expr.lastIndexOf(')'))));
            return SingularitySystem.fileRead(path);
        }
// Вызов .sing-функций, .sing-команд и плагинов ModuleLoader
        int openP = expr.indexOf('(');
        if (openP > 0 && expr.endsWith(")")) {
            String funcName = expr.substring(0, openP).trim();
            String argsInside = expr.substring(openP + 1, expr.length() - 1).trim();
            if (ModuleLoader.COMMANDS.containsKey(funcName)) {
                List parsedArgs = new ArrayList<>();
                if (!argsInside.isEmpty()) {
                    for (Object rawArg : splitArgs(argsInside)) {
                        parsedArgs.add(evalExpr(String.valueOf(rawArg).trim()));
                    }
                }
                try {
                    return ModuleLoader.COMMANDS.get(funcName).execute(parsedArgs);
                } catch (Exception e) {
                    throw new RuntimeException("Ошибка в команде '" + funcName + "': " + e.getMessage());
                }
            }
            if (functions.containsKey(funcName)) {
                SingFunction fn = (SingFunction) functions.get(funcName);
                List passedArgs = new ArrayList();
                if (!argsInside.isEmpty()) {
                    for (Object a : splitArgs(argsInside)) {
                        passedArgs.add(evalExpr(String.valueOf(a).trim()));
                    }
                }
                Map savedMemory = new HashMap(SingularitySystem.memory);
                try {
                    for (int k = 0; k < fn.params.size() && k < passedArgs.size(); k++) {
                        SingularitySystem.memory.put(String.valueOf(fn.params.get(k)), passedArgs.get(k));
                    }
                    runBlock(fn.body, 0, fn.body.size());
                    return null;
                } catch (ReturnSignal ret) {
                    return ret.value;
                } finally {
                    SingularitySystem.memory.clear();
                    SingularitySystem.memory.putAll(savedMemory);
                }
            }
        }
        int openBracket = expr.indexOf((char) 91);
        if (openBracket > 0 && expr.endsWith(String.valueOf((char) 93))) {
            String arrName = expr.substring(0, openBracket).trim();
            String idxExpr = expr.substring(openBracket + 1, expr.length() - 1).trim();
            if (SingularitySystem.memory.get(arrName) instanceof List list) {
                int idx = ((Number) evalExpr(idxExpr)).intValue();
                if (idx < 1 || idx > list.size()) return null;
                return list.get(idx - 1);
            }
        }
        if (SingularitySystem.memory.containsKey(expr)) {
            return SingularitySystem.memory.get(expr);
        }
        if (expr.contains(".")) return Double.parseDouble(expr);
        return Long.parseLong(expr);
    }
    private static int findTopLevelOp(String s, char op1, char op2) {
        boolean inQuotes = false;
        int parens = 0;
        for (int i = s.length() - 1; i >= 0; i--) {
            char c = s.charAt(i);
            if (c == QUOTE) inQuotes = !inQuotes;
            if (!inQuotes) {
                if (c == ')') parens++;
                else if (c == '(') parens--;
                else if (parens == 0 && (c == op1 || c == op2) && i > 0) return i;
            }
        }
        return -1;
    }
    private static boolean isBalancedParens(String s) {
        int count = 0;
        boolean inQuotes = false;
        for (char c : s.toCharArray()) {
            if (c == QUOTE) inQuotes = !inQuotes;
            if (!inQuotes) {
                if (c == '(') count++;
                else if (c == ')') count--;
                if (count < 0) return false;
            }
        }
        return count == 0;
    }
    private static List splitArgs(String s) {
        List res = new ArrayList();
        boolean inQuotes = false;
        int parens = 0, last = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == QUOTE) inQuotes = !inQuotes;
            if (!inQuotes) {
                if (c == '(') parens++;
                else if (c == ')') parens--;
                else if (c == ',' && parens == 0) {
                    res.add(s.substring(last, i).trim());
                    last = i + 1;
                }
            }
        }
        res.add(s.substring(last).trim());
        return res;
    }
    public static List analyzeCityBlocks() {
        List blocks = new ArrayList();
        Path packageDir = Path.of("src", "main", "java", "org", "example");
        if (!Files.exists(packageDir)) {
            return blocks;
        }
        try (var stream = Files.list(packageDir)) {
            stream.forEach(path -> {
                String fileName = path.getFileName().toString();
                if (fileName.endsWith(".java")) {
                    String blockName = fileName.substring(0, fileName.length() - 5);
                    blocks.add(blockName);
                }
            });
        } catch (Exception e) {
            System.err.println("[Singularity] Ошибка анализа ситиблоков: " + e.getMessage());
        }
        return blocks;
    }
    private static class SingFunction {
        final List params;
        final List body;
        SingFunction(List params, List body) {
            this.params = params;
            this.body = body;
        }
    }
    private static class ReturnSignal extends RuntimeException {
        final Object value;
        ReturnSignal(Object value) {
            super(null, null, false, false);
            this.value = value;
        }
    }
}