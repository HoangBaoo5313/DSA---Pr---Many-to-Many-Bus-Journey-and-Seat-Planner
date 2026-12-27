package com.busplanner.gui;

import com.busplanner.gui.GuiData.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.*;
import java.util.List;


public class MainWindow extends JFrame {
    public interface Controller {
        void generate(Options options);
        void run(Options options);
        void reload(Options options);
        void compare(Options options);
        void event(EventInput input);
        default void nextScenarioEvent() {
            throw new IllegalStateException("Chưa kết nối sự kiện kịch bản.");
        }
    }

    private final Dashboard dashboard = new Dashboard();

    public MainWindow() {
        super("TRANSIT OPS | A18 Bus Journey & Seat Planner");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 640));
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1440, screen.width - 30), Math.min(940, screen.height - 60));
        setLocationRelativeTo(null);
        setContentPane(dashboard);
    }

    public void setController(Controller controller) { dashboard.setController(controller); }
    public void showScenario(MapData data, List<JourneyView> pending) { dashboard.demo = false; dashboard.showScenario(data, pending); }
    public void updateMapData(MapData data) { dashboard.updateMapData(data); }
    public void showResults(List<JourneyView> result, List<SeatRow> seats) { dashboard.showResults(result, seats); }
    public void showComparison(List<Comparison> rows) { dashboard.showComparison(rows); }
    public void showEventResult(EventResult result) { dashboard.showEventResult(result); }
    void startDemo() { dashboard.startDemo(); }
    void setBusy(boolean busy, String message) {
        dashboard.busy = busy;
        dashboard.scenario.setEnabled(!busy);
        dashboard.planner.setEnabled(!busy);
        for (JComponent c : new JComponent[]{dashboard.seed,dashboard.stops,dashboard.capacity,dashboard.requests,dashboard.window})
            c.setEnabled(!busy && dashboard.generatedChosen());
        dashboard.setCursor(Cursor.getPredefinedCursor(busy ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
        if (message != null) dashboard.status.setText(message);
    }
    void showPlanSummary(String text) {
        if (!text.isEmpty()) dashboard.status.setText(text);
    }
    void showError(Throwable ex) {
        String message = ex.getMessage() == null ? ex.toString() : ex.getMessage();
        dashboard.status.setText(message);
        if (dashboard.mode == Mode.EVENTS) {
            dashboard.eventInfo.setText("Chưa áp dụng sự kiện");
            dashboard.eventResult.setText(message);
        }
        if (!GraphicsEnvironment.isHeadless())
            JOptionPane.showMessageDialog(this, message, "Lỗi", JOptionPane.WARNING_MESSAGE);
    }

    private static int parse(String text) {
        String[] p = text.trim().split(":", -1);
        if (p.length != 2 && p.length != 3)
            throw new IllegalArgumentException("Nhập HH:mm hoặc HH:mm:ss");
        int h = Integer.parseInt(p[0]), m = Integer.parseInt(p[1]);
        int s = p.length == 3 ? Integer.parseInt(p[2]) : 0;
        if (h < 0 || h > 47 || m < 0 || m >= 60 || s < 0 || s >= 60)
            throw new IllegalArgumentException("Giờ không hợp lệ");
        return h * 3600 + m * 60 + s;
    }

    public static void main(String[] args) { App.main(args); }

    /**
     * Nội dung độc lập với JFrame để có thể test/render headless.
     * Controller và DTO của các role không thay đổi.
     */
    static final class Dashboard extends JPanel {
        private Controller controller;
        private final MapPanel map = new MapPanel();
        private final TimelinePanel timeline = new TimelinePanel();
        private final TimelinePanel compactTimeline = new TimelinePanel(true);
        private final SeatPanel seat = new SeatPanel();
        private final CardLayout cards = new CardLayout();
        private final JPanel right = new JPanel(cards);
        private final JPanel list = new JPanel();
        private final JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        private final JPanel detailRows = new JPanel();
        private final JLabel rightTitle = Palette.label("", Palette.BOLD.deriveFont(17f), Palette.TEXT);
        private final JLabel rightSubtitle = Palette.label("", Palette.SMALL, Palette.MUTED);
        private final JLabel mapSubtitle = Palette.label("Chưa có mạng lưới", Palette.SMALL, Palette.MUTED);
        private final JLabel selectedLabel = Palette.label("", Palette.SMALL.deriveFont(Font.BOLD), Palette.ACCENT);
        private final JLabel timelineTitle = Palette.label("Dòng thời gian", Palette.BOLD.deriveFont(14f), Palette.TEXT);
        private final JLabel timelineDuration = Palette.label("", Palette.SMALL.deriveFont(Font.BOLD), Palette.ACCENT);
        private final JLabel detailTitle = Palette.label("Chi tiết hành trình", Palette.BOLD, Palette.TEXT);
        private final JLabel detailDuration = Palette.label("", Palette.SMALL.deriveFont(Font.BOLD), Palette.ACCENT);
        private final JLabel context = Palette.label("Chọn kịch bản để bắt đầu", Palette.SMALL, Palette.MUTED);
        private final JLabel source = Palette.label("Chưa nạp dữ liệu", Palette.SMALL.deriveFont(Font.BOLD), Palette.ACCENT);
        private final JLabel status = Palette.label("Chưa có bản đồ", Palette.SMALL, Palette.MUTED);
        private final JLabel eventInfo = Palette.label("Chưa có kết quả điều độ.", Palette.NORMAL, Palette.TEXT);
        private final PlaceholderField search = new PlaceholderField("Tìm theo ID hành khách...");
        private final JComboBox<String> scenario = new JComboBox<>(new String[]{
                "Sinh thành phố (lưới)", "Demo thủ công (5 khách)", Options.SPEC_SCENARIO});
        private final JComboBox<String> planner = new JComboBox<>(new String[]{
                "FIFO", "Hardest-first", "Branch & Bound"});
        private final JComboBox<String> window = new JComboBox<>(new String[]{
                "Cao điểm 07:00–08:00", "Cuối ngày 09:00–09:25"});
        private final JSpinner seed = spinner(7,1,99999);
        private final JSpinner stops = spinner(100,50,300);
        private final JSpinner capacity = spinner(2,1,60);
        private final JSpinner requests = spinner(30,1,200);
        private final JComboBox<String> eventType = new JComboBox<>(new String[]{
                "DELAY_TRIP", "CLOSE_STOP", "REOPEN_STOP", "NEW_REQUEST"});
        private final JTextField eventTime = new JTextField("07:15:00"), ready = new JTextField("07:15:00");
        private final JSpinner trip = spinner(1,0,99999), stopIndex = spinner(0,0,99999), delay = spinner(5,1,180);
        private final JSpinner stop = spinner(1,0,99999), origin = spinner(1,0,99999), dest = spinner(5,0,99999);
        private final JTextArea eventResult = new JTextArea(7,24);
        private final DefaultTableModel comparison = new DefaultTableModel(
                new String[]{"Planner","Phục vụ","Chờ TB (ph)","Đi TB (ph)","ms"},0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        private final Map<Mode,JButton> nav = new EnumMap<>(Mode.class);
        private final JLabel[] metricValues = new JLabel[4];
        private final Map<JComponent,JPanel> optionSwitcher = new LinkedHashMap<>();
        private final Map<JComponent,JLabel> demoOptionLabels = new LinkedHashMap<>();
        private MapData data;
        private List<JourneyView> journeys = List.of();
        private List<SeatRow> seats = List.of();
        private Set<Integer> affected = Set.of(), closed = Set.of();
        private Mode mode = Mode.MAP;
        private int selected = -1, selectedTrip = -1, simTime = -1;
        private boolean demo;
        private String loadedScenario;
        private JButton generateButton;
        private JButton fileEventButton;
        private boolean busy;

        void setController(Controller controller) { this.controller = controller; }

        Dashboard() {
            super(new BorderLayout());
            setBackground(Palette.BG);
            add(header(), BorderLayout.NORTH);
            JPanel workspace = new Workspace();
            workspace.setOpaque(false);
            workspace.setBorder(new EmptyBorder(5,12,4,12));
            JPanel top = new JPanel();
            top.setOpaque(false);
            top.setLayout(new BoxLayout(top,BoxLayout.Y_AXIS));
            top.add(heading());
            top.add(Box.createVerticalStrut(5));
            top.add(toolbar());
            workspace.add(top,BorderLayout.NORTH);
            workspace.add(content(),BorderLayout.CENTER);
            JPanel foot = new JPanel(new BorderLayout());
            foot.setOpaque(false);
            foot.add(status);
            foot.add(Palette.label("A18 · Many-to-Many Bus Journey and Seat Planner",
                    Palette.SMALL,Palette.MUTED), BorderLayout.EAST);
            workspace.add(foot,BorderLayout.SOUTH);
            JScrollPane workspaceScroll = Palette.scroll(workspace);
            workspaceScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            workspaceScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
            workspaceScroll.getViewport().setBackground(Palette.BG);
            add(workspaceScroll);
            timeline.setOnSelect(this::selectJourney);
            seat.setOnSelect(id -> { selectedTrip = id; refreshView(); });
            map.setOnStopClicked(id -> stop.setValue(id));
            scenario.addActionListener(e -> updateOptions());
            planner.addActionListener(e -> updateContext());
            window.addActionListener(e -> updateContext());
            updateOptions();
            setMode(Mode.MAP);
            refreshList();
            refreshView();
        }

        private static JSpinner spinner(int value,int min,int max) {
            JSpinner s = new JSpinner(new SpinnerNumberModel(value,min,max,1));
            s.setFont(Palette.NORMAL);
            s.setPreferredSize(new Dimension(64,31));
            return s;
        }
        private static int val(JSpinner s) {
            try { s.commitEdit(); }
            catch (java.text.ParseException e) { throw new IllegalArgumentException("Giá trị số không hợp lệ."); }
            return ((Number)s.getValue()).intValue();
        }
        private JButton btn(String text,boolean primary,Runnable action) {
            JButton b = Palette.button(text,primary);
            b.addActionListener(e -> {
                if (busy) return;
                try { action.run(); }
                catch (RuntimeException ex) {
                    String message = ex.getMessage() == null ? "Thao tác không thành công." : ex.getMessage();
                    status.setText(message);
                    if (!GraphicsEnvironment.isHeadless())
                        JOptionPane.showMessageDialog(this,message,"Lỗi",JOptionPane.WARNING_MESSAGE);
                }
            });
            return b;
        }
        private static JPanel transparent(LayoutManager layout) {
            JPanel p = new JPanel(layout);
            p.setOpaque(false);
            return p;
        }
        private static JPanel vertical() {
            JPanel p = new JPanel();
            p.setOpaque(false);
            p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
            return p;
        }
        private static JPanel titleBlock(JLabel title,JLabel subtitle) {
            JPanel p = transparent(new BorderLayout(0,3));
            p.add(title,BorderLayout.NORTH);
            p.add(subtitle,BorderLayout.CENTER);
            return p;
        }
        private JPanel header() {
            JPanel p = new JPanel(new BorderLayout(16,0));
            p.setBackground(Palette.WHITE);
            p.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0,0,1,0,Palette.GRID),
                    new EmptyBorder(5,12,5,12)));
            JPanel brand = transparent(new BorderLayout(9,0));
            JLabel icon = new JLabel(new BusIcon());
            brand.add(icon,BorderLayout.WEST);
            brand.add(titleBlock(Palette.label("TRANSIT OPS",Palette.BOLD.deriveFont(15f),Palette.TEXT),
                    Palette.label("Bus Journey Planner",Palette.SMALL,Palette.MUTED)));
            p.add(brand,BorderLayout.WEST);
            JPanel tabs = transparent(new GridLayout(1,0,5,0));
            String[] shortTitles = {"Bản đồ","Hành trình","Ghế theo đoạn","Dòng thời gian","So sánh","Sự kiện & điều độ"};
            for (Mode m:Mode.values()) {
                JButton b = btn(shortTitles[m.ordinal()],false,()->setMode(m));
                b.setToolTipText(title(m));
                b.setBorder(new EmptyBorder(5,4,5,4));
                nav.put(m,b);
                tabs.add(b);
            }
            p.add(tabs);
            return p;
        }
        private JPanel heading() {
            JPanel p = transparent(new BorderLayout(8,0));
            p.add(context);
            source.setOpaque(true);
            source.setBackground(Palette.SELECT);
            source.setBorder(new EmptyBorder(2,7,2,7));
            JPanel end = transparent(new FlowLayout(FlowLayout.RIGHT,0,0));
            end.add(source);
            p.add(end,BorderLayout.EAST);
            return p;
        }
        private static JPanel field(String label,JComponent component) {
            JPanel p = transparent(new BorderLayout(0,2));
            p.add(Palette.label(label,Palette.SMALL.deriveFont(Font.BOLD),Palette.MUTED),BorderLayout.NORTH);
            p.add(component);
            return p;
        }
        private JPanel toolbar() {
            JPanel p = Palette.card(new BorderLayout(0,4),6);
            JPanel opts = transparent(new GridBagLayout());
            String[] names={"Kịch bản","Planner","Seed","Trạm","Ghế/chuyến","Yêu cầu","Khung giờ"};
            JComponent[] fields={scenario,planner,seed,stops,capacity,requests,window};
            int[] widths={180,130,66,66,78,74,178};
            for (int i=0;i<fields.length;i++) {
                fields[i].setPreferredSize(new Dimension(widths[i],25));
                fields[i].setMinimumSize(new Dimension(i==0||i==1||i==6?100:52,24));
                GridBagConstraints c = new GridBagConstraints();
                c.gridx=i; c.weightx=widths[i]; c.fill=GridBagConstraints.HORIZONTAL;
                c.insets=new Insets(0,0,0,i==fields.length-1?0:8);
                JComponent editor = fields[i];
                if (i >= 2) {
                    JPanel switcher=transparent(new CardLayout());
                    switcher.setPreferredSize(new Dimension(widths[i],25));
                    JLabel readOnly=Palette.label("—",Palette.NORMAL,Palette.MUTED);
                    readOnly.setOpaque(true);readOnly.setBackground(Palette.INPUT);
                    readOnly.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(Palette.GRID),new EmptyBorder(2,6,2,6)));
                    readOnly.setToolTipText("Thông số demo cố định; không chỉnh được.");
                    switcher.add(editor,"WFC");
                    switcher.add(readOnly,"DEMO");
                    optionSwitcher.put(editor,switcher);
                    demoOptionLabels.put(editor,readOnly);
                    editor=switcher;
                }
                opts.add(field(names[i],editor),c);
            }
            p.add(opts,BorderLayout.NORTH);
            JPanel actions=transparent(new FlowLayout(FlowLayout.RIGHT,7,0));
            generateButton=btn("Sinh thành phố & tuyến",false,this::generate);
            actions.add(generateButton);
            actions.add(btn("Chạy mô phỏng",true,this::run));
            actions.add(btn("Tải lại kịch bản",false,this::reload));
            actions.add(btn("So sánh 3 planner",false,this::compare));
            for (Component item:actions.getComponents())
                if (item instanceof JButton) ((JButton)item).setBorder(new EmptyBorder(4,9,4,9));
            p.add(actions,BorderLayout.CENTER);
            return p;
        }
        /** Compact summary displayed inside the map, with live values from refreshMetrics(). */
        private JPanel metrics() {
            JPanel p=Palette.card(new GridBagLayout(),7);
            String[] names={"Tổng yêu cầu","Đã bố trí","Unserved","Tuyến xe"};
            Color[] colors={Palette.TEXT,Palette.GREEN,Palette.BAD,Palette.ACCENT};
            for (int i=0;i<names.length;i++) {
                GridBagConstraints label=new GridBagConstraints();
                label.gridx=0; label.gridy=i; label.weightx=1;
                label.anchor=GridBagConstraints.WEST;
                label.fill=GridBagConstraints.HORIZONTAL;
                label.insets=new Insets(2,0,2,10);
                p.add(Palette.label(names[i],Palette.SMALL,Palette.MUTED),label);
                GridBagConstraints value=new GridBagConstraints();
                value.gridx=1; value.gridy=i; value.anchor=GridBagConstraints.EAST;
                value.insets=new Insets(2,0,2,0);
                metricValues[i]=Palette.label("—",Palette.BOLD.deriveFont(14f),colors[i]);
                metricValues[i].setHorizontalAlignment(SwingConstants.RIGHT);
                // Reserve room for large request counts so the card stays stable.
                metricValues[i].setPreferredSize(new Dimension(29,18));
                p.add(metricValues[i],value);
            }
            return p;
        }

        private JPanel content() {
            JPanel left=transparent(new BorderLayout(0,6));
            JPanel mapCard=Palette.card(new BorderLayout(0,4),6);
            JPanel head=transparent(new BorderLayout(8,0));
            head.add(titleBlock(Palette.label("Bản đồ & mạng lưới",Palette.BOLD.deriveFont(17f),Palette.TEXT),mapSubtitle));
            JPanel tools=transparent(new FlowLayout(FlowLayout.RIGHT,4,0));
            tools.add(selectedLabel);
            JButton minus=btn("−",false,()->map.zoom(-1)); minus.setToolTipText("Thu nhỏ bản đồ");
            JButton plus=btn("+",false,()->map.zoom(1)); plus.setToolTipText("Phóng to bản đồ");
            JButton fit=btn("Vừa khung",false,map::resetZoom); fit.setToolTipText("Đặt lại mức zoom và vị trí");
            tools.add(minus); tools.add(plus); tools.add(fit);
            for (JButton b : new JButton[]{minus,plus,fit}) b.setBorder(new EmptyBorder(4,7,4,7));
            head.add(tools,BorderLayout.EAST);
            mapCard.add(head,BorderLayout.NORTH);
            map.setSummary(metrics());
            mapCard.add(map);
            legend.setOpaque(false);
            JScrollPane legendScroll=Palette.scroll(legend);
            legendScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
            legendScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            legendScroll.getViewport().setOpaque(false);
            mapCard.add(legendScroll,BorderLayout.SOUTH);
            left.add(mapCard);
            JPanel timelineCard=Palette.card(new BorderLayout(0,2),6);
            JPanel timelineHead=transparent(new BorderLayout());
            timelineHead.add(timelineTitle);
            timelineHead.add(timelineDuration,BorderLayout.EAST);
            timelineCard.add(timelineHead,BorderLayout.NORTH);
            timelineCard.add(compactTimeline);
            timelineCard.setPreferredSize(new Dimension(480,81));
            left.add(timelineCard,BorderLayout.SOUTH);
            JPanel side=Palette.card(new BorderLayout(0,6),8);
            side.add(titleBlock(rightTitle,rightSubtitle),BorderLayout.NORTH);
            right.setOpaque(false);
            right.add(journeyPanel(),Mode.JOURNEYS.name());
            right.add(Palette.scroll(seat),Mode.SEATS.name());
            right.add(Palette.scroll(timeline),Mode.TIMELINE.name());
            right.add(comparePanel(),Mode.COMPARE.name());
            right.add(eventPanel(),Mode.EVENTS.name());
            side.add(right);
            left.setMinimumSize(new Dimension(440,180));
            side.setMinimumSize(new Dimension(350,180));
            // Ưu tiên vùng bản đồ; vẫn kéo divider để mở rộng nội dung bên phải.
            JSplitPane split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,left,side) {
                private boolean initialLayout;
                @Override public void doLayout() {
                    if (!initialLayout && getWidth()>0) {
                        initialLayout=true;
                        int available=getWidth()-getDividerSize();
                        int target=Math.min((int)(available*.69),available-side.getMinimumSize().width);
                        setDividerLocation(Math.max(left.getMinimumSize().width,target));
                    }
                    super.doLayout();
                }
            };
            split.setContinuousLayout(true);
            split.setResizeWeight(.70);
            split.setDividerSize(7);
            split.setBorder(null);
            split.setOpaque(false);
            split.setBackground(Palette.BG);
            split.setOneTouchExpandable(false);
            left.setPreferredSize(new Dimension(920,400));
            side.setPreferredSize(new Dimension(395,400));
            JPanel p=transparent(new BorderLayout());
            p.add(split);
            return p;
        }

        private String title(Mode m) {
            switch(m) {
                case MAP:return "Bản đồ & mạng lưới";
                case JOURNEYS:return "Yêu cầu & hành trình";
                case SEATS:return "Ghế theo đoạn";
                case TIMELINE:return "Dòng thời gian";
                case COMPARE:return "So sánh planner";
                case EVENTS:return "Sự kiện & điều độ";
                default:throw new IllegalArgumentException("Unknown mode");
            }
        }

        private void updateOptions() {
            boolean wfc=generatedChosen();
            if (generateButton != null) generateButton.setText(specChosen() ? "Mở demo_spec.txt" : "Sinh thành phố & tuyến");
            if (fileEventButton != null) fileEventButton.setVisible(specChosen());
            for(JComponent c:new JComponent[]{seed,stops,capacity,requests,window}) {
                c.setEnabled(wfc);
                JPanel switcher=optionSwitcher.get(c);
                if(switcher!=null) ((CardLayout)switcher.getLayout()).show(switcher,wfc?"WFC":"DEMO");
            }
            updateDemoOptions();
            updateContext();
        }

        private void updateDemoOptions() {
            if (demoOptionLabels.isEmpty()) return;
            boolean loaded = data != null && Objects.equals(loadedScenario, scenario.getSelectedItem());
            demoOptionLabels.get(seed).setText("—");
            demoOptionLabels.get(stops).setText(loaded?""+data.network().stops.size():"—");
            demoOptionLabels.get(capacity).setText(loaded&&!data.network().trips.isEmpty()?
                    ""+data.network().trips.get(0).capacity:"—");
            demoOptionLabels.get(requests).setText(loaded?""+journeys.size():"—");
            demoOptionLabels.get(window).setText(specChosen() ? "Theo file" : "Cố định (demo)");
        }
        private void updateContext() {
            if(data==null) { context.setText("Chọn kịch bản và sinh thành phố để bắt đầu."); return; }
            // Không nhận các option mới là dữ liệu đã thực sự chạy.
            context.setText(demo?"Demo thủ công · dữ liệu mẫu cố định":specLoaded()?"Demo đề · scenarios/demo_spec.txt":"Mạng lưới đã nạp · chọn chức năng để xem kết quả");
        }
        private Options options() {
            return new Options((String)scenario.getSelectedItem(),(String)planner.getSelectedItem(),
                    val(seed),val(stops),val(capacity),val(requests),(String)window.getSelectedItem());
        }
        private boolean demoChosen(){return scenario.getSelectedIndex()==1;}
        private boolean generatedChosen(){return scenario.getSelectedIndex()==0;}
        private boolean specChosen(){return Options.SPEC_SCENARIO.equals(scenario.getSelectedItem());}
        private boolean specLoaded(){return Options.SPEC_SCENARIO.equals(loadedScenario);}
        private String stopLabel(int id){return specLoaded() ? data.network().stop(id).name : "S"+id;}
        private String tripLabel(int id){return specLoaded() ? data.network().trips.get(id).name : "T"+id;}
        private void unavailable(String name) {
            status.setText(name+" — chưa kết nối core. Hãy chọn Demo thủ công để xem GUI.");
        }
        private void generate() {
            if(demoChosen()) {
                demo=true;
                showScenario(DemoData.map(),DemoData.pending());
                status.setText("DEMO THỦ CÔNG · 20 trạm · 5 tuyến · 5 yêu cầu");
            } else if(controller!=null) {
                controller.generate(options());

            } else unavailable("Sinh thành phố");
        }
        private void requireMatchingScenario() {
            if(data==null||!Objects.equals(loadedScenario,scenario.getSelectedItem()))
                throw new IllegalStateException("Hãy sinh thành phố cho kịch bản đang chọn trước.");
        }
        private void run() {
            requireMatchingScenario();
            if(demo&&demoChosen()) {
                showResults(DemoData.result(),DemoData.seats(data));
                status.setText("DEMO TĨNH · Kết quả mẫu, không chạy planner");
                setMode(Mode.JOURNEYS);
            } else if(controller!=null) {
                controller.run(options());
                setMode(Mode.JOURNEYS);
            } else unavailable("Chạy mô phỏng");
        }
        private void reload() {
            if(demoChosen()) generate();
            else if(controller!=null) {requireMatchingScenario();controller.reload(options());}
            else unavailable("Tải lại");
        }
        private void compare() {
            requireMatchingScenario();
            setMode(Mode.COMPARE);
            if(!demoChosen()&&controller!=null) controller.compare(options());
            else {
                comparison.setRowCount(0);
                for (String p:new String[]{"FIFO","Hardest-first","Branch & Bound"})
                    comparison.addRow(new Object[]{p,"—","—","—","—"});
                unavailable("So sánh 3 planner");
            }
        }

        private JPanel journeyPanel() {
            JPanel p=transparent(new BorderLayout(0,8));
            search.setToolTipText("Tìm ID khách, ví dụ R1 hoặc 1");
            search.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Palette.GRID),new EmptyBorder(7,9,7,9)));
            search.setBackground(Palette.INPUT);
            p.add(search,BorderLayout.NORTH);
            list.setLayout(new BoxLayout(list,BoxLayout.Y_AXIS));
            list.setBackground(Palette.WHITE);
            JScrollPane scroll=Palette.scroll(list);
            scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            p.add(scroll);
            JPanel details=Palette.card(new BorderLayout(0,3),9);
            details.setBackground(Palette.INPUT);
            JPanel dh=transparent(new BorderLayout(4,0));
            dh.add(detailTitle);dh.add(detailDuration,BorderLayout.EAST);
            details.add(dh,BorderLayout.NORTH);
            detailRows.setLayout(new BoxLayout(detailRows,BoxLayout.Y_AXIS));
            detailRows.setBackground(Palette.INPUT);
            JScrollPane ds=Palette.scroll(detailRows);
            ds.getViewport().setBackground(Palette.INPUT);
            details.add(ds);
            details.setPreferredSize(new Dimension(300,104));
            p.add(details,BorderLayout.SOUTH);
            search.getDocument().addDocumentListener(new DocumentListener(){
                public void insertUpdate(DocumentEvent e){refreshList();}
                public void removeUpdate(DocumentEvent e){refreshList();}
                public void changedUpdate(DocumentEvent e){refreshList();}
            });
            return p;
        }

        private String tag(Status s) {
            switch(s) {
                case PENDING:return "Chưa xử lý";
                case SERVED:return "Đã bố trí";
                case REBOOKED:return "Đổi tuyến";
                case UNSERVED:return "Unserved";
                default:throw new IllegalArgumentException("Unknown status");
            }
        }
        private static Color tagColor(Status s) {
            return s==Status.UNSERVED?Palette.BAD:s==Status.PENDING?Palette.MUTED:Palette.GREEN;
        }
        private void refreshList() {
            list.removeAll();
            String q=search.getText().trim().toLowerCase(Locale.ROOT);
            int count=0;
            for(JourneyView j:journeys) {
                if(!q.isEmpty() && !j.name().toLowerCase(Locale.ROOT).contains(q)
                        && (specLoaded() || !("r"+j.id()).contains(q))) continue;
                count++;
                JButton row=btn("",false,()->{selectJourney(j.id());setMode(Mode.JOURNEYS);});
                row.setLayout(new BorderLayout(0,2));
                row.setBackground(j.id()==selected?Palette.SELECT:Palette.WHITE);
                row.setBorder(new EmptyBorder(4,9,4,9));
                JPanel head=transparent(new BorderLayout(3,0));
                head.add(Palette.label(j.name()+"   "+stopLabel(j.origin())+" → "+stopLabel(j.destination()),Palette.BOLD,Palette.TEXT));
                JLabel badge=Palette.label(tag(j.status()),Palette.SMALL.deriveFont(Font.BOLD),tagColor(j.status()));
                badge.setOpaque(true);
                badge.setBackground(j.status()==Status.UNSERVED?Palette.BAD_BG:
                        j.status()==Status.PENDING?Palette.INPUT:Palette.GOOD_BG);
                badge.setBorder(new EmptyBorder(2,6,2,6));
                head.add(badge,BorderLayout.EAST);
                row.add(head,BorderLayout.NORTH);
                JPanel sub=transparent(new BorderLayout(4,0));
                sub.add(Palette.label(Palette.time(j.ready())+" → "+Palette.time(j.arrival()),Palette.SMALL,Palette.MUTED));
                StringJoiner routes=new StringJoiner(" → ");
                for(LegView leg:j.legs()) routes.add(leg.ride()?leg.line():"Đi bộ");
                String line=j.status()==Status.UNSERVED?j.reason():routes.toString();
                // Giới hạn bề rộng hàng; toàn bộ chi tiết vẫn có thể xem bên dưới.
                if(line==null) line="";
                String shortLine=line.length()>22?line.substring(0,19)+"…":line;
                sub.add(Palette.label(shortLine,Palette.SMALL,tagColor(j.status())),BorderLayout.EAST);
                row.add(sub,BorderLayout.CENTER);
                row.setToolTipText("Xem hành trình "+j.name()+" · "+line);
                row.getAccessibleContext().setAccessibleName("Xem hành trình "+j.name());
                row.setAlignmentX(Component.LEFT_ALIGNMENT);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE,48));
                row.setPreferredSize(new Dimension(300,48));
                list.add(row);
                list.add(Box.createVerticalStrut(2));
            }
            if(count==0) {
                JLabel empty=Palette.label(journeys.isEmpty()?"Chưa có yêu cầu. Hãy sinh thành phố.":"Không tìm thấy khách.",
                        Palette.NORMAL,Palette.MUTED);
                empty.setBorder(new EmptyBorder(14,8,10,8));
                list.add(empty);
            }
            list.add(Box.createVerticalGlue());
            list.revalidate();list.repaint();
        }
        private String duration(JourneyView j) {
            if(j==null||!j.served())return "";
            int seconds=Math.max(0,j.arrival()-j.ready());
            return seconds/60+" phút"+(seconds%60==0?"":" "+seconds%60+" giây");
        }
        private void refreshDetails(JourneyView j) {
            detailRows.removeAll();
            detailTitle.setText(j==null?"Chi tiết hành trình":j.name()+" · Chi tiết hành trình");
            detailDuration.setText(duration(j));
            if(j==null||!j.served()) {
                JLabel l=Palette.label(j==null?"Chọn một yêu cầu để xem chi tiết.":
                        j.status()==Status.PENDING?"Yêu cầu chưa được xử lý.":"Lý do: "+j.reason(),
                        Palette.SMALL,j!=null&&j.status()==Status.UNSERVED?Palette.BAD:Palette.MUTED);
                l.setAlignmentX(Component.LEFT_ALIGNMENT);
                detailRows.add(l);
            } else {
                int cur=j.ready();
                for(LegView leg:j.legs()) {
                    if(leg.start()>cur) {
                        int wait=leg.start()-cur;
                        JLabel waiting=Palette.label("Chờ "+wait/60+" phút"+(wait%60==0?"":" "+wait%60+" giây")+
                                " · "+Palette.time(cur)+" – "+Palette.time(leg.start()),Palette.SMALL,Palette.MUTED);
                        waiting.setAlignmentX(Component.LEFT_ALIGNMENT);
                        detailRows.add(waiting);
                    }
                    JPanel r=transparent(new BorderLayout(6,0));
                    JLabel line=Palette.label(leg.ride()?leg.line():"Đi bộ",Palette.SMALL.deriveFont(Font.BOLD),
                            leg.ride()?Palette.route(leg.line()).darker():Palette.MUTED);
                    r.add(line,BorderLayout.WEST);
                    r.add(Palette.label(stopLabel(leg.fromStop())+" → "+stopLabel(leg.toStop())+
                            (leg.ride()?" · "+tripLabel(leg.tripId()):""),Palette.SMALL,Palette.TEXT));
                    r.add(Palette.label(Palette.time(leg.start())+"–"+Palette.time(leg.end()),Palette.SMALL,Palette.MUTED),BorderLayout.EAST);
                    r.setAlignmentX(Component.LEFT_ALIGNMENT);
                    r.setMaximumSize(new Dimension(Integer.MAX_VALUE,21));
                    detailRows.add(r);
                    cur=leg.end();
                }
                if(j.legs().isEmpty()) detailRows.add(Palette.label("Đã ở trạm đích.",Palette.SMALL,Palette.MUTED));
            }
            detailRows.revalidate();detailRows.repaint();
        }

        private JPanel comparePanel() {
            JPanel p=transparent(new BorderLayout(0,8));
            JTable table=new JTable(comparison);
            table.setRowHeight(34);table.setFillsViewportHeight(true);
            table.setShowVerticalLines(false);table.setGridColor(Palette.GRID);
            table.getTableHeader().setReorderingAllowed(false);
            table.getTableHeader().setFont(Palette.BOLD.deriveFont(11f));
            table.getTableHeader().setBackground(Palette.INPUT);
            table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            int[] widths={185,65,92,92,80};
            for(int i=0;i<widths.length;i++)table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            DefaultTableCellRenderer renderer=new DefaultTableCellRenderer();
            renderer.setHorizontalAlignment(SwingConstants.CENTER);
            for(int i=1;i<widths.length;i++)table.getColumnModel().getColumn(i).setCellRenderer(renderer);
            p.add(Palette.scroll(table));
            JLabel info=Palette.label("Cùng kịch bản · cùng dữ liệu đầu vào",Palette.SMALL,Palette.MUTED);
            p.add(info,BorderLayout.SOUTH);
            return p;
        }
        private JPanel eventPanel() {
            JPanel p=vertical();
            JPanel eventBox=Palette.card(new BorderLayout(0,8),9);
            eventBox.setBackground(Palette.INPUT);
            JPanel base=fields("Loại sự kiện",eventType,"Thời gian HH:mm:ss",eventTime);
            eventBox.add(base,BorderLayout.NORTH);
            JPanel dynamic=transparent(new CardLayout());
            dynamic.add(fields("Trip ID",trip,"Stop index (0-based)",stopIndex,"Trễ (phút)",delay),"DELAY_TRIP");
            dynamic.add(fields("Stop ID",stop),"CLOSE_STOP");
            dynamic.add(fields("Trạm đi",origin,"Trạm đến",dest,"Sẵn sàng HH:mm:ss",ready),"NEW_REQUEST");
            eventType.addActionListener(e->{
                String t=(String)eventType.getSelectedItem();
                ((CardLayout)dynamic.getLayout()).show(dynamic,t.equals("REOPEN_STOP")?"CLOSE_STOP":t);
            });
            eventBox.add(dynamic);
            JPanel eventActions=vertical();
            fileEventButton=btn("Áp dụng sự kiện từ demo_spec.txt",true,()->{
                requireMatchingScenario();
                if(controller==null) throw new IllegalStateException("Chưa kết nối core.");
                controller.nextScenarioEvent();
            });
            eventActions.add(fileEventButton);
            eventActions.add(btn("Áp dụng sự kiện",true,this::applyEvent));
            eventBox.add(eventActions,BorderLayout.SOUTH);
            JLabel eventHeading=Palette.label("Mô phỏng sự kiện",Palette.BOLD,Palette.TEXT);
            eventHeading.setAlignmentX(Component.LEFT_ALIGNMENT);eventBox.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(eventHeading);
            p.add(Box.createVerticalStrut(5));
            p.add(eventBox);
            p.add(Box.createVerticalStrut(13));
            JLabel resultHeading=Palette.label("Kết quả điều độ",Palette.BOLD,Palette.TEXT);
            resultHeading.setAlignmentX(Component.LEFT_ALIGNMENT);p.add(resultHeading);
            p.add(Box.createVerticalStrut(5));
            JPanel resultBox=Palette.card(new BorderLayout(0,5),8);
            resultBox.setBackground(Palette.INPUT);
            resultBox.add(eventInfo,BorderLayout.NORTH);
            eventResult.setEditable(false);eventResult.setLineWrap(true);eventResult.setWrapStyleWord(true);
            eventResult.setBackground(Palette.INPUT);
            resultBox.add(Palette.scroll(eventResult));
            resultBox.setAlignmentX(Component.LEFT_ALIGNMENT);p.add(resultBox);p.add(Box.createVerticalGlue());
            JPanel wrapper=transparent(new BorderLayout());
            wrapper.add(Palette.scroll(p));
            return wrapper;
        }
        private JPanel fields(Object... items) {
            JPanel p=transparent(new GridLayout(0,2,7,6));
            for(int i=0;i<items.length;i+=2) {
                p.add(Palette.label((String)items[i],Palette.SMALL,Palette.TEXT));
                p.add((JComponent)items[i+1]);
            }
            return p;
        }
        private void applyEvent() {
            requireMatchingScenario();
            String type=(String)eventType.getSelectedItem();
            EventInput input=new EventInput(type,parse(eventTime.getText()),val(trip),val(stopIndex),
                    Math.multiplyExact(val(delay),60),val(stop),val(origin),val(dest),
                    type.equals("NEW_REQUEST")?parse(ready.getText()):-1);
            if(!demoChosen()&&controller!=null) controller.event(input);
            else {
                eventInfo.setText("Chưa áp dụng vào mạng lưới");
                eventResult.setText("Đã nhập: "+type+" lúc "+Palette.time(input.time())+
                        ".\nDemo tĩnh: không có kết quả replan thật. Hãy sinh kịch bản thật.");
            }
        }

        void showScenario(MapData data,List<JourneyView> pending) {
            this.data=Objects.requireNonNull(data);
            loadedScenario=(String)scenario.getSelectedItem();
            journeys=List.copyOf(pending);
            seats=List.of();affected=Set.of();closed=Set.of();
            selected=-1;selectedTrip=-1;simTime=-1;
            comparison.setRowCount(0);eventInfo.setText("Chưa có kết quả điều độ.");eventResult.setText(specLoaded()?"Sau khi chạy mô phỏng, bấm Áp dụng sự kiện từ demo_spec.txt.":"");
            map.setMapData(data);updateLegend();
            Map<Integer,String> stopNames = new HashMap<>();
            if (specLoaded()) for (var s : data.network().stops) stopNames.put(s.id,s.name);
            seat.setStopNames(stopNames);
            status.setText("Đã nạp kịch bản · "+pending.size()+" yêu cầu");
            refreshList();refreshView();
        }
        void updateMapData(MapData data) {
            this.data=Objects.requireNonNull(data);
            map.setMapData(data);updateLegend();refreshView();
        }
        private void updateLegend() {
            legend.removeAll();
            if(data!=null) {
                for(String line:GuiAdapter.lines(data.network())) {
                    JLabel label=Palette.label(line,Palette.SMALL.deriveFont(Font.BOLD),Palette.TEXT);
                    label.setIcon(new LineIcon(Palette.route(line)));
                    legend.add(label);
                }
                legend.add(Palette.label("○ Trạm dừng",Palette.SMALL,Palette.MUTED));
            }
            legend.revalidate();legend.repaint();
        }
        void showResults(List<JourneyView> result,List<SeatRow> rows) {
            journeys=List.copyOf(result);seats=List.copyOf(rows);
            if(journeys.stream().noneMatch(j->j.id()==selected))
                selected=journeys.isEmpty()?-1:journeys.get(0).id();
            if(seats.stream().noneMatch(r->r.tripId()==selectedTrip)) {
                JourneyView j=selectedJourney();
                selectedTrip=j==null?-1:j.legs().stream().filter(LegView::ride).mapToInt(LegView::tripId).findFirst().orElse(-1);
                if(selectedTrip==-1) selectedTrip=seats.stream().filter(r->r.occupied().stream().anyMatch(n->n>0))
                        .mapToInt(SeatRow::tripId).findFirst().orElse(-1);
            }
            status.setText("Phục vụ: "+journeys.stream().filter(JourneyView::served).count()+"/"+journeys.size());
            refreshList();refreshView();
        }
        void showComparison(List<Comparison> rows) {
            comparison.setRowCount(0);
            for(Comparison r:rows)comparison.addRow(new Object[]{r.planner(),r.served()+"/"+r.total(),
                    String.format(Locale.ROOT,"%.2f",r.waitMinutes()),String.format(Locale.ROOT,"%.2f",r.travelMinutes()),String.format(Locale.ROOT,"%.2f",r.millis())});
        }
        void showEventResult(EventResult r) {
            affected=r.affected();closed=r.closedStops();simTime=r.time();
            comparison.setRowCount(0);
            eventInfo.setText("Bị ảnh hưởng: "+affected.size());
            eventResult.setText(r.message()+"\nRequest ID: "+affected);
            refreshView();
        }
        private JourneyView selectedJourney() {
            return journeys.stream().filter(j->j.id()==selected).findFirst().orElse(null);
        }
        void selectJourney(int id) {
            selected=id;
            JourneyView j=selectedJourney();
            selectedTrip=j==null?-1:j.legs().stream().filter(LegView::ride).mapToInt(LegView::tripId).findFirst().orElse(-1);
            refreshList();refreshView();
        }
        void setMode(Mode m) {
            mode=m;
            Mode content=m==Mode.MAP?Mode.JOURNEYS:m;
            cards.show(right,content.name());
            rightTitle.setText(title(content));
            for(Map.Entry<Mode,JButton> e:nav.entrySet()) {
                e.getValue().setBackground(e.getKey()==m?Palette.SELECT:Palette.WHITE);
                e.getValue().setForeground(e.getKey()==m?Palette.ACCENT:Palette.MUTED);
                e.getValue().getAccessibleContext().setAccessibleDescription(e.getKey()==m?"Đang chọn":"");
            }
            refreshView();
        }
        private void refreshView() {
            JourneyView j=selectedJourney();
            map.setView(mode,j,journeys,seats,selectedTrip,affected,closed);
            timeline.setData(journeys,selected,simTime);
            compactTimeline.setData(journeys,selected,simTime);
            seat.setData(seats,j,selectedTrip);
            selectedLabel.setText(mode==Mode.SEATS&&selectedTrip>=0?tripLabel(selectedTrip):
                    (mode==Mode.JOURNEYS||mode==Mode.TIMELINE)&&j!=null?j.name()+" đang chọn":"");
            timelineTitle.setText(j==null?"Dòng thời gian":"Dòng thời gian · "+j.name());
            timelineDuration.setText(duration(j));
            refreshDetails(j);refreshMetrics();updateDemoOptions();updateContext();
        }
        private void refreshMetrics() {
            long served=journeys.stream().filter(JourneyView::served).count();
            long failed=journeys.stream().filter(j->j.status()==Status.UNSERVED).count();
            long pending=journeys.size()-served-failed;
            int totalStops=data==null?0:data.network().stops.size();
            int totalLines=data==null?0:GuiAdapter.lines(data.network()).size();
            metricValues[0].setText(data==null?"—":""+journeys.size());
            metricValues[1].setText(data==null?"—":""+served);
            metricValues[2].setText(data==null?"—":""+failed);
            metricValues[3].setText(data==null?"—":""+totalLines);
            metricValues[0].setToolTipText(data==null?"":pending+" chờ xử lý");
            metricValues[1].setToolTipText(journeys.isEmpty()?"":Math.round(served*100.0/journeys.size())+"% yêu cầu");
            metricValues[2].setToolTipText(data==null?"":"Không phục vụ");
            metricValues[3].setToolTipText(data==null?"":totalStops+" trạm");
            mapSubtitle.setText(data==null?"Chưa có mạng lưới":totalStops+" trạm · "+totalLines+" tuyến xe buýt"+(data.roads().isEmpty()&&data.routePaths().isEmpty()?" · sơ đồ tuyến":""));
            source.setText(data==null?"Chưa nạp dữ liệu":demo?"Dữ liệu minh họa":"Dữ liệu kịch bản");
            switch(mode) {
                case SEATS:rightSubtitle.setText("Số ghế đã đặt / sức chứa");break;
                case TIMELINE:rightSubtitle.setText("Chọn một hàng để xem hành trình trên bản đồ");break;
                case COMPARE:rightSubtitle.setText("So sánh ba phương án lập hành trình");break;
                case EVENTS:rightSubtitle.setText("Mô phỏng sự kiện và kết quả điều độ");break;
                default:rightSubtitle.setText(journeys.size()+" yêu cầu · "+served+" đã bố trí");
            }
        }
        void startDemo(){scenario.setSelectedIndex(1);generate();run();}

        @Override public void paint(Graphics graphics) {
            Graphics2D g=(Graphics2D)graphics.create();
            Palette.quality(g);
            super.paint(g);
            g.dispose();
        }
    }

    /** Màn hình thấp vẫn có thể cuộn, tránh ép bản đồ và danh sách xuống 0px. */
    private static final class Workspace extends JPanel implements Scrollable {
        Workspace(){super(new BorderLayout(0,6));}
        @Override public Dimension getPreferredSize(){
            return new Dimension(1000,Math.max(610,super.getPreferredSize().height));
        }
        public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
        public int getScrollableUnitIncrement(Rectangle visible,int orientation,int direction){return 24;}
        public int getScrollableBlockIncrement(Rectangle visible,int orientation,int direction){return Math.max(24,visible.height-40);}
        public boolean getScrollableTracksViewportWidth(){return true;}
        public boolean getScrollableTracksViewportHeight(){return getParent() instanceof JViewport && getParent().getHeight()>=getPreferredSize().height;}
    }

    private static final class PlaceholderField extends JTextField {
        private final String hint;
        PlaceholderField(String hint){this.hint=hint;}
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if(getText().isEmpty()&&!isFocusOwner()) {
                Graphics2D g=(Graphics2D)graphics.create();Palette.quality(g);
                g.setColor(Palette.MUTED);g.setFont(Palette.SMALL);
                g.drawString(hint,getInsets().left,(getHeight()+g.getFontMetrics().getAscent()-g.getFontMetrics().getDescent())/2);
                g.dispose();
            }
        }
    }
    private static final class LineIcon implements Icon {
        private final Color color;
        LineIcon(Color color){this.color=color;}
        public int getIconWidth(){return 21;}
        public int getIconHeight(){return 12;}
        public void paintIcon(Component c,Graphics g,int x,int y){
            Graphics2D gg=(Graphics2D)g.create();Palette.quality(gg);gg.setColor(color);
            gg.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            gg.drawLine(x+2,y+6,x+18,y+6);gg.dispose();
        }
    }
    private static final class BusIcon implements Icon {
        public int getIconWidth(){return 38;}
        public int getIconHeight(){return 38;}
        public void paintIcon(Component c,Graphics graphics,int x,int y) {
            Graphics2D g=(Graphics2D)graphics.create();g.translate(x,y);Palette.quality(g);
            g.setColor(Palette.ACCENT);g.fillRoundRect(0,0,38,38,11,11);
            g.setColor(Palette.WHITE);g.setStroke(new BasicStroke(1.7f));
            g.drawRoundRect(10,8,18,20,5,5);g.drawLine(10,17,28,17);
            g.fillOval(13,21,3,3);g.fillOval(22,21,3,3);
            g.drawLine(13,28,13,31);g.drawLine(25,28,25,31);g.dispose();
        }
    }
}
