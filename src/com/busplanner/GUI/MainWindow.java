
package src.com.busplanner.GUI;

// import gui.GuiData.*;
import src.com.busplanner.model.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.DefaultTableModel;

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
    }

    private Controller controller;

    private final MapPanel map = new MapPanel();
    private final TimelinePanel timeline = new TimelinePanel();
    private final SeatPanel seat = new SeatPanel();

    private final CardLayout cards = new CardLayout();

    private final JPanel right = new JPanel(cards);
    private final JPanel list = new JPanel();

    private final JPanel legend = new JPanel(
            new FlowLayout(FlowLayout.LEFT, 6, 0)
    );

    private final JLabel rightTitle = new JLabel();

    private final JLabel status =
            new JLabel("Chưa có bản đồ");

    private final JLabel eventInfo =
            new JLabel("Chưa có kết quả điều độ.");

    private final JTextField search = new JTextField();


    private final JComboBox<String> scenario =
            new JComboBox<>(new String[]{
                    "WFC - sinh thành phố",
                    "Demo thủ công (5 khách)"
            });

    private final JComboBox<String> planner =
            new JComboBox<>(new String[]{
                    "FIFO",
                    "Hardest-first",
                    "Branch & Bound"
            });

    private final JComboBox<String> window =
            new JComboBox<>(new String[]{
                    "Cao điểm 07:00–08:00",
                    "Cuối ngày 09:00–09:25"
            });

    private final JSpinner seed = spinner(7, 1, 99999);
    private final JSpinner stops = spinner(100, 50, 300);
    private final JSpinner capacity = spinner(2, 1, 60);
    private final JSpinner requests = spinner(30, 1, 200);


    private final DefaultTableModel comparison =
            new DefaultTableModel(
                    new String[]{
                            "Planner",
                            "Phục vụ",
                            "Chờ TB (ph)",
                            "Đi TB (ph)",
                            "ms"
                    },
                    0
            ) {

                @Override
                public boolean isCellEditable(int r, int c) {
                    return false;
                }
            };


    private final JComboBox<String> eventType =
            new JComboBox<>(new String[]{
                    "DELAY_TRIP",
                    "CLOSE_STOP",
                    "REOPEN_STOP",
                    "NEW_REQUEST"
            });

    private final JTextField eventTime =
            new JTextField("07:15:00");

    private final JTextField ready =
            new JTextField("07:15:00");

    private final JSpinner trip = spinner(1, 0, 99999);
    private final JSpinner stopIndex = spinner(0, 0, 99999);
    private final JSpinner delay = spinner(5, 1, 180);

    private final JSpinner stop = spinner(1, 0, 99999);
    private final JSpinner origin = spinner(1, 0, 99999);
    private final JSpinner dest = spinner(5, 0, 99999);

    private final JTextArea eventResult =
            new JTextArea(7, 24);


    private final Map<Mode, JButton> nav =
            new EnumMap<>(Mode.class);

    private MapData data;

    private List<Journey> journeys = List.of();
    private List<SeatRow> seats = List.of();

    private Set<Integer> affected = Set.of();
    private Set<Integer> closed = Set.of();

    private Mode mode = Mode.MAP;

    private int selected = -1;
    private int selectedTrip = -1;
    private int simTime = -1;

    private boolean demo = false;


    public MainWindow() {

        super("A18 | Bus Journey & Seat Planner");

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 640));

        Dimension screen =
                Toolkit.getDefaultToolkit().getScreenSize();

        setSize(
                Math.min(1400, screen.width - 30),
                Math.min(850, screen.height - 60)
        );

        setLocationRelativeTo(null);



        JPanel root = new JPanel(new BorderLayout(0, 0));

        root.setBackground(Palette.BG);

        setContentPane(root);


        JPanel top = new JPanel(new BorderLayout());

        top.add(header(), BorderLayout.NORTH);
        top.add(toolbar(), BorderLayout.CENTER);

        root.add(top, BorderLayout.NORTH);


        JPanel mapSide = new JPanel(new BorderLayout(0, 8));

        mapSide.setBackground(Palette.WHITE);
        mapSide.setBorder(new EmptyBorder(10, 12, 10, 10));

        JPanel mapHead = new JPanel(new BorderLayout());

        mapHead.setOpaque(false);

        JLabel title = new JLabel("Bản đồ & Mạng lưới");

        title.setFont(Palette.BOLD.deriveFont(17f));

        mapHead.add(title);


        JPanel zoom = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 4, 0)
        );

        zoom.setOpaque(false);

        zoom.add(btn("−", false, () -> map.zoom(-1)));
        zoom.add(btn("+", false, () -> map.zoom(1)));

        mapHead.add(zoom, BorderLayout.EAST);

        mapSide.add(mapHead, BorderLayout.NORTH);
        mapSide.add(map);

        legend.setOpaque(false);

        mapSide.add(legend, BorderLayout.SOUTH);


        JPanel side = new JPanel(new BorderLayout(0, 10));

        side.setBackground(Palette.WHITE);
        side.setBorder(new EmptyBorder(12, 12, 10, 12));

        rightTitle.setFont(Palette.BOLD.deriveFont(17f));

        side.add(rightTitle, BorderLayout.NORTH);
        side.add(right);

        right.setBackground(Palette.WHITE);

        right.add(
                journeyPanel(),
                Mode.JOURNEYS.name()
        );

        right.add(
                new JScrollPane(seat),
                Mode.SEATS.name()
        );

        right.add(
                new JScrollPane(timeline),
                Mode.TIMELINE.name()
        );

        right.add(
                comparePanel(),
                Mode.COMPARE.name()
        );

        right.add(
                eventPanel(),
                Mode.EVENTS.name()
        );


        // ---------- Chia màn hình thành hai phần ----------

        JSplitPane split = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                mapSide,
                side
        );

        split.setResizeWeight(0.52);
        split.setDividerSize(7);
        split.setBorder(new EmptyBorder(8, 10, 8, 10));

        root.add(split);

        SwingUtilities.invokeLater(
                () -> split.setDividerLocation(0.52)
        );


        JPanel foot = new JPanel(new BorderLayout());

        foot.setBackground(Palette.HEADER);
        foot.setBorder(new EmptyBorder(9, 15, 9, 15));

        status.setForeground(Palette.WHITE);

        foot.add(status);

        root.add(foot, BorderLayout.SOUTH);


        timeline.setOnSelect(this::selectJourney);

        seat.setOnSelect(id -> {

            selectedTrip = id;

            refreshView();
        });

        map.setOnStopClicked(id -> stop.setValue(id));


        scenario.addActionListener(e -> updateOptions());

        updateOptions();

        setMode(Mode.MAP);

        refreshList();
    }



    public void setController(Controller controller) {

        this.controller = controller;
    }


    private static JSpinner spinner(
            int value,
            int min,
            int max
    ) {

        return new JSpinner(
                new SpinnerNumberModel(value, min, max, 1)
        );
    }


    private static int val(JSpinner s) {

        return ((Number) s.getValue()).intValue();
    }


    private JButton btn(
            String text,
            boolean primary,
            Runnable r
    ) {

        JButton b = Palette.button(text, primary);

        b.addActionListener(e -> {

            try {

                r.run();

            } catch (RuntimeException ex) {

                JOptionPane.showMessageDialog(
                        this,
                        ex.getMessage(),
                        "Lỗi",
                        JOptionPane.WARNING_MESSAGE
                );
            }
        });

        return b;
    }


    private JPanel header() {

        JPanel p = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 8, 8)
        );

        p.setBackground(Palette.HEADER);

        JLabel name = new JLabel("  TRANSIT OPS  ");

        name.setForeground(Palette.WHITE);
        name.setFont(Palette.BOLD.deriveFont(19f));

        p.add(name);

        for (Mode m : Mode.values()) {

            JButton b = btn(
                    title(m),
                    false,
                    () -> setMode(m)
            );

            b.setFont(
                    Palette.SMALL.deriveFont(Font.BOLD, 12f)
            );

            nav.put(m, b);

            p.add(b);
        }

        return p;
    }


    private String title(Mode m) {

        return switch (m) {

            case MAP -> "Bản đồ & Mạng lưới";

            case JOURNEYS -> "Yêu cầu & Hành trình";

            case SEATS -> "Ghế theo đoạn";

            case TIMELINE -> "Dòng thời gian";

            case COMPARE -> "So sánh";

            case EVENTS -> "Sự kiện động & Điều độ";
        };
    }


    private JPanel toolbar() {

        JPanel p = new JPanel(new BorderLayout(8, 0));

        p.setBackground(Palette.WHITE);
        p.setBorder(new EmptyBorder(6, 10, 6, 10));

        JPanel opts = new JPanel();

        opts.setOpaque(false);

        opts.setLayout(
                new BoxLayout(opts, BoxLayout.Y_AXIS)
        );


        // Hàng 1: Kịch bản, planner và sức chứa

        JPanel r1 = flow();

        r1.add(new JLabel("Kịch bản:"));
        r1.add(scenario);

        r1.add(new JLabel("Planner:"));
        r1.add(planner);

        r1.add(new JLabel("Ghế/chuyến:"));
        r1.add(capacity);

        opts.add(r1);


        // Hàng 2: Cấu hình WFC

        JPanel r2 = flow();

        r2.add(new JLabel("WFC Seed:"));
        r2.add(seed);

        r2.add(new JLabel("Trạm:"));
        r2.add(stops);

        r2.add(new JLabel("Yêu cầu:"));
        r2.add(requests);

        r2.add(window);

        r2.add(
                btn(
                        "Sinh thành phố & tuyến",
                        true,
                        this::generate
                )
        );

        opts.add(r2);

        p.add(opts);


        // Các nút điều khiển chính

        JPanel actions = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 5, 4)
        );

        actions.setOpaque(false);

        actions.add(
                btn("Chạy mô phỏng", true, this::run)
        );

        actions.add(
                btn("Tải lại kịch bản", false, this::reload)
        );

        actions.add(
                btn("So sánh 3 planner", false, this::compare)
        );

        p.add(actions, BorderLayout.EAST);

        return p;
    }


    private JPanel flow() {

        JPanel p = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 7, 4)
        );

        p.setOpaque(false);

        return p;
    }


    private void updateOptions() {

        boolean wfc = scenario.getSelectedIndex() == 0;

        JComponent[] components = {
                seed,
                stops,
                capacity,
                requests,
                window
        };

        for (JComponent c : components) {

            c.setEnabled(wfc);
        }
    }


    private Options options() {

        return new Options(
                (String) scenario.getSelectedItem(),
                (String) planner.getSelectedItem(),
                val(seed),
                val(stops),
                val(capacity),
                val(requests),
                (String) window.getSelectedItem()
        );
    }


    private boolean demoChosen() {

        return scenario.getSelectedIndex() == 1;
    }


    private void unavailable(String name) {

        status.setText(
                name
                        + " — chưa kết nối core. "
                        + "Có thể chọn Demo thủ công để xem GUI."
        );
    }


    // Sinh thành phố
    private void generate() {

        if (demoChosen()) {

            demo = true;

            showScenario(
                    DemoData.map(),
                    DemoData.pending()
            );

            status.setText(
                    "DEMO THỦ CÔNG • 20 trạm • 5 tuyến "
                            + "• 5 yêu cầu • không phải WFC"
            );

        } else if (controller != null) {

            demo = false;

            controller.generate(options());

        } else {

            unavailable("Sinh WFC");
        }
    }


    // Chạy mô phỏng
    private void run() {

        if (demo && demoChosen() && data != null) {

            showResults(
                    DemoData.result(),
                    DemoData.seats(data)
            );

            status.setText(
                    "DEMO TĨNH • 4/5 khách "
                            + "• kết quả mẫu, không chạy planner"
            );

            setMode(Mode.JOURNEYS);

        } else if (!demoChosen() && controller != null) {

            controller.run(options());

        } else {

            unavailable("Chạy mô phỏng");
        }
    }


    // Tải lại kịch bản
    private void reload() {

        if (demoChosen()) {

            generate();

        } else if (controller != null) {

            controller.reload(options());

        } else {

            unavailable("Tải lại");
        }
    }


    // So sánh các planner
    private void compare() {

        setMode(Mode.COMPARE);

        if (!demoChosen() && controller != null) {

            controller.compare(options());

        } else {

            comparison.setRowCount(0);

            String[] planners = {
                    "FIFO",
                    "Hardest-first",
                    "Branch & Bound"
            };

            for (String p : planners) {

                comparison.addRow(new Object[]{
                        p, "—", "—", "—", "—"
                });
            }

            unavailable("So sánh 3 planner");
        }
    }


    private JPanel journeyPanel() {

        JPanel p = new JPanel(new BorderLayout(0, 8));

        p.setBackground(Palette.WHITE);


        // Thanh tìm kiếm

        search.setToolTipText(
                "Tìm ID khách, ví dụ R1 hoặc 1"
        );

        JPanel s = new JPanel(new BorderLayout(6, 0));

        s.setOpaque(false);

        s.add(
                new JLabel("Tìm ID khách:"),
                BorderLayout.WEST
        );

        s.add(search);

        p.add(s, BorderLayout.NORTH);


        // Danh sách hành khách

        list.setLayout(
                new BoxLayout(list, BoxLayout.Y_AXIS)
        );

        list.setBackground(Palette.BG);

        JScrollPane scroll = new JScrollPane(list);

        scroll.setBorder(null);

        scroll.getVerticalScrollBar()
                .setUnitIncrement(16);

        p.add(scroll);


        search.getDocument().addDocumentListener(
                new DocumentListener() {

                    @Override
                    public void insertUpdate(DocumentEvent e) {

                        refreshList();
                    }

                    @Override
                    public void removeUpdate(DocumentEvent e) {

                        refreshList();
                    }

                    @Override
                    public void changedUpdate(DocumentEvent e) {

                        refreshList();
                    }
                }
        );

        return p;
    }


    private String tag(Status s) {

        return switch (s) {

            case PENDING -> "Chưa xử lý";

            case SERVED -> "Đã bố trí";

            case REBOOKED -> "Đổi tuyến";

            case UNSERVED -> "Unserved";
        };
    }

    private void refreshList() {

        list.removeAll();

        String q = search.getText()
                .trim()
                .toLowerCase(Locale.ROOT);

        int count = 0;

        for (Journey j : journeys) {

            if (!q.isEmpty()
                    && !("r" + j.id()).contains(q)) {

                continue;
            }

            count++;


            JPanel card = new JPanel(
                    new BorderLayout(0, 6)
            );

            card.setBackground(
                    j.id() == selected
                            ? Palette.SELECT
                            : Palette.WHITE
            );

            card.setBorder(
                    BorderFactory.createCompoundBorder(

                            BorderFactory.createMatteBorder(
                                    0, 4, 0, 0,

                                    j.status() == Status.UNSERVED
                                            ? Palette.BAD
                                            : j.status() == Status.PENDING
                                            ? Palette.GOLD
                                            : Palette.GREEN
                            ),

                            new EmptyBorder(9, 10, 9, 10)
                    )
            );

            JPanel head = new JPanel(new BorderLayout());

            head.setOpaque(false);

            JLabel name = new JLabel("Khách R" + j.id());

            name.setFont(Palette.BOLD);

            head.add(name);


            JLabel badge = new JLabel(tag(j.status()));

            badge.setForeground(
                    j.status() == Status.UNSERVED
                            ? Palette.BAD
                            : j.status() == Status.PENDING
                            ? Palette.MUTED
                            : Palette.GREEN
            );

            head.add(badge, BorderLayout.EAST);

            card.add(head, BorderLayout.NORTH);



            JTextArea desc = new JTextArea(

                    "S" + j.origin()
                            + " → S" + j.destination()

                            + "  |  Sẵn: "
                            + Palette.time(j.ready())

                            + (j.served()
                            ? "  |  Đến: "
                            + Palette.time(j.arrival())
                            : "")
            );

            desc.setFont(Palette.SMALL);
            desc.setForeground(Palette.TEXT);

            desc.setOpaque(false);
            desc.setEditable(false);
            desc.setLineWrap(true);
            desc.setWrapStyleWord(true);


            StringJoiner legs = new StringJoiner("  ·  ");

            for (Leg l : j.legs()) {

                legs.add(
                        (l.ride()
                                ? "T" + l.tripId()
                                : "Đi bộ")

                                + ": S" + l.fromStop()

                                + " → S" + l.toStop()
                );
            }

            if (j.served()) {

                desc.append("\n" + legs);
            }

            if (j.status() == Status.UNSERVED) {

                desc.append("\n" + j.reason());
            }

            card.add(desc);


            JButton pick = btn(
                    "Xem trên bản đồ",
                    false,
                    () -> {

                        selectJourney(j.id());

                        setMode(Mode.JOURNEYS);
                    }
            );

            card.add(pick, BorderLayout.SOUTH);

            card.setAlignmentX(Component.LEFT_ALIGNMENT);

            card.setMaximumSize(
                    new Dimension(
                            Integer.MAX_VALUE,
                            card.getPreferredSize().height + 16
                    )
            );

            list.add(card);

            list.add(Box.createVerticalStrut(6));
        }


        if (count == 0) {

            JLabel empty = new JLabel(
                    journeys.isEmpty()
                            ? "Chưa có yêu cầu. Hãy sinh thành phố."
                            : "Không tìm thấy khách."
            );

            empty.setBorder(
                    new EmptyBorder(15, 10, 10, 10)
            );

            list.add(empty);
        }

        list.add(Box.createVerticalGlue());

        list.revalidate();
        list.repaint();
    }


    private JPanel comparePanel() {

        JPanel p = new JPanel(new BorderLayout(0, 8));

        p.setBackground(Palette.WHITE);

        p.add(
                new JLabel(
                        "Cùng một kịch bản, "
                                + "so sánh kết quả của 3 planner."
                ),
                BorderLayout.NORTH
        );

        JTable table = new JTable(comparison);

        table.setRowHeight(28);
        table.setFillsViewportHeight(true);

        p.add(new JScrollPane(table));

        return p;


    private JPanel eventPanel() {

        JPanel wrapper = new JPanel(new BorderLayout());

        wrapper.setBackground(Palette.WHITE);

        JPanel p = new JPanel();

        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        p.setBackground(Palette.WHITE);


        JPanel form = new JPanel(
                new GridLayout(0, 2, 8, 5)
        );

        form.setBorder(
                BorderFactory.createTitledBorder(
                        "Mô phỏng sự kiện"
                )
        );

        form.add(new JLabel("Loại sự kiện"));
        form.add(eventType);

        form.add(new JLabel("Thời gian HH:mm:ss"));
        form.add(eventTime);


        JPanel fields = new JPanel(new CardLayout());

        fields.add(

                fields(
                        "Trip ID", trip,
                        "Stop index (0-based)", stopIndex,
                        "Trễ (phút)", delay
                ),

                "DELAY_TRIP"
        );

        fields.add(

                fields(
                        "Stop ID", stop
                ),

                "CLOSE_STOP"
        );

        fields.add(

                fields(
                        "Trạm đi", origin,
                        "Trạm đến", dest,
                        "Sẵn sàng HH:mm:ss", ready
                ),

                "NEW_REQUEST"
        );


        eventType.addActionListener(e -> {

            String t = (String) eventType.getSelectedItem();

            CardLayout layout =
                    (CardLayout) fields.getLayout();

            layout.show(
                    fields,

                    t.equals("REOPEN_STOP")
                            ? "CLOSE_STOP"
                            : t
            );
        });



        JPanel eventBox = new JPanel(
                new BorderLayout(0, 5)
        );

        eventBox.add(form, BorderLayout.NORTH);

        eventBox.add(fields);

        eventBox.add(

                btn(
                        "Áp dụng sự kiện",
                        true,
                        this::applyEvent
                ),

                BorderLayout.SOUTH
        );

        p.add(eventBox);


   

        JPanel resultBox = new JPanel(
                new BorderLayout(0, 5)
        );

        resultBox.setBorder(
                BorderFactory.createTitledBorder(
                        "Kết quả điều độ"
                )
        );

        resultBox.add(eventInfo, BorderLayout.NORTH);

        eventResult.setEditable(false);
        eventResult.setLineWrap(true);
        eventResult.setWrapStyleWord(true);

        resultBox.add(new JScrollPane(eventResult));

        p.add(Box.createVerticalStrut(10));

        p.add(resultBox);

        wrapper.add(new JScrollPane(p));

        return wrapper;
    }


    private JPanel fields(Object... items) {

        JPanel p = new JPanel(
                new GridLayout(0, 2, 8, 5)
        );

        for (int i = 0; i < items.length; i += 2) {

            p.add(new JLabel((String) items[i]));

            p.add((JComponent) items[i + 1]);
        }

        return p;
    }


    private int parse(String text) {

        String[] p = text.trim().split(":");

        if (p.length != 2 && p.length != 3) {

            throw new IllegalArgumentException(
                    "Nhập HH:mm hoặc HH:mm:ss"
            );
        }

        int h = Integer.parseInt(p[0]);

        int m = Integer.parseInt(p[1]);

        int s = p.length == 3
                ? Integer.parseInt(p[2])
                : 0;

        if (h < 0 || h > 47
                || m < 0 || m >= 60
                || s < 0 || s >= 60) {

            throw new IllegalArgumentException(
                    "Giờ không hợp lệ"
            );
        }

        return h * 3600 + m * 60 + s;
    }


    private void applyEvent() {

        String type = (String) eventType.getSelectedItem();

        EventInput input = new EventInput(

                type,

                parse(eventTime.getText()),

                val(trip),

                val(stopIndex),

                val(delay) * 60,

                val(stop),

                val(origin),

                val(dest),

                type.equals("NEW_REQUEST")
                        ? parse(ready.getText())
                        : -1
        );

        if (!demoChosen() && controller != null) {

            controller.event(input);

        } else {

            eventInfo.setText(
                    "Chưa áp dụng vào mạng lưới"
            );

            eventResult.setText(

                    "Đã nhập: " + type

                            + " lúc "
                            + Palette.time(input.time())

                            + ".\nChưa kết nối Simulator; "
                            + "không có kết quả replan thật."
            );
        }
    }


    public void showScenario(
            MapData data,
            List<Journey> pending
    ) {

        this.data = data;

        journeys = List.copyOf(pending);

        seats = List.of();

        affected = Set.of();
        closed = Set.of();

        selected = -1;
        selectedTrip = -1;
        simTime = -1;

        comparison.setRowCount(0);

        eventInfo.setText(
                "Chưa có kết quả điều độ."
        );

        eventResult.setText("");


        map.setMapData(data);


        legend.removeAll();

        if (data != null) {

            for (Route r : data.network().getRoutes()) {

                JLabel label = new JLabel(r.getRouteName());

                label.setForeground(
                        Palette.route(r.getRouteID())
                );

                label.setFont(Palette.BOLD);

                legend.add(label);
            }
        }

        legend.revalidate();
        legend.repaint();

        status.setText(
                "Đã nạp kịch bản • "
                        + pending.size()
                        + " yêu cầu"
        );

        refreshList();

        refreshView();
    }


    public void showResults(
            List<Journey> result,
            List<SeatRow> seats
    ) {

        journeys = List.copyOf(result);

        this.seats = List.copyOf(seats);

        if (journeys.stream()
                .noneMatch(j -> j.id() == selected)) {

            selected = journeys.isEmpty()
                    ? -1
                    : journeys.get(0).id();
        }

        if (seats.stream()
                .noneMatch(r -> r.tripId() == selectedTrip)) {

            selectedTrip = seats.stream()

                    .filter(r -> r.occupied()
                            .stream()
                            .anyMatch(n -> n > 0))

                    .mapToInt(SeatRow::tripId)

                    .findFirst()

                    .orElse(-1);
        }

        status.setText(

                "Phục vụ: "

                        + journeys.stream()
                        .filter(Journey::served)
                        .count()

                        + "/"

                        + journeys.size()
        );

        refreshList();

        refreshView();
    }


    public void showComparison(List<Comparison> rows) {

        comparison.setRowCount(0);

        for (Comparison r : rows) {

            comparison.addRow(new Object[]{

                    r.planner(),

                    r.served() + "/" + r.total(),

                    r.waitMinutes(),

                    r.travelMinutes(),

                    r.millis()
            });
        }
    }


    public void showEventResult(EventResult r) {

        affected = r.affected();

        closed = r.closedStops();

        simTime = r.time();

        eventInfo.setText(
                "Bị ảnh hưởng: " + affected.size()
        );

        eventResult.setText(

                r.message()

                        + "\nRequest ID: "

                        + affected
        );

        refreshView();
    }


    private Journey selectedJourney() {

        return journeys.stream()

                .filter(j -> j.id() == selected)

                .findFirst()

                .orElse(null);
    }


    private void selectJourney(int id) {

        selected = id;

        Journey j = selectedJourney();

        if (j != null) {

            selectedTrip = j.legs()
                    .stream()
                    .filter(Leg::ride)
                    .mapToInt(Leg::tripId)
                    .findFirst()
                    .orElse(-1);
        }

        refreshList();

        refreshView();
    }


    private void setMode(Mode m) {

        mode = m;

        // Khi chọn MAP, bên phải vẫn hiển thị hành trình

        Mode content = m == Mode.MAP
                ? Mode.JOURNEYS
                : m;

        cards.show(right, content.name());

        rightTitle.setText(title(content));


        // Đổi màu nút đang được chọn
        for (var e : nav.entrySet()) {

            e.getValue().setBackground(

                    e.getKey() == m
                            ? Palette.GREEN
                            : Palette.HEADER
            );

            e.getValue().setForeground(Palette.WHITE);
        }

        refreshView();
    }


    private void refreshView() {

        Journey j = selectedJourney();

        map.setView(
                mode,
                j,
                journeys,
                seats,
                selectedTrip,
                affected,
                closed
        );

        timeline.setData(
                journeys,
                selected,
                simTime
        );

        seat.setData(
                seats,
                j,
                selectedTrip
        );
    }

    // run the program
    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            UIManager.put("Label.font", Palette.NORMAL);

            UIManager.put("Button.font", Palette.NORMAL);

            UIManager.put("ComboBox.font", Palette.NORMAL);

            MainWindow w = new MainWindow();

            w.setVisible(true);

            if (Arrays.asList(args).contains("--demo")) {

                w.scenario.setSelectedIndex(1);

                w.generate();

                w.run();
            }
        });
    }
}
