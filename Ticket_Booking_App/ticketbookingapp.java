

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

public class ticketbookingapp extends JFrame {

    static class MovieShow {
        String movie;
        LocalDate date;
        String time;
        double pricePerSeat;
        boolean[][] seats;

        MovieShow(String movie, LocalDate date, String time, double pricePerSeat, int rows, int cols) {
            this.movie = movie;
            this.date = date;
            this.time = time;
            this.pricePerSeat = pricePerSeat;
            this.seats = new boolean[rows][cols];
        }
    }

    static class Booking {
        String ref;
        String movie;
        LocalDate date;
        String time;
        List<String> seats;
        double total;

        Booking(String ref, String movie, LocalDate date, String time, List<String> seats, double total) {
            this.ref = ref;
            this.movie = movie;
            this.date = date;
            this.time = time;
            this.seats = seats;
            this.total = total;
        }
    }

    private final List<MovieShow> shows = new ArrayList<>();
    private final List<Booking> bookings = new ArrayList<>();

    private JComboBox<String> movieCombo;
    private JComboBox<LocalDate> dateCombo;
    private JComboBox<String> timeCombo;
    private JLabel priceLabel;
    private JPanel seatPanel;
    private JLabel selectedLabel;
    private JLabel totalLabel;
    private DefaultTableModel bookingTableModel;

    private MovieShow currentShow;
    private final Set<Point> selectedSeats = new HashSet<>();
    private static final int ROWS = 6;
    private static final int COLS = 8;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private static final Color COLOR_AVAILABLE = new Color(60, 180, 75);
    private static final Color COLOR_SELECTED = new Color(0, 120, 215);
    private static final Color COLOR_BOOKED = new Color(180, 140, 255); // Pastel Purple

    public ticketbookingapp() {
        super("🎟 Ticket Booking System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        initSampleData();
        initUI();
        switchShow();
    }

    private void initSampleData() {
        String[] movies = {"Interstellar", "Dune: Part Two", "Inside Out 2"};
        String[] times = {"10:30 AM", "02:00 PM", "07:30 PM"};
        LocalDate today = LocalDate.now();
        for (String m : movies) {
            for (int d = 0; d < 3; d++) {
                for (String t : times) {
                    shows.add(new MovieShow(m, today.plusDays(d), t, 350 + (50 * d), ROWS, COLS));
                }
            }
        }
    }

    private void initUI() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(new Color(50, 50, 150));
        tabs.setForeground(Color.WHITE);
        tabs.setFont(new Font("Arial", Font.BOLD, 14));

        GradientPanel bookTab = new GradientPanel(new Color(230, 240, 255), new Color(200, 220, 255));
        bookTab.setLayout(new BorderLayout());
        bookTab.setBorder(new EmptyBorder(10, 10, 10, 10));
        bookTab.add(buildTopBar(), BorderLayout.NORTH);
        bookTab.add(buildCenter(), BorderLayout.CENTER);
        bookTab.add(buildBottomBar(), BorderLayout.SOUTH);

        JPanel bookingsTab = buildBookingsTab();
        bookingsTab.setBackground(new Color(250, 240, 220));

        tabs.addTab("Book", bookTab);
        tabs.addTab("My Bookings", bookingsTab);

        add(tabs, BorderLayout.CENTER);
    }

