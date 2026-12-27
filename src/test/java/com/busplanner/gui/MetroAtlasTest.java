package com.busplanner.gui;

import javax.swing.*;
import com.busplanner.gui.GuiData.*;
import java.util.Set;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Kiểm tra bố cục và thao tác Swing mà không cần màn hình vật lý. */
public final class MetroAtlasTest {
    private MetroAtlasTest() {}
    private static int checks;

    public static void run() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            App.configureTheme();
            MainWindow.Dashboard d = new MainWindow.Dashboard();
            paint(d,1440,900);
            check(label(d,"Chưa nạp dữ liệu"),"Trạng thái mặc định");
            d.startDemo();
            paint(d,1440,900);
            check(label(d,"Dữ liệu minh họa"),"Nhãn demo trung thực");
            check(label(d,"4 đã bố trí") || label(d,"5 yêu cầu · 4 đã bố trí"),"Số khách");
            check(label(d,"Dòng thời gian · R1"),"Timeline tự chọn R1");
            button(d,b->"Xem hành trình R4".equals(b.getAccessibleContext().getAccessibleName())).doClick(0);
            paint(d,1440,900);
            check(label(d,"Dòng thời gian · R4"),"Click hàng đổi timeline");
            JTextField search = walk(d,JTextField.class).stream()
                    .filter(t->"Tìm ID khách, ví dụ R1 hoặc 1".equals(t.getToolTipText())).findFirst().orElseThrow();
            search.setText("R3");
            check(walk(d,JButton.class).stream()
                    .noneMatch(b->"Xem hành trình R1".equals(b.getAccessibleContext().getAccessibleName())),"Lọc ID");
            button(d,b->"Xem hành trình R3".equals(b.getAccessibleContext().getAccessibleName())).doClick(0);
            check(label(d,"Lý do: NO_SEAT"),"Chi tiết khách unserved");
            search.setText("");
            for(String tab:new String[]{"Bản đồ","Hành trình","Ghế theo đoạn","Dòng thời gian","So sánh","Sự kiện & điều độ"}) {
                button(d,b->tab.equals(b.getText())).doClick(0);
                paint(d,1440,900);
            }
            button(d,b->"Áp dụng sự kiện".equals(b.getText())).doClick(0);
            check(walk(d,JTextArea.class).stream().anyMatch(t->t.getText().contains("không có kết quả replan thật")),"Không giả lập core");
            button(d,b->"So sánh 3 planner".equals(b.getText())).doClick(0);
            check(walk(d,JTable.class).stream().anyMatch(t->t.getRowCount()==3&&"—".equals(t.getValueAt(0,1))),"Không tạo benchmark giả");
            button(d,b->"Tải lại kịch bản".equals(b.getText())).doClick(0);
            button(d,b->"Hành trình".equals(b.getText())).doClick(0);
            check(label(d,"5 yêu cầu · 0 đã bố trí"),"Reload xóa kết quả");
            paint(d,1000,640);
            check(walk(d,JScrollPane.class).stream().anyMatch(s->s.getVerticalScrollBar().isVisible()),"Màn hình thấp cuộn được");
            check(Palette.route("L1").equals(Palette.route(0)),"Màu nhất quán");
        });
        System.out.println("PASS: "+checks+" Metro Atlas layout/interaction checks");
    }

    /** Drive the actual Swing controls using the real core, synchronously on the EDT. */
    public static void demoSpecControls() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            App.configureTheme();
            MainWindow.Dashboard d = new MainWindow.Dashboard();
            PlannerCore core = new PlannerCore();
            d.setController(new MainWindow.Controller() {
                private AppState.ScenarioData loaded;
                public void generate(Options options) {
                    loaded = core.generate(options);
                    d.showScenario(loaded.map(), GuiAdapter.toViews(loaded.map().network(),
                            loaded.requests(),List.of(),Set.of()));
                }
                public void run(Options options) {
                    var plan = core.run(options.planner());
                    d.showResults(GuiAdapter.toViews(loaded.map().network(),loaded.requests(),
                            plan.bookings(),Set.of(),plan.walkStarts()),plan.seats());
                }
                public void reload(Options options) { generate(options); }
                public void compare(Options options) { d.showComparison(core.compare()); }
                public void event(EventInput input) { throw new AssertionError("Expected file event"); }
                public void nextScenarioEvent() {
                    var result = core.applyNextScenarioEvent();
                    d.updateMapData(result.map());
                    d.showResults(GuiAdapter.toViews(result.map().network(),result.requests(),
                            result.plan().bookings(),result.rebookedIds(),result.plan().walkStarts()),result.plan().seats());
                    d.showEventResult(result.event());
                }
            });
            JComboBox<?> selector = walk(d,JComboBox.class).stream()
                    .filter(c -> c.getItemCount()==3 && Options.SPEC_SCENARIO.equals(c.getItemAt(2)))
                    .findFirst().orElseThrow();
            selector.setSelectedItem(Options.SPEC_SCENARIO);
            button(d,b->"Mở demo_spec.txt".equals(b.getText())).doClick(0);
            check(label(d,"2 yêu cầu · 0 đã bố trí"),"File scenario loaded as pending");
            button(d,b->"Chạy mô phỏng".equals(b.getText())).doClick(0);
            check(label(d,"2 yêu cầu · 2 đã bố trí"),"Real planning in file scenario");
            check(label(d,"R1   A → D") && label(d,"R2   B → E"),"Original request/stop names");
            button(d,b->"Sự kiện & điều độ".equals(b.getText())).doClick(0);
            button(d,b->"Áp dụng sự kiện từ demo_spec.txt".equals(b.getText())).doClick(0);
            check(walk(d,JTextArea.class).stream().anyMatch(t->t.getText().contains("T2, B")), "File event applied to T2");
            paint(d,1440,900);
            button(d,b->"Tải lại kịch bản".equals(b.getText())).doClick(0);
            button(d,b->"Hành trình".equals(b.getText())).doClick(0);
            check(label(d,"2 yêu cầu · 0 đã bố trí"),"Reload file resets plan");
        });
    }

    private static boolean label(Component root,String text) {
        return walk(root,JLabel.class).stream().anyMatch(l->text.equals(l.getText()));
    }
    private static JButton button(Component root,Predicate<JButton> predicate) {
        return walk(root,JButton.class).stream().filter(predicate).findFirst().orElseThrow();
    }
    private static <T extends Component> List<T> walk(Component c,Class<T> type) {
        List<T> result=new ArrayList<>();
        if(type.isInstance(c)) result.add(type.cast(c));
        if(c instanceof Container)
            for(Component child:((Container)c).getComponents())result.addAll(walk(child,type));
        return result;
    }
    private static void layout(Component c) {
        if(c instanceof Container) {
            Container p=(Container)c;p.doLayout();
            for(Component child:p.getComponents())layout(child);
        }
    }
    private static void paint(JPanel p,int w,int h) {
        p.setSize(w,h);layout(p);layout(p);
        BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();
        try{p.printAll(g);}finally{g.dispose();}
        check(walk(p,MapPanel.class).stream().allMatch(m->m.getWidth()>0&&m.getHeight()>0),"Kích thước map");
    }
    private static void check(boolean value,String text) {
        checks++;
        if(!value)throw new AssertionError(text);
    }
}
