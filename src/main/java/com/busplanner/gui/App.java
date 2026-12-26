package com.busplanner.gui;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.Arrays;

public class App {
    static void configureTheme() {
        UIManager.put("Label.font", Palette.NORMAL);
        UIManager.put("Label.foreground", Palette.TEXT);
        for (String key : new String[]{"Button", "ComboBox", "Spinner", "TextField",
                "FormattedTextField", "TextArea", "Table", "TableHeader", "TitledBorder"}) {
            UIManager.put(key + ".font", Palette.NORMAL);
            UIManager.put(key + ".foreground", Palette.TEXT);
        }
        UIManager.put("Panel.background", Palette.WHITE);
        UIManager.put("ComboBox.background", Palette.INPUT);
        UIManager.put("TextField.background", Palette.INPUT);
        UIManager.put("FormattedTextField.background", Palette.INPUT);
        UIManager.put("Table.background", Palette.WHITE);
        UIManager.put("Table.selectionBackground", Palette.SELECT);
        UIManager.put("Table.selectionForeground", Palette.TEXT);
        UIManager.put("TableHeader.background", Palette.INPUT);
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("control", Palette.WHITE);
        UIManager.put("nimbusFocus", Palette.ACCENT);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            configureTheme();
            MainWindow window = new MainWindow();
            window.setController(new AppState(window, new PlannerCore()));
            window.setVisible(true);
            if (Arrays.asList(args).contains("--demo")) window.startDemo();
        });
    }
}