    private JPanel buildTopBar() {
        JPanel top = new JPanel();
        top.setBackground(new Color(210, 225, 255));
        top.setBorder(new EmptyBorder(10, 10, 10, 10));
        top.setLayout(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.fill = GridBagConstraints.HORIZONTAL;

        movieCombo = new JComboBox<>(distinctMovies());
        movieCombo.addActionListener(this::onSelectionChanged);

        dateCombo = new JComboBox<>(distinctDates());
        dateCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                if (value instanceof LocalDate) value = ((LocalDate) value).format(DATE_FMT);
                return super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            }
        });
        dateCombo.addActionListener(this::onSelectionChanged);

        timeCombo = new JComboBox<>(distinctTimes());
        timeCombo.addActionListener(this::onSelectionChanged);

        priceLabel = new JLabel("Price: ৳0.0");
        priceLabel.setFont(priceLabel.getFont().deriveFont(Font.BOLD, 14f));

        gc.gridx = 0;
        top.add(labeled("Movie", movieCombo), gc);
        gc.gridx = 1;
        top.add(labeled("Date", dateCombo), gc);
        gc.gridx = 2;
        top.add(labeled("Time", timeCombo), gc);
        gc.gridx = 3;
        top.add(priceLabel, gc);

        return top;
    }

    private JPanel labeled(String title, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(235, 245, 255));
        JLabel l = new JLabel(title);
        l.setFont(l.getFont().deriveFont(Font.BOLD));
        p.add(l, BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildCenter() {
        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setOpaque(false);

        seatPanel = new JPanel(new GridLayout(ROWS + 1, COLS + 1, 5, 5));
        seatPanel.setBorder(BorderFactory.createTitledBorder("Choose Your Seats"));
        center.add(seatPanel, BorderLayout.CENTER);

        selectedLabel = new JLabel("Selected: 0");
        selectedLabel.setFont(selectedLabel.getFont().deriveFont(Font.BOLD));
        center.add(selectedLabel, BorderLayout.SOUTH);

        return center;
    }

    private JPanel buildBottomBar() {
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(new Color(210, 225, 255));

        totalLabel = new JLabel("Total: ৳0.0");
        totalLabel.setFont(totalLabel.getFont().deriveFont(Font.BOLD, 16f));
        totalLabel.setBorder(new EmptyBorder(5, 5, 5, 5));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        right.setOpaque(false);

        JButton clearBtn = new JButton("Clear");
        clearBtn.setBackground(new Color(255, 193, 7));
        clearBtn.addActionListener(e -> {
            selectedSeats.clear();
            updateSeatButtons();
            updateTotals();
        });

        JButton bookBtn = new JButton("Book Now");
        bookBtn.setBackground(new Color(76, 175, 80));
        bookBtn.setForeground(Color.WHITE);
        bookBtn.addActionListener(this::onBook);

        right.add(clearBtn);
        right.add(bookBtn);

        bottom.add(totalLabel, BorderLayout.WEST);
        bottom.add(right, BorderLayout.EAST);

        return bottom;
    }

    private JPanel buildBookingsTab() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBorder(new EmptyBorder(10, 10, 10, 10));

        bookingTableModel = new DefaultTableModel(new String[]{
                "Ref", "Movie", "Date", "Time", "Seats", "Total (৳)"
        }, 0);
        JTable table = new JTable(bookingTableModel);
        table.setFillsViewportHeight(true);

        p.add(new JScrollPane(table), BorderLayout.CENTER);
        return p;
    }

    private void onSelectionChanged(ActionEvent e) {
        switchShow();
    }

    private void onBook(ActionEvent e) {
        if (currentShow == null || selectedSeats.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Select at least one seat.");
            return;
        }

        List<String> seatNames = selectedSeats.stream()
                .map(this::seatName).sorted().collect(Collectors.toList());

        double total = seatNames.size() * currentShow.pricePerSeat;
        String ref = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        for (Point p : selectedSeats) currentShow.seats[p.x][p.y] = true;

        bookings.add(new Booking(ref, currentShow.movie, currentShow.date, currentShow.time, seatNames, total));
        bookingTableModel.addRow(new Object[]{ref, currentShow.movie, currentShow.date.format(DATE_FMT),
                currentShow.time, String.join(", ", seatNames), total});

        showReceipt(ref, currentShow.movie, currentShow.date, currentShow.time, seatNames, total);

        selectedSeats.clear();
        updateSeatButtons();
        updateTotals();
    }

    private void showReceipt(String ref, String movie, LocalDate date, String time, List<String> seats, double total) {
        StringBuilder sb = new StringBuilder();
        sb.append("🎟 Ticket Receipt\n");
        sb.append("----------------------------\n");
        sb.append("Booking Ref : ").append(ref).append("\n");
        sb.append("Movie       : ").append(movie).append("\n");
        sb.append("Date        : ").append(date.format(DATE_FMT)).append("\n");
        sb.append("Time        : ").append(time).append("\n");
        sb.append("Seats       : ").append(String.join(", ", seats)).append("\n");
        sb.append("Total Price : ৳").append(total).append("\n");
        sb.append("----------------------------\n");
        sb.append("Enjoy your show! 🎬");

        JTextArea textArea = new JTextArea(sb.toString());
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        textArea.setEditable(false);

        JOptionPane.showMessageDialog(this, new JScrollPane(textArea),
                "Booking Receipt", JOptionPane.INFORMATION_MESSAGE);
    }

    private void switchShow() {
        if (movieCombo.getSelectedItem() == null ||
                dateCombo.getSelectedItem() == null ||
                timeCombo.getSelectedItem() == null) {
            return;
        }

        currentShow = shows.stream()
                .filter(s -> s.movie.equals(movieCombo.getSelectedItem())
                        && s.date.equals(dateCombo.getSelectedItem())
                        && s.time.equals(timeCombo.getSelectedItem()))
                .findFirst().orElse(null);

        buildSeatButtons();
        updateTotals();
        if (currentShow != null) priceLabel.setText("Price: ৳" + currentShow.pricePerSeat);
    }

    private void buildSeatButtons() {
        seatPanel.removeAll();
        seatPanel.add(new JLabel(""));
        for (int c = 0; c < COLS; c++) seatPanel.add(new JLabel(String.valueOf(c + 1), SwingConstants.CENTER));

        for (int r = 0; r < ROWS; r++) {
            seatPanel.add(new JLabel(String.valueOf((char) ('A' + r)), SwingConstants.CENTER));
            for (int c = 0; c < COLS; c++) {
                JButton btn = new JButton(seatName(new Point(r, c)));
                btn.putClientProperty("row", r);
                btn.putClientProperty("col", c);
                styleSeatButton(btn, currentShow != null && currentShow.seats[r][c], false);

                btn.addActionListener(ev -> {
                    if (currentShow == null) return;
                    Point p = new Point((int) btn.getClientProperty("row"), (int) btn.getClientProperty("col"));
                    if (currentShow.seats[p.x][p.y]) return;
                    if (selectedSeats.contains(p)) selectedSeats.remove(p);
                    else selectedSeats.add(p);
                    updateSeatButtons();
                    updateTotals();
                });
                seatPanel.add(btn);
            }
        }
        seatPanel.revalidate();
        seatPanel.repaint();
    }

    private void styleSeatButton(JButton btn, boolean booked, boolean selected) {
        if (booked) {
            btn.setBackground(COLOR_BOOKED);
            btn.setForeground(Color.WHITE);
        } else if (selected) {
            btn.setBackground(COLOR_SELECTED);
            btn.setForeground(Color.WHITE);
        } else {
            btn.setBackground(COLOR_AVAILABLE);
            btn.setForeground(Color.BLACK);
        }
    }

    private void updateSeatButtons() {
        for (Component comp : seatPanel.getComponents()) {
            if (comp instanceof JButton btn) {
                Object ro = btn.getClientProperty("row");
                Object co = btn.getClientProperty("col");
                if (ro == null || co == null || currentShow == null) continue;
                int r = (int) ro;
                int c = (int) co;
                styleSeatButton(btn, currentShow.seats[r][c], selectedSeats.contains(new Point(r, c)));
            }
        }
        selectedLabel.setText("Selected: " + selectedSeats.size());
    }

    private void updateTotals() {
        if (currentShow == null) return;
        totalLabel.setText("Total: ৳" + (selectedSeats.size() * currentShow.pricePerSeat));
    }

    private String seatName(Point p) {
        return "" + (char) ('A' + p.x) + (p.y + 1);
    }

    private String[] distinctMovies() {
        return shows.stream().map(s -> s.movie).distinct().toArray(String[]::new);
    }

    private LocalDate[] distinctDates() {
        return shows.stream().map(s -> s.date).distinct().sorted().toArray(LocalDate[]::new);
    }

    private String[] distinctTimes() {
        return shows.stream().map(s -> s.time).distinct().toArray(String[]::new);
    }

    static class GradientPanel extends JPanel {
        private final Color c1, c2;
        GradientPanel(Color c1, Color c2) { this.c1 = c1; this.c2 = c2; }
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setPaint(new GradientPaint(0, 0, c1, 0, getHeight(), c2));
            g2.fillRect(0, 0, getWidth(), getHeight());
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ticketbookingapp().setVisible(true));
    }
}