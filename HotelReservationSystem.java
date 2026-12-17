


import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class HotelReservationSystem extends JFrame {

    static final Color DARK = new Color(18, 58, 66), GOLD = new Color(214, 162, 74),
            BG = new Color(238, 243, 242), GREEN = new Color(32, 128, 96),
            RED = new Color(176, 68, 72);

    static class Room {
        final int number; final String type; final double price;
        Booking booking;               // null = free
        Room(int number, String type, double price) {
            this.number = number; this.type = type; this.price = price;
        }
        public String toString() {
            return "Room " + number + "  (" + type + ", " + (int) price + " ETB)";
        }
    }

    static class Booking {
        final String name, phone; final LocalDate checkIn; final int nights; final Room room;
        Booking(String name, String phone, LocalDate checkIn, int nights, Room room) {
            this.name = name; this.phone = phone; this.checkIn = checkIn;
            this.nights = nights; this.room = room;
        }
        double total() { return nights * room.price; }
    }

    private final List<Room> rooms = new ArrayList<>();
    private final CardLayout cards = new CardLayout();
    private final JPanel pages = new JPanel(cards);
    private final JPanel roomGrid = new JPanel(new GridLayout(0, 4, 14, 14));
    private final JLabel freeLabel = new JLabel(), busyLabel = new JLabel(), incomeLabel = new JLabel();
    private final JTextField nameField = new JTextField(), phoneField = new JTextField(),
            dateField = new JTextField(LocalDate.now().toString()), searchField = new JTextField(18);
    private final JSpinner nightsSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 60, 1));
    private final JComboBox<Room> roomBox = new JComboBox<>();
    private final JLabel totalLabel = new JLabel();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Room", "Guest", "Phone", "Check-in", "Nights", "Total (ETB)"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public HotelReservationSystem() {
        super("Hotel Reservation System");
        for (int i = 1; i <= 12; i++) {
            if (i <= 4) rooms.add(new Room(100 + i, "Single", 800));
            else if (i <= 8) rooms.add(new Room(200 + i - 4, "Double", 1500));
            else rooms.add(new Room(300 + i - 8, "Suite", 3000));
        }
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1050, 680);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);

        add(sidebar(), BorderLayout.WEST);
        pages.add(roomsPage(), "rooms");
        pages.add(bookingPage(), "book");
        pages.add(reservationsPage(), "list");
        add(pages, BorderLayout.CENTER);
        refresh();
    }

    private JPanel sidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(DARK);
        side.setBorder(BorderFactory.createEmptyBorder(24, 16, 24, 16));
        side.setPreferredSize(new Dimension(210, 0));
        JPanel menu = new JPanel(new GridLayout(0, 1, 0, 12));
        menu.setOpaque(false);
        JLabel logo = label("Jinka Hotel", 24, GOLD);
        logo.setFont(new Font("Serif", Font.BOLD, 28));
        menu.add(logo);
        menu.add(button("Rooms", GREEN, e -> cards.show(pages, "rooms")));
        menu.add(button("New booking", GREEN, e -> cards.show(pages, "book")));
        menu.add(button("Reservations", GREEN, e -> cards.show(pages, "list")));
        side.add(menu, BorderLayout.NORTH);
        return side;
    }

    private JPanel roomsPage() {
        JPanel stats = new JPanel(new GridLayout(1, 3, 14, 0));
        stats.setOpaque(false);
        for (JLabel l : new JLabel[]{freeLabel, busyLabel, incomeLabel}) {
            l.setFont(new Font("SansSerif", Font.BOLD, 17));
            l.setForeground(DARK);
            l.setOpaque(true);
            l.setBackground(Color.WHITE);
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 5, 0, 0, GOLD),
                    BorderFactory.createEmptyBorder(16, 16, 16, 16)));
            stats.add(l);
        }
        roomGrid.setOpaque(false);
        JPanel page = page("Rooms");
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.add(stats, BorderLayout.NORTH);
        body.add(roomGrid, BorderLayout.CENTER);
        page.add(body);
        return page;
    }

    private JPanel bookingPage() {
        JPanel form = new JPanel(new GridLayout(0, 2, 14, 16));
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));
        String[] texts = {"Guest name", "Phone number", "Room", "Check-in (YYYY-MM-DD)", "Nights", "Total price"};
        JComponent[] inputs = {nameField, phoneField, roomBox, dateField, nightsSpinner, totalLabel};
        for (int i = 0; i < texts.length; i++) {
            form.add(label(texts[i], 15, DARK));
            inputs[i].setFont(new Font("SansSerif", Font.PLAIN, 15));
            form.add(inputs[i]);
        }
        form.add(button("Clear", Color.GRAY, e -> clearForm()));
        form.add(button("Book room", GREEN, e -> book()));
        roomBox.addActionListener(e -> updateTotal());
        nightsSpinner.addChangeListener(e -> updateTotal());

        JPanel page = page("New booking");
        JPanel holder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        holder.setOpaque(false);
        form.setPreferredSize(new Dimension(580, 420));
        holder.add(form);
        page.add(holder);
        return page;
    }

    private JPanel reservationsPage() {
        table.setRowHeight(30);
        table.setFont(new Font("SansSerif", Font.PLAIN, 14));
        table.setSelectionBackground(GOLD);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 14));
        table.setAutoCreateRowSorter(true);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.setOpaque(false);
        top.add(label("Search:", 14, DARK));
        top.add(searchField);
        searchField.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                TableRowSorter<?> sorter = (TableRowSorter<?>) table.getRowSorter();
                sorter.setRowFilter(RowFilter.regexFilter(
                        "(?i)" + java.util.regex.Pattern.quote(searchField.getText())));
            }
        });

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(top, BorderLayout.NORTH);
        body.add(new JScrollPane(table));
        body.add(button("Check out / cancel selected", RED, e -> checkOut()), BorderLayout.SOUTH);
        JPanel page = page("Reservations");
        page.add(body);
        return page;
    }

    private void book() {
        Room room = (Room) roomBox.getSelectedItem();
        String name = nameField.getText().trim(), phone = phoneField.getText().trim();
        if (room == null) { warn("All rooms are booked."); return; }
        if (name.isEmpty()) { warn("Enter the guest name."); return; }
        if (!phone.matches("\\+?\\d{9,13}")) { warn("Enter a phone number with 9 to 13 digits."); return; }
        LocalDate date;
        try {
            date = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException ex) {
            warn("Write the date like 2026-12-25."); return;
        }
        if (date.isBefore(LocalDate.now())) { warn("The check-in date is in the past."); return; }

        room.booking = new Booking(name, phone, date, (Integer) nightsSpinner.getValue(), room);
        JOptionPane.showMessageDialog(this, "Guest: " + name + "\nRoom: " + room.number
                + "\nCheck-in: " + date + "\nNights: " + room.booking.nights
                + "\nTotal: " + (int) room.booking.total() + " ETB", "Booking receipt",
                JOptionPane.INFORMATION_MESSAGE);
        clearForm();
        refresh();
        cards.show(pages, "rooms");
    }

    private void checkOut() {
        int row = table.getSelectedRow();
        if (row < 0) { warn("Select a reservation first."); return; }
        int number = (Integer) model.getValueAt(table.convertRowIndexToModel(row), 0);
        if (JOptionPane.showConfirmDialog(this, "Free room " + number + "?", "Confirm",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        for (Room r : rooms) if (r.number == number) r.booking = null;
        refresh();
    }

    private void refresh() {
        roomGrid.removeAll();
        roomBox.removeAllItems();
        model.setRowCount(0);
        int free = 0;
        double income = 0;
        for (Room r : rooms) {
            Booking b = r.booking;
            String text = "<html><center><font size='6'>" + r.number + "</font><br>" + r.type
                    + "<br>" + (int) r.price + " ETB / night<br><b>"
                    + (b == null ? "Available" : "Booked") + "</b></center></html>";
            roomGrid.add(button(text, b == null ? GREEN : RED, e -> {
                if (r.booking == null) {
                    roomBox.setSelectedItem(r);
                    cards.show(pages, "book");
                } else {
                    warn("Booked by " + r.booking.name + " from " + r.booking.checkIn
                            + " for " + r.booking.nights + " night(s).");
                }
            }));
            if (b == null) {
                free++;
                roomBox.addItem(r);
            } else {
                income += b.total();
                model.addRow(new Object[]{r.number, b.name, b.phone, b.checkIn, b.nights, (int) b.total()});
            }
        }
        freeLabel.setText("Available rooms: " + free);
        busyLabel.setText("Booked rooms: " + (rooms.size() - free));
        incomeLabel.setText("Income: " + (int) income + " ETB");
        updateTotal();
        roomGrid.revalidate();
        roomGrid.repaint();
    }

    private void updateTotal() {
        Room r = (Room) roomBox.getSelectedItem();
        totalLabel.setText(r == null ? "-" : (int) (r.price * (Integer) nightsSpinner.getValue()) + " ETB");
    }

    private void clearForm() {
        nameField.setText("");
        phoneField.setText("");
        dateField.setText(LocalDate.now().toString());
        nightsSpinner.setValue(1);
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message);
    }

    private static JPanel page(String title) {
        JPanel p = new JPanel(new BorderLayout(0, 18));
        p.setBackground(BG);
        p.setBorder(BorderFactory.createEmptyBorder(24, 26, 24, 26));
        p.add(label(title, 28, DARK), BorderLayout.NORTH);
        return p;
    }

    private static JLabel label(String text, int size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, size));
        l.setForeground(color);
        return l;
    }

    // Rounded button with a hover effect
    private static JButton button(String text, Color color, ActionListener action) {
        JButton b = new JButton(text) {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? color.brighter() : color);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(text.startsWith("<html>") ? new Dimension(150, 120) : new Dimension(160, 42));
        b.addActionListener(action);
        return b;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new HotelReservationSystem().setVisible(true));
    }
}
