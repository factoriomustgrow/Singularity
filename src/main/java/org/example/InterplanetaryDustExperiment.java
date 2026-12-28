package org.example;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.regex.*;
import java.util.stream.Stream;

public class InterplanetaryDustExperiment extends JFrame {
    private static final char Q = (char) 34;
    private static final char BS = (char) 92;

    private final DefaultComboBoxModel<String> projectModel = new DefaultComboBoxModel<>();
    private final JComboBox<String> projectSelector = new JComboBox<>(projectModel);
    private final DefaultListModel<File> fileListModel = new DefaultListModel<>();
    private final JList<File> fileList = new JList<>(fileListModel);
    private final JTextPane codeEditor = new JTextPane();
    private final JTextArea lineNumbers = new JTextArea("1");
    private final JTextArea consoleArea = new JTextArea();
    private final JTextField inputField = new JTextField();
    private final JTabbedPane tabs = new JTabbedPane();

    // Элементы интерфейса для мгновенного перевода RU / EN
    private JButton btnRun, btnStop, btnSave, btnNewProject, btnNew, btnRefresh, btnHelp, btnLang;
    private JLabel projLabel;
    private TitledBorder inputBorder;

    private File currentProjectDir = new File(".");
    private File currentFile;
    private PipedOutputStream userInWriter;
    private Thread executionThread;
    private boolean isHighlighting = false;
    private boolean isLoadingFile = false;
    private boolean isEnglish = false;
    private Timer autoSaveTimer;

    public InterplanetaryDustExperiment() {
        super("InterplanetaryDustExperiment — Singularity Studio");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 760);
        setLocationRelativeTo(null);

        Color bgDark = new Color(18, 20, 28);
        Color bgPanel = new Color(26, 29, 40);
        Color fgText = new Color(225, 230, 240);
        Color accentCyan = new Color(0, 210, 255);

