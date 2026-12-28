package org.example;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class GladosTab extends JPanel {
    private final JTextArea chatArea = new JTextArea();
    private final JTextField inputField = new JTextField();
    private PipedOutputStream gladosInWriter;
    private boolean isRunning = false;

    public GladosTab() {
        setLayout(new BorderLayout());
        setBackground(new Color(14, 16, 22));

        // --- Верхняя панель статуса ядра ---
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(26, 29, 40));
        header.setBorder(new EmptyBorder(8, 12, 8, 12));

        JLabel title = new JLabel("ЦЕНТРАЛЬНЫЙ ИИ: GLaDOS (Автономный модуль SingularityAI.sing)");
        title.setForeground(new Color(255, 175, 60));
        title.setFont(new Font("Consolas", Font.BOLD, 13));

        JButton btnStart = new JButton("Активировать ядро ГЛаДОС");
        btnStart.setBackground(new Color(180, 100, 20));
        btnStart.setForeground(Color.WHITE);
        btnStart.setFocusPainted(false);

        header.add(title, BorderLayout.WEST);
        header.add(btnStart, BorderLayout.EAST);

        // --- Окно диалога ---
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setBackground(new Color(14, 16, 22));
        chatArea.setForeground(new Color(245, 200, 110));
        chatArea.setFont(new Font("Consolas", Font.PLAIN, 14));
        chatArea.setMargin(new Insets(10, 14, 10, 14));
        chatArea.setText("[Система]: Нажми 'Активировать ядро ГЛаДОС' справа сверху, чтобы начать сессию.\n");

        // --- Поле ввода ---
        inputField.setBackground(new Color(26, 29, 40));
        inputField.setForeground(Color.WHITE);
        inputField.setCaretColor(new Color(255, 175, 60));
        inputField.setFont(new Font("Consolas", Font.PLAIN, 14));
        inputField.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(90, 75, 50)),
                "Сообщение для ГЛаДОС (Enter для отправки)", 0, 0, null, Color.LIGHT_GRAY));

        add(header, BorderLayout.NORTH);
        add(new JScrollPane(chatArea), BorderLayout.CENTER);
        add(inputField, BorderLayout.SOUTH);

        btnStart.addActionListener(e -> startGladosSession());

        inputField.addActionListener(e -> {
            String text = inputField.getText();
            inputField.setText("");
            chatArea.append("\nИспытуемый: " + text + "\n");
            try {
                if (gladosInWriter != null) {
                    gladosInWriter.write((text + "\n").getBytes(StandardCharsets.UTF_8));
                    gladosInWriter.flush();
                }
            } catch (IOException ignored) {}
        });
    }

    private void startGladosSession() {
        if (isRunning) return;
        isRunning = true;
        chatArea.setText("=== Инициализация протокола GLaDOS ===\n");

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream gladosOut = new PrintStream(new OutputStream() {
            @Override
            public void write(int b) {
                buffer.write(b);
                if (b == '\n' || b == ':') flushBuffer();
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
                    chatArea.append(text);
                    chatArea.setCaretPosition(chatArea.getDocument().getLength());
                });
            }
        }, true, StandardCharsets.UTF_8);

        System.setOut(gladosOut);
        System.setErr(gladosOut);

        try {
            PipedInputStream pipeIn = new PipedInputStream();
            gladosInWriter = new PipedOutputStream(pipeIn);
            System.setIn(pipeIn);
        } catch (IOException ignored) {}

        inputField.requestFocusInWindow();

        // Запускаем отдельный сценарий терминала ГЛаДОС поверх SingularityAI.sing
        String runnerScript =
                "БольшойВзрыв\n" +
                        "    Орбита \"mainproblem.sing\"\n" +
                        "    Орбита \"SingularityAI.sing\"\n" +
                        "    ЗагрузитьЯдроГЛаДОС()\n" +
                        "    Принт(\"[GLaDOS]: Ядро загружено во встроенную вкладку. Спрашивай или закажи генерацию кода ('код программа', 'код цикл', 'код функция').\")\n" +
                        "    ПКГ активна = 1\n" +
                        "    Пока активна == 1 Сделать\n" +
                        "        Любое q = Ввод(\"\")\n" +
                        "        Если q == \"выход\" Сделать\n" +
                        "            Принт(\"[GLaDOS]: Сессия завершена.\")\n" +
                        "            активна = 0\n" +
                        "        Иначе\n" +
                        "            Если q == \"статус\" Сделать\n" +
                        "                Принт(\"[Отчёт]: Знаний: \" + ВСЕГО_ЗНАНИЙ + \" | Тестов: \" + ТЕСТОВ_ПРОВЕДЕНО + \" | Сарказм: \" + САРКАЗМ)\n" +
                        "            Иначе\n" +
                        "                Любое ans = ДуматьГЛаДОС(q)\n" +
                        "                Если ans == \"НЕТ_ДАННЫХ\" Сделать\n" +
                        "                    Принт(\"[GLaDOS]: Неизвестный запрос '\" + q + \"'. Введи правильный ответ (или '-'):\")\n" +
                        "                    Любое learn = Ввод(\"\")\n" +
                        "                    Если learn != \"-\" И learn != \"\" Сделать\n" +
                        "                        ОбучитьГЛаДОС(q, learn)\n" +
                        "                        Принт(\"[GLaDOS]: \" + Случайное(ЗАПИСЬ_В_ПАМЯТЬ, 3))\n" +
                        "                    Конец\n" +
                        "                Иначе\n" +
                        "                    Принт(\"[GLaDOS]: \" + ans)\n" +
                        "                Конец\n" +
                        "            Конец\n" +
                        "        Конец\n" +
                        "    Конец\n" +
                        "    БольшойРазрыв\n" +
                        "ЗакончитьКод\n";

        new Thread(() -> {
            try {
                ModuleLoader.autoDiscover("org.example", new File("plugins"));
                SingularitySystem.resetMemory();
                SingularityTranspiler.execute(runnerScript);
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> chatArea.append("\n[Ошибка]: " + ex.getMessage() + "\n"));
            } finally {
                isRunning = false;
            }
        }).start();
    }
}
