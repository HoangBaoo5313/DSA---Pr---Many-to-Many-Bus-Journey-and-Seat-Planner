package com.busplanner;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Điểm chạy toàn bộ test (không dùng JUnit). Chạy: ./scripts/run-tests.sh
 *
 * Mỗi role có MỘT file test riêng (ModelTests, IoTests, RoutingTests, SeatTests, ...)
 * để 4 người không cùng sửa một file. File này chỉ gọi lần lượt các file đó.
 * Muốn thêm test: viết hàm trong file của role mình rồi đăng ký bằng AllTests.test("mô tả", Lop::ham).
 */
public class AllTests {
    private static int passed, failed;
    private static final List<String> failures = new ArrayList<>();

    /** Thân một test. Ném ngoại lệ (hoặc check thất bại) nghĩa là test lỗi. */
    public interface TestBody { void run() throws Exception; }

    public static void main(String[] args) throws Exception {
        // In tiếng Việt đúng dấu trên mọi terminal (Mac, Windows, Linux)
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8"));
        long t0 = System.nanoTime();

        ModelTests.register();       // model chung
        DsTests.register();
        IoTests.register();          // Role 1: đọc file kịch bản
        CheckTests.register();       // Role 1: kiểm tra độc lập
        RoutingTests.register();
        SeatTests.register();       // Role 3: ghế và điều phối
        SimTests.register();      // Role 4: bật khi có sim/Simulator

        long ms = (System.nanoTime() - t0) / 1_000_000;
        System.out.println();
        if (!failures.isEmpty()) {
            System.out.println("CÁC TEST LỖI:");
            for (String f : failures) System.out.println("  - " + f);
        }
        System.out.println("KẾT QUẢ: " + passed + " đạt, " + failed + " lỗi (" + ms + " ms)");
        if (failed > 0) System.exit(1);
    }

    /** Chạy một test và ghi nhận kết quả. */
    public static void test(String name, TestBody body) {
        try {
            body.run();
            passed++;
            System.out.println("[ĐẠT] " + name);
        } catch (Throwable e) {
            failed++;
            failures.add(name + ": " + e);
            System.out.println("[LỖI] " + name + " -> " + e);
        }
    }

    /** Kiểm tra một điều kiện; sai thì test lỗi kèm thông báo. */
    public static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }
}