        autoSaveTimer = new Timer(1500, e -> autoSaveQuietly());
        autoSaveTimer.setRepeats(false);

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 8));
        topBar.setBackground(bgPanel);

        btnRun = createButton("▶ Запустить (F5)", new Color(0, 150, 90));
        btnStop = createButton("⏹ Стоп", new Color(180, 50, 60));
        btnSave = createButton("💾 Сохранить (Ctrl+S)", new Color(50, 75, 115));
        btnNewProject = createButton("📁 Новый проект", new Color(90, 65, 140));
        btnNew = createButton("📄 Новый .sing", new Color(60, 65, 85));
        btnRefresh = createButton("🔄 Обновить", new Color(60, 65, 85));
        btnHelp = createButton("📖 Справка", new Color(40, 110, 130));
        btnLang = createButton("🌐 EN", new Color(75, 85, 110));

        projLabel = new JLabel("Проект:");
        projLabel.setForeground(fgText);
        projLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));

        projectSelector.setBackground(bgDark);
        projectSelector.setForeground(accentCyan);
        projectSelector.setFont(new Font("Segoe UI", Font.BOLD, 12));
        projectSelector.setPreferredSize(new Dimension(170, 28));

        topBar.add(btnRun);
        topBar.add(btnStop);
        topBar.add(btnSave);
        topBar.add(projLabel);
        topBar.add(projectSelector);
        topBar.add(btnNewProject);
        topBar.add(btnNew);
        topBar.add(btnRefresh);
        topBar.add(btnHelp);
        topBar.add(btnLang);

        fileList.setBackground(bgPanel);
        fileList.setForeground(fgText);
        fileList.setCellRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel lbl = new JLabel(" 🪐 " + value.getName());
            lbl.setOpaque(true);
            lbl.setBorder(new EmptyBorder(7, 10, 7, 10));
            lbl.setBackground(isSelected ? new Color(45, 55, 80) : bgPanel);
            lbl.setForeground(isSelected ? accentCyan : fgText);
            lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            return lbl;
        });

        JScrollPane leftScroll = new JScrollPane(fileList);
        leftScroll.setPreferredSize(new Dimension(235, 0));
        leftScroll.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Color.DARK_GRAY));

        codeEditor.setBackground(bgDark);
        codeEditor.setForeground(fgText);
        codeEditor.setCaretColor(accentCyan);
        codeEditor.setFont(new Font("Consolas", Font.PLAIN, 15));
        codeEditor.setMargin(new Insets(10, 12, 10, 14));

        lineNumbers.setBackground(new Color(22, 25, 34));
        lineNumbers.setForeground(new Color(100, 110, 130));
        lineNumbers.setFont(new Font("Consolas", Font.PLAIN, 15));
        lineNumbers.setEditable(false);
        lineNumbers.setMargin(new Insets(10, 8, 10, 8));

        codeEditor.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                onEditorChanged();
            }
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                onEditorChanged();
            }
            public void changedUpdate(javax.swing.event.DocumentEvent e) {}
        });

        JScrollPane editorScroll = new JScrollPane(codeEditor);
        editorScroll.setRowHeaderView(lineNumbers);

        consoleArea.setEditable(false);
        consoleArea.setBackground(new Color(12, 14, 20));
        consoleArea.setForeground(new Color(140, 240, 170));
        consoleArea.setFont(new Font("Consolas", Font.PLAIN, 14));
        consoleArea.setMargin(new Insets(8, 12, 8, 12));

        inputField.setBackground(bgPanel);
        inputField.setForeground(Color.WHITE);
        inputField.setCaretColor(accentCyan);
        inputField.setFont(new Font("Consolas", Font.PLAIN, 14));
        inputBorder = BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(70, 80, 100)),
                "Консольный ввод (нажми Enter для отправки в Ввод())", 0, 0, null, Color.LIGHT_GRAY);
        inputField.setBorder(inputBorder);

        JPanel consolePanel = new JPanel(new BorderLayout());
        consolePanel.add(new JScrollPane(consoleArea), BorderLayout.CENTER);
        consolePanel.add(inputField, BorderLayout.SOUTH);
        consolePanel.setPreferredSize(new Dimension(0, 235));

        JSplitPane rightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, editorScroll, consolePanel);
        rightSplit.setResizeWeight(0.66);

        add(topBar, BorderLayout.NORTH);
        add(leftScroll, BorderLayout.WEST);

        tabs.addTab("Редактор Singularity", rightSplit);
        tabs.addTab("Терминал GLaDOS", new GladosTab());
        add(tabs, BorderLayout.CENTER);

        refreshProjects();
        refreshProjectFiles();

        projectSelector.addActionListener(e -> {
            autoSaveQuietly();
            String selected = (String) projectSelector.getSelectedItem();
            if (selected == null || selected.equals("[Корень проекта]") || selected.equals("[Project Root]")) {
                currentProjectDir = new File(".");
            } else {
                currentProjectDir = new File("SingularityProjects", selected);
            }
            refreshProjectFiles();
            if (!fileListModel.isEmpty()) {
                fileList.setSelectedIndex(0);
            } else {
                currentFile = null;
                codeEditor.setText("");
                setTitle("InterplanetaryDustExperiment — " + selected);
            }
        });

        fileList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && fileList.getSelectedValue() != null) {
                autoSaveQuietly();
                loadFile(fileList.getSelectedValue());
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                autoSaveQuietly();
            }
        });

        btnRefresh.addActionListener(e -> {
            refreshProjects();
            refreshProjectFiles();
        });
        btnSave.addActionListener(e -> saveCurrentFile());
        btnRun.addActionListener(e -> runCurrentFile());
        btnStop.addActionListener(e -> stopExecution());
        btnNew.addActionListener(e -> createNewFile());
        btnNewProject.addActionListener(e -> createNewProject());
        btnHelp.addActionListener(e -> showHelpDialog());
        btnLang.addActionListener(e -> toggleLanguage());

        KeyStroke ctrlS = KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK);
        KeyStroke f5 = KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0);
        getRootPane().registerKeyboardAction(e -> saveCurrentFile(), ctrlS, JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(e -> runCurrentFile(), f5, JComponent.WHEN_IN_FOCUSED_WINDOW);

        inputField.addActionListener(e -> {
            String text = inputField.getText() + "\n";
            inputField.setText("");
            consoleArea.append("> " + text);
            try {
                if (userInWriter != null) {
                    userInWriter.write(text.getBytes(StandardCharsets.UTF_8));
                    userInWriter.flush();
                }
            } catch (IOException ignored) {}
        });

        if (!fileListModel.isEmpty()) {
            fileList.setSelectedIndex(0);
        }
    }

    private void toggleLanguage() {
        isEnglish = !isEnglish;
        if (isEnglish) {
            btnRun.setText("▶ Run (F5)");
            btnStop.setText("⏹ Stop");
            btnSave.setText("💾 Save (Ctrl+S)");
            projLabel.setText("Project:");
            btnNewProject.setText("📁 New Project");
            btnNew.setText("📄 New .sing");
            btnRefresh.setText("🔄 Refresh");
            btnHelp.setText("📖 Docs");
            btnLang.setText("🌐 RU");
            tabs.setTitleAt(0, "Singularity Editor");
            tabs.setTitleAt(1, "GLaDOS Terminal");
            inputBorder.setTitle("Console Input (press Enter to send to Input())");
        } else {
            btnRun.setText("▶ Запустить (F5)");
            btnStop.setText("⏹ Стоп");
            btnSave.setText("💾 Сохранить (Ctrl+S)");
            projLabel.setText("Проект:");
            btnNewProject.setText("📁 Новый проект");
            btnNew.setText("📄 Новый .sing");
            btnRefresh.setText("🔄 Обновить");
            btnHelp.setText("📖 Справка");
            btnLang.setText("🌐 EN");
            tabs.setTitleAt(0, "Редактор Singularity");
            tabs.setTitleAt(1, "Терминал GLaDOS");
            inputBorder.setTitle("Консольный ввод (нажми Enter для отправки в Ввод())");
        }
        inputField.repaint();
        refreshProjects();
        updateWindowTitle(false);
    }
    private void updateWindowTitle(boolean saved) {
        String rootName = isEnglish ? "Root" : "Корень";
        String projTitle = currentProjectDir.getName().equals(".") ? rootName : currentProjectDir.getName();
        if (currentFile != null) {
            String suffix = saved ? (isEnglish ? " [Saved]" : " [Сохранено]") : "";
            setTitle("InterplanetaryDustExperiment [" + projTitle + "] — " + currentFile.getName() + suffix);
        } else {
            setTitle("InterplanetaryDustExperiment — " + projTitle);
        }
    }
    private void onEditorChanged() {
        SwingUtilities.invokeLater(() -> {
            highlightSyntax();
            updateLineNumbers();
        });
        if (!isLoadingFile && currentFile != null) {
            String rootName = isEnglish ? "Root" : "Корень";
            String projTitle = currentProjectDir.getName().equals(".") ? rootName : currentProjectDir.getName();
            setTitle("InterplanetaryDustExperiment [" + projTitle + "] — " + currentFile.getName() + " *");
            autoSaveTimer.restart();
        }
    }
    private void autoSaveQuietly() {
        if (currentFile == null || isLoadingFile) return;
        try {
            Files.writeString(currentFile.toPath(), codeEditor.getText(), StandardCharsets.UTF_8);
            updateWindowTitle(true);
        } catch (IOException ignored) {}
    }
    private JButton createButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return btn;
    }
    private void updateLineNumbers() {
        String text = codeEditor.getText();
        int linesCount = text.split("\n", -1).length;
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= linesCount; i++) {
            sb.append(i).append("\n");
        }
        lineNumbers.setText(sb.toString());
    }
    private void showHelpDialog() {
        String helpText = isEnglish ?
                "=== SINGULARITY LANGUAGE REFERENCE ===\n\n" +
                        "1. UNIVERSE LIFECYCLE:\n" +
                        "   BigBang / БольшойВзрыв          — Start of program\n" +
                        "   EndCode / ЗакончитьКод          — End of file\n" +
                        "   BigRip / БольшойРазрыв          — Terminate and clean up threads\n" +
                        "   BigCrunch / БольшоеСжатие       — Reset all variables in memory\n" +
                        "   BigBounce / БольшойОтскок       — Restart program from scratch\n" +
                        "   BigFreeze(ms)                   — Sleep in milliseconds\n\n" +
                        "2. ARCHITECTURE & MODULES:\n" +
                        "   Orbit 'file.sing'               — Import another .sing file\n" +
                        "   Module Name ... End             — Declare cityblock module\n" +
                        "   Interface Name ... End          — Declare interface contract\n" +
                        "   Command Name(a, b) ... End      — Create custom command in .sing\n" +
                        "   Func Name(a, b) ... End         — Create function with Return\n\n" +
                        "3. CONDITIONS, LOOPS & THREADS:\n" +
                        "   If x == 1 Do ... End            — Condition\n" +
                        "   ElseIf / Elseif / -⌋∴‖⊢∏∫       — Branching without ladders\n" +
                        "   Else ... End                    — Default branch\n" +
                        "   While x < 10 Do ... End         — Loop\n" +
                        "   Flow Do ... End                 — Parallel thread (Cores(4))\n\n" +
                        "4. TYPES, PARTICLES & CONSTANTS:\n" +
                        "   LQG / ПКГ                       — 64-bit integer\n" +
                        "   Text / Текст                    — String type\n" +
                        "   Any / Любое                     — Dynamic type\n" +
                        "   Massif / Массив                 — List (1-based indexing!)\n" +
                        "   DM                              — Dark Matter (null)\n" +
                        "   PROTON (+1), NEUTRON (0), ELECTRON (-1) — Ternary particles\n\n" +
                        "5. GRAPHICS, HARDWARE & COMPILER:\n" +
                        "   Window('Title', 800, 600)       — Open 3D render window\n" +
                        "   Color(r, g, b) / Цвет(r, g, b)  — Set drawing color\n" +
                        "   Cube3D / Pyramid3D / Sphere3D   — 3D primitives\n" +
                        "   HardwareInfo() / ЖелезоИнфо()   — CPU, RAM & disk scanner\n"
                :
                "=== СПРАВОЧНИК КОМАНД SINGULARITY ===\n\n" +
                        "1. ЖИЗНЕННЫЙ ЦИКЛ ВСЕЛЕННОЙ:\n" +
                        "   БольшойВзрыв / BigBang          — Начало программы\n" +
                        "   ЗакончитьКод / EndCode          — Конец файла\n" +
                        "   БольшойРазрыв / BigRip          — Завершить работу и очистить потоки\n" +
                        "   БольшоеСжатие / BigCrunch       — Сбросить все переменные в памяти\n" +
                        "   БольшойОтскок / BigBounce       — Перезапустить программу заново\n" +
                        "   БольшоеЗамерзание(мс)           — Пауза в миллисекундах\n\n" +
                        "2. АРХИТЕКТУРА И МОДУЛИ:\n" +
                        "   Орбита 'файл.sing'              — Подключить другой .sing-файл\n" +
                        "   Модуль Имя ... Конец            — Объявить ситиблок-модуль\n" +
                        "   Интерфейс Имя ... Конец         — Объявить контракт интерфейса\n" +
                        "   Команда Имя(а, б) ... Конец     — Создать свою команду на .sing\n" +
                        "   Функция Имя(а, б) ... Конец     — Создать функцию с Вернуть\n\n" +
                        "3. УСЛОВИЯ, ЦИКЛЫ И ПОТОКИ:\n" +
                        "   Если х == 1 Сделать ... Конец   — Условие\n" +
                        "   ИначеЕсли / Elseif / -⌋∴‖⊢∏∫    — Ветвление без лесенки\n" +
                        "   Иначе ... Конец                 — Ветка по умолчанию\n" +
                        "   Пока х < 10 Сделать ... Конец   — Цикл\n" +
                        "   Поток Сделать ... Конец         — Параллельный поток (Ядра(4))\n\n" +
                        "4. ТИПЫ, ЧАСТИЦЫ И КОНСТАНТЫ:\n" +
                        "   ПКГ / LQG                       — Целое 64-битное число\n" +
                        "   Текст / Text                    — Строковый тип\n" +
                        "   Любое / Any                     — Любой тип данных\n" +
                        "   Массив / Massif                 — Список (индексация с 1!)\n" +
                        "   DM                              — Тёмная материя (пустота / null)\n" +
                        "   PROTON (+1), NEUTRON (0), ELECTRON (-1) — Троичные частицы\n\n" +
                        "5. ГРАФИКА, ЖЕЛЕЗО И ПЕРЕВОДЧИК:\n" +
                        "   ИнициализироватьЭкран(800, 600) — Открыть 3D-окно\n" +
                        "   Цвет(r, g, b)                   — Установить цвет линий/текста\n" +
                        "   Куб3D / Пирамида3D / Сфера3D    — 3D-примитивы\n" +
                        "   ЖелезоИнфо() / ЖелезоОтчёт()    — Сканер ЦП, ОЗУ и диска\n";
        JTextArea area = new JTextArea(helpText);
        area.setEditable(false);
        area.setBackground(new Color(18, 20, 28));
        area.setForeground(new Color(220, 235, 250));
        area.setFont(new Font("Consolas", Font.PLAIN, 13));
        area.setMargin(new Insets(12, 14, 12, 14));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(620, 480));
        JOptionPane.showMessageDialog(this, scroll, isEnglish ? "Singularity Dictionary" : "Словарь Singularity", JOptionPane.PLAIN_MESSAGE);
    }
    private void highlightSyntax() {
        if (isHighlighting) return;
        isHighlighting = true;
        try {
            StyledDocument doc = codeEditor.getStyledDocument();
            String text = doc.getText(0, doc.getLength());
            Style defaultStyle = codeEditor.addStyle("default", null);
            StyleConstants.setForeground(defaultStyle, new Color(225, 230, 240));
            doc.setCharacterAttributes(0, text.length(), defaultStyle, true);
            String wb = BS + "b";
            applyPattern(doc, text, wb + "(БольшойВзрыв|BigBang|БольшойРазрыв|BigRip|БольшоеСжатие|BigCrunch|БольшойОтскок|BigBounce|БольшоеЗамерзание|BigFreeze|ЗакончитьКод|EndCode|Орбита|Orbit|Модуль|Module|Интерфейс|Interface|Команда|Command|Функция|Function|Вернуть|Return|Если|If|ИначеЕсли|Иначеесли|ElseIf|Elseif|Иначе|Else|Пока|While|Повторить|Repeat|Сделать|Do|Конец|End|Поток|Flow|Ядра|Cores)" + wb, new Color(255, 120, 180), true);
            applyPattern(doc, text, wb + "(Любое|Any|ПКГ|LQG|Текст|Text|Массив|Massif|DM|ЧД|ЧёрнаяДыра|BlackHole|AM|PROTON|NEUTRON|ELECTRON|Proton|neutron|electron|True|False)" + wb, new Color(100, 210, 255), true);
            applyPattern(doc, text, Q + "[^" + Q + "]" + Q, new Color(150, 235, 140), false);
            applyPattern(doc, text, "//.", new Color(115, 125, 145), false);
        } catch (Exception ignored) {
        } finally {
            isHighlighting = false;
        }
    }
    private void applyPattern(StyledDocument doc, String text, String regex, Color color, boolean bold) {
        Style style = codeEditor.addStyle(regex, null);
        StyleConstants.setForeground(style, color);
        StyleConstants.setBold(style, bold);
        Matcher m = Pattern.compile(regex).matcher(text);
        while (m.find()) {
            doc.setCharacterAttributes(m.start(), m.end() - m.start(), style, false);
        }
    }
    private void refreshProjects() {
        String prev = (String) projectSelector.getSelectedItem();
        String rootLabel = isEnglish ? "[Project Root]" : "[Корень проекта]";
        projectModel.removeAllElements();
        projectModel.addElement(rootLabel);
        File projectsRoot = new File("SingularityProjects");
        if (!projectsRoot.exists()) {
            projectsRoot.mkdirs();
        }
        try (Stream<Path> dirs = Files.list(projectsRoot.toPath())) {
            dirs.filter(Files::isDirectory)
                    .map(p -> p.getFileName().toString())
                    .forEach(projectModel::addElement);
        } catch (IOException ignored) {}
        if (prev != null && !prev.equals("[Корень проекта]") && !prev.equals("[Project Root]")) {
            projectSelector.setSelectedItem(prev);
        } else {
            projectSelector.setSelectedItem(rootLabel);
        }
    }
    private void createNewProject() {
        autoSaveQuietly();
        String prompt = isEnglish ? "New project name (e.g. SingularityOS):" : "Имя нового проекта (например, SingularityOS):";
        String projName = JOptionPane.showInputDialog(this, prompt);
        if (projName == null || projName.isBlank()) return;
        projName = projName.trim().replaceAll("[^a-zA-Zа-яА-Я0-9_-]", "_");
        File projDir = new File("SingularityProjects", projName);
        if (!projDir.exists()) {
            projDir.mkdirs();
        }
        Path mainFile = projDir.toPath().resolve("main.sing");
        if (!Files.exists(mainFile)) {
            String template =
                    "// Project: " + projName + "\n" +
                            "БольшойВзрыв\n" +
                            "    Орбита " + Q + "mainproblem.sing" + Q + "\n\n" +
                            "    Принт(" + Q + "=== Project " + projName + " started ===" + Q + ")\n\n" +
                            "    БольшойРазрыв\n" +
                            "ЗакончитьКод\n";
            try {
                Files.writeString(mainFile, template, StandardCharsets.UTF_8);
            } catch (IOException e) {
                consoleArea.append("[Error]: " + e.getMessage() + "\n");
            }
        }
        refreshProjects();
        projectSelector.setSelectedItem(projName);
    }
    private void refreshProjectFiles() {
        fileListModel.clear();
        try (Stream<Path> paths = Files.list(currentProjectDir.toPath())) {
            paths.filter(p -> p.toString().endsWith(".sing"))
                    .map(Path::toFile)
                    .forEach(fileListModel::addElement);
        } catch (IOException ignored) {}
    }
    private void createNewFile() {
        autoSaveQuietly();
        String prompt = isEnglish ? "New file name (e.g. kernel.sing):" : "Имя нового файла (например, kernel.sing):";
        String name = JOptionPane.showInputDialog(this, prompt);
        if (name == null || name.isBlank()) return;
        if (!name.endsWith(".sing")) name += ".sing";
        try {
            Path path = currentProjectDir.toPath().resolve(name);
            if (!Files.exists(path)) {
                String template =
                        "БольшойВзрыв\n" +
                                "    Орбита " + Q + "mainproblem.sing" + Q + "\n\n" +
                                "    Принт(" + Q + "Hello from " + name + "!" + Q + ")\n\n" +
                                "    БольшойРазрыв\n" +
                                "ЗакончитьКод\n";
                Files.writeString(path, template, StandardCharsets.UTF_8);
            }
            refreshProjectFiles();
            fileList.setSelectedValue(path.toFile(), true);
        } catch (IOException e) {
            consoleArea.append("[Error]: " + e.getMessage() + "\n");
        }
    }
    private void loadFile(File file) {
        isLoadingFile = true;
        try {
            currentFile = file;
            codeEditor.setText(Files.readString(file.toPath(), StandardCharsets.UTF_8));
            codeEditor.setCaretPosition(0);
            updateWindowTitle(false);
            highlightSyntax();
            updateLineNumbers();
        } catch (IOException e) {
            consoleArea.append("[Error]: " + e.getMessage() + "\n");
        } finally {
            isLoadingFile = false;
        }
    }
    private void saveCurrentFile() {
        if (currentFile == null) return;
        try {
            Files.writeString(currentFile.toPath(), codeEditor.getText(), StandardCharsets.UTF_8);
            updateWindowTitle(true);
            String msg = isEnglish ? "[Saved]: " : "[Сохранено]: ";
            consoleArea.append("[InterplanetaryDustExperiment] " + msg + currentFile.getName() + "\n");
        } catch (IOException e) {
            consoleArea.append("[Error]: " + e.getMessage() + "\n");
        }
    }
    private void stopExecution() {
        if (executionThread != null && executionThread.isAlive()) {
            executionThread.interrupt();
            String msg = isEnglish ? "\n[Stopped by user]\n" : "\n[Выполнение остановлено пользователем]\n";
            consoleArea.append(msg);
        }
    }
    private void runCurrentFile() {
        if (currentFile == null) return;
        autoSaveQuietly();
        String startHeader = isEnglish ? "=== Running " : "=== Запуск ";
        consoleArea.setText(startHeader + currentFile.getName() + " ===\n");
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream guiOut = new PrintStream(new OutputStream() {
            @Override
            public void write(int b) {
                buffer.write(b);
                if (b == '\n') flushBuffer();
            }
            @Override
            public void write(byte[] b, int off, int len) {
                buffer.write(b, off, len);
                flushBuffer();
            }
            private void flushBuffer() {
                String text = buffer.toString(StandardCharsets.UTF_8);
                buffer.reset();
                SwingUtilities.invokeLater(() -> {
                    consoleArea.append(text);
                    consoleArea.setCaretPosition(consoleArea.getDocument().getLength());
                });
            }
        }, true, StandardCharsets.UTF_8);
        System.setOut(guiOut);
        System.setErr(guiOut);
        try {
            PipedInputStream pipeIn = new PipedInputStream();
            userInWriter = new PipedOutputStream(pipeIn);
            System.setIn(pipeIn);
        } catch (IOException ignored) {}
        executionThread = new Thread(() -> {
            try {
                ModuleLoader.autoDiscover("org.example", new File("plugins"));
                do {
                    SingularitySystem.shouldBounce = false;
                    SingularitySystem.resetMemory();
                    SingularitySystem.memory.put("PROJECT_DIR", currentProjectDir.getPath());
                    SingularityTranspiler.execute(codeEditor.getText());
                } while (SingularitySystem.shouldBounce);
                String endMsg = isEnglish ? "\n=== Finished (Exit Code 0) ===\n" : "\n=== Программа завершена (Код 0) ===\n";
                SwingUtilities.invokeLater(() -> consoleArea.append(endMsg));
            } catch (SingularitySystem.BounceSignal ignored) {
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> consoleArea.append("\n[Singularity Error]: " + ex.getMessage() + "\n"));
            }
        });
        executionThread.start();
    }
    public static void main(String[] args) {
        System.setProperty("sun.java2d.d3d", "false");
        SwingUtilities.invokeLater(() -> new InterplanetaryDustExperiment().setVisible(true));
    }
}