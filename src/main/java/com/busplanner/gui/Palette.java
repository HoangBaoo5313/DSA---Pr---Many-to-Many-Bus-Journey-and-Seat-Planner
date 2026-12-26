package com.busplanner.gui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;


public final class Palette {
    private Palette() {}

    public static final Color BG = new Color(0xEDF3F7), WHITE = Color.WHITE;
    public static final Color HEADER = new Color(0x213D54), GOLD = new Color(0xD1A056);
    public static final Color TEXT = new Color(0x213D54), MUTED = new Color(0x647B8B);
    public static final Color GRID = new Color(0xDBE6EF), ROAD = new Color(0xD6E4E4);
    public static final Color MAP_BG = new Color(0xEDF4F3), INPUT = new Color(0xF5F9FC);
    public static final Color ACCENT = new Color(0x057F92), SELECT = new Color(0xE5F2F5);
    public static final Color GREEN = new Color(0x237B63), GOOD_BG = new Color(0xE2F3ED);
    public static final Color BAD = new Color(0xB54945), BAD_BG = new Color(0xFAE9E7);
    public static final Color WARN = new Color(0xA77730), WAIT = new Color(0xD8E3EC);
    public static final Font NORMAL = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    public static final Font SMALL = NORMAL.deriveFont(11f), BOLD = NORMAL.deriveFont(Font.BOLD);
    private static final Color[] ROUTES = {
        new Color(0xC18F42), new Color(0x35998B), new Color(0x688BB9),
        new Color(0xBE718C), new Color(0x9973BC), new Color(0x527B9A),
        new Color(0x889A51), new Color(0xB17F58)
    };

    public static Color route(int id) { return ROUTES[Math.floorMod(id, ROUTES.length)]; }

    public static Color route(String line) {
        java.util.Objects.requireNonNull(line, "line");
    
        if (line.matches("L[0-9]+")) {
            try { return route(Integer.parseInt(line.substring(1)) - 1); }
            catch (NumberFormatException ignored) { }
        }
        return route(line.hashCode());
    }

    public static Color load(int used, int cap) {
        if (used > cap) return new Color(0xD88982);
        if (used == 0) return INPUT;
        if (used == cap) return new Color(0xF0B4AE);
        if (used * 3 >= cap * 2) return new Color(0xF5DBA4);
        return new Color(0xBEE4D5);
    }

    public static void quality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(NORMAL);
    }

    /** Panel có góc bo và viền nhạt. */
    public static JPanel card(LayoutManager layout, int padding) {
        JPanel p = new RoundPanel(layout);
        p.setBackground(WHITE);
        p.setBorder(new EmptyBorder(padding, padding, padding, padding));
        return p;
    }

    private static final class RoundPanel extends JPanel {
        RoundPanel(LayoutManager layout) { super(layout); setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D gg = (Graphics2D) g.create();
            quality(gg);
            gg.setColor(getBackground());
            gg.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            gg.setColor(GRID);
            gg.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            gg.dispose();
            super.paintComponent(g);
        }
    }

    public static JButton button(String text, boolean primary) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D gg = (Graphics2D) g.create();
                quality(gg);
                Color fill = getBackground();
                if (!isEnabled()) fill = GRID;
                else if (getModel().isPressed()) fill = fill.darker();
                else if (getModel().isRollover())
                    fill = fill.equals(WHITE) ? INPUT : blend(fill, WHITE, .10f);
                gg.setColor(fill);
                gg.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, 9, 9);
                gg.setColor(isFocusOwner() ? ACCENT : (fill.equals(ACCENT) ? ACCENT : GRID));
                gg.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 9, 9);
                gg.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(BOLD.deriveFont(12f));
        b.setForeground(primary ? WHITE : TEXT);
        b.setBackground(primary ? ACCENT : WHITE);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setBorder(new EmptyBorder(8, 11, 8, 11));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static Color blend(Color a, Color b, float t) {
        return new Color(Math.round(a.getRed()*(1-t)+b.getRed()*t),
                Math.round(a.getGreen()*(1-t)+b.getGreen()*t),
                Math.round(a.getBlue()*(1-t)+b.getBlue()*t));
    }

    public static JLabel label(String text, Font font, Color fg) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(fg);
        return l;
    }

    public static JScrollPane scroll(Component view) {
        JScrollPane s = new JScrollPane(view);
        s.setBorder(null);
        s.setOpaque(false);
        s.getViewport().setBackground(WHITE);
        s.getVerticalScrollBar().setUnitIncrement(18);
        s.getHorizontalScrollBar().setUnitIncrement(24);
        return s;
    }

    /** Giữ giây trong model; chỉ format tại giao diện. */
    public static String time(int seconds) {
        return seconds < 0 ? "--:--" : com.busplanner.model.Time.fmt(seconds);
    }
}
