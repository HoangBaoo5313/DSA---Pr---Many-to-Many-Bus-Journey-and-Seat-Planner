package src.com.busplanner.GUI;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Màu sắc và style dùng chung. Không phụ thuộc thuật toán. */
public final class Palette {
    private Palette() {}
    public static final Color BG = new Color(0xF5F2E9), WHITE = Color.WHITE;
    public static final Color HEADER = new Color(0x594631), GOLD = new Color(0xB58A48);
    public static final Color TEXT = new Color(0x39382F), MUTED = new Color(0x746F64);
    public static final Color GRID = new Color(0xDED9CA), ROAD = new Color(0xE2DED3);
    public static final Color GREEN = new Color(0x477B59), SELECT = new Color(0xE8F0E5);
    public static final Color BAD = new Color(0xB85D50), WARN = new Color(0xC59048);
    public static final Color WAIT = new Color(0xD9DAD4);
    public static final Font NORMAL = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    public static final Font SMALL = NORMAL.deriveFont(11f), BOLD = NORMAL.deriveFont(Font.BOLD);
    private static final Color[] ROUTES = {new Color(0x4D8392), new Color(0xC28A51),
        new Color(0x67946E), new Color(0x9A78A4), new Color(0xB76F66),
        new Color(0x7298B5), new Color(0xA59A53), new Color(0x947C69)};
    public static Color route(int id) { return ROUTES[Math.floorMod(id, ROUTES.length)]; }

    public static Color load(int used, int cap) {
        if (used > cap) return new Color(0xD8897D);
        if (used == 0) return new Color(0xF0F0EA);
        if (used == cap) return new Color(0xE5A49A);
        if (used * 3 >= cap * 2) return new Color(0xEED09A);
        return new Color(0xBFD8B9);
    }

    public static void quality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(NORMAL);
    }

    public static JButton button(String text, boolean primary) {
        JButton b = new JButton(text);
        b.setFont(BOLD); b.setForeground(primary ? WHITE : TEXT);
        b.setBackground(primary ? GREEN : WHITE); b.setOpaque(true);
        b.setFocusPainted(false); b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(primary ? GREEN : GRID), new EmptyBorder(8, 11, 8, 11)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
    
    public static String time(int seconds) {
        if (seconds < 0) return "--:--";
        return String.format("%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }
}
