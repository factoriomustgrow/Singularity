package org.example;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class RenderScreen implements SingularityModule {
    private static JFrame frame;
    private static BufferedImage backBuffer;
    private static BufferedImage frontBuffer;
    private static Graphics2D g2d;
    private static JPanel panel;
    private static volatile Color currentColor = new Color(0, 220, 255);

    private static final Set<Integer> pressedKeys = ConcurrentHashMap.newKeySet();
    private static volatile int mouseX = 0;
    private static volatile int mouseY = 0;
    private static volatile boolean mouseDown = false;

    @Override
    public void registerCommands(Map<String, CommandHandler> commands) {
        commands.put("КлавишаНажата", args -> {
            int code = ((Number) args.get(0)).intValue();
            return pressedKeys.contains(code) ? 1 : 0;
        });
        commands.put("МышьX", args -> mouseX);
        commands.put("МышьY", args -> mouseY);
        commands.put("КликМыши", args -> mouseDown ? 1 : 0);

        // Новые команды цветного рендера и интерфейса
        commands.put("Цвет", args -> {
            int r = Math.max(0, Math.min(255, ((Number) args.get(0)).intValue()));
            int g = Math.max(0, Math.min(255, ((Number) args.get(1)).intValue()));
            int b = Math.max(0, Math.min(255, ((Number) args.get(2)).intValue()));
            currentColor = new Color(r, g, b);
            return 1;
        });
        commands.put("ЗалитьПрямоугольник", args -> {
            int x = ((Number) args.get(0)).intValue();
            int y = ((Number) args.get(1)).intValue();
            int w = ((Number) args.get(2)).intValue();
            int h = ((Number) args.get(3)).intValue();
            fillRect(x, y, w, h);
            return 1;
        });
        commands.put("ТекстНаЭкране", args -> {
            String text = String.valueOf(args.get(0));
            int x = ((Number) args.get(1)).intValue();
            int y = ((Number) args.get(2)).intValue();
            drawText(text, x, y);
            return 1;
        });
    }

    public static synchronized void open(String title, int width, int height) {
        if (frame != null) {
            frame.dispose();
        }
        pressedKeys.clear();
        currentColor = new Color(0, 220, 255);
        backBuffer = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        frontBuffer = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        g2d = backBuffer.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                synchronized (RenderScreen.class) {
                    if (frontBuffer != null) {
                        g.drawImage(frontBuffer, 0, 0, null);
                    }
                }
            }
        };
        panel.setPreferredSize(new Dimension(width, height));

        panel.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }
            @Override
            public void mouseDragged(MouseEvent e) {
                mouseX = e.getX();
                mouseY = e.getY();
            }
        });
        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) mouseDown = true;
            }
            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1) mouseDown = false;
            }
        });

        SwingUtilities.invokeLater(() -> {
            frame = new JFrame(title);
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.add(panel);
            frame.pack();
            frame.setLocationRelativeTo(null);

            frame.addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    pressedKeys.add(e.getKeyCode());
                }
                @Override
                public void keyReleased(KeyEvent e) {
                    pressedKeys.remove(e.getKeyCode());
                }
            });
            frame.setFocusable(true);
            frame.requestFocusInWindow();
            frame.setVisible(true);
        });
    }

    public static synchronized void clear() {
        if (g2d == null) return;
        g2d.setColor(new Color(15, 15, 25));
        g2d.fillRect(0, 0, backBuffer.getWidth(), backBuffer.getHeight());
    }

    public static synchronized void line(int x1, int y1, int x2, int y2) {
        if (g2d == null) return;
        g2d.setColor(currentColor);
        g2d.drawLine(x1, y1, x2, y2);
    }

    public static synchronized void fillRect(int x, int y, int w, int h) {
        if (g2d == null) return;
        g2d.setColor(currentColor);
        g2d.fillRect(x, y, w, h);
    }

    public static synchronized void drawText(String text, int x, int y) {
        if (g2d == null) return;
        g2d.setColor(currentColor);
        g2d.setFont(new Font("Consolas", Font.BOLD, 15));
        g2d.drawString(text, x, y);
    }

    public static void update() {
        synchronized (RenderScreen.class) {
            if (frontBuffer != null && backBuffer != null) {
                Graphics2D fg = frontBuffer.createGraphics();
                fg.drawImage(backBuffer, 0, 0, null);
                fg.dispose();
            }
        }
        if (panel != null) {
            panel.repaint();
        }
        try {
            Thread.sleep(3);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
