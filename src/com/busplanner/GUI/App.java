
package src.com.busplanner.GUI;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.Arrays;

public class App {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            // Cài đặt font chữ chung
            UIManager.put("Label.font", Palette.NORMAL);
            UIManager.put("Button.font", Palette.NORMAL);
            UIManager.put("ComboBox.font", Palette.NORMAL);


            // Khởi tạo cửa sổ chính
            MainWindow window = new MainWindow();


            // Khởi tạo trạng thái ứng dụng
            AppState state = new AppState(window, null);


            // Kết nối MainWindow với AppState
            window.setController(state);


            // Hiển thị cửa sổ
            window.setVisible(true);


            // Chế độ chạy thử
            if (Arrays.asList(args).contains("--demo")) {
                window.startDemo();
            }
        });
    }
}
