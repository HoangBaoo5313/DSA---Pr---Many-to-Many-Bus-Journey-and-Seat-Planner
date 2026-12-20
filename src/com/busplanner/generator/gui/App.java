
package src.com.busplanner.generator.gui;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.Arrays;

public class App {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            UIManager.put("Label.font", Palette.NORMAL);
            UIManager.put("Button.font", Palette.NORMAL);
            UIManager.put("ComboBox.font", Palette.NORMAL);

            MainWindow window = new MainWindow();


            AppState state = new AppState(window, null);


            window.setController(state);


            window.setVisible(true);


            // if (Arrays.asList(args).contains("--demo")) {
            //     window.startDemo();
            // }
        });
    }
}
