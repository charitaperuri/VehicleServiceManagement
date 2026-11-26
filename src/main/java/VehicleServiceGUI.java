import java.awt.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.Vector;
import java.io.File;
import java.io.FileWriter;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/**
 * Vehicle Service Management System - Customer GUI + MySQL DBMS
 * Java Swing + JDBC + MySQL
 *
 * Configure DB_USER and DB_PASSWORD environment variables before running.
 */
public class VehicleServiceGUI extends JFrame {
    private static final String DB_URL =
        "jdbc:mysql://localhost:3306/vehicle_service_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata";

    private Connection con;
    private int customerId = -1;
    private String customerName = "";

    private final Color blue = new Color(25, 87, 160);
    private JComboBox<VehicleItem> vehicleBox;
    private JComboBox<VehicleItem> advisorVehicleBox;
    private JComboBox<ServiceItem> serviceBox;
    private JComboBox<VehicleItem> compareVehicleBox;
    private JComboBox<ServiceItem> compareServiceBox;
    private JTable vehicleTable, bookingTable;
    private DefaultTableModel vehicleModel, bookingModel;
    private JTextField compareDateField;
    private JTable comparisonTable;
    private DefaultTableModel comparisonModel;
    private JTextArea advisorOutput;

    public VehicleServiceGUI() {
        super("Vehicle Service Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1050, 700);
        setLocationRelativeTo(null);
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            con = DriverManager.getConnection(DB_URL,
                env("DB_USER", "root"), env("DB_PASSWORD", ""));
            showLoginScreen();
        } catch (Exception ex) {
            showStartupError(ex);
        }
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null ? fallback : value;
    }

    private void showStartupError(Exception ex) {
        JTextArea message = new JTextArea(
            "Could not connect to MySQL.\n\n" +
            "1. Start MySQL Server.\n" +
            "2. Run database.sql in MySQL Workbench.\n" +
            "3. Check DB_USER and DB_PASSWORD.\n" +
            "4. Make sure MySQL Connector/J is included in the project.\n\n" +
            "Details: " + ex.getMessage());
        message.setEditable(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setRows(12);
        JOptionPane.showMessageDialog(null, new JScrollPane(message),
            "Database connection error", JOptionPane.ERROR_MESSAGE);
        dispose();
    }

    // ---------------- LOGIN / REGISTRATION ----------------
    private void showLoginScreen() {
        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(new Color(245, 247, 250));
        JPanel card = new JPanel(new GridBagLayout());
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(210, 218, 228)),
            BorderFactory.createEmptyBorder(25, 30, 25, 30)));
        GridBagConstraints g = constraints();

        JLabel title = new JLabel("VEHICLE SERVICE MANAGEMENT SYSTEM");
        title.setForeground(blue);
        title.setFont(new Font("SansSerif", Font.BOLD, 21));
        addAt(card, g, title, 0, 0, 2);

        JTextField phone = new JTextField(20);
        JPasswordField password = new JPasswordField(20);
        addAt(card, g, new JLabel("Phone (10 digits):"), 0, 1, 1);
        addAt(card, g, phone, 1, 1, 1);
        addAt(card, g, new JLabel("Password:"), 0, 2, 1);
        addAt(card, g, password, 1, 2, 1);

        JButton login = new JButton("Customer Login");
        JButton register = new JButton("New Customer? Register");
        JButton adminLogin = new JButton("Admin Login");
        addAt(card, g, login, 0, 3, 2);
        addAt(card, g, register, 0, 4, 2);
        addAt(card, g, adminLogin, 0, 5, 2);
        adminLogin.addActionListener(e -> showAdminLoginDialog());

        login.addActionListener(e -> safe(() -> {
            String p = phone.getText().trim();
            String pw = new String(password.getPassword());
            if (!p.matches("\\d{10}") || pw.isBlank())
                throw new IllegalArgumentException("Enter a valid 10-digit phone and password.");
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT customer_id, customer_name FROM Customer WHERE phone=? AND password_text=?")) {
                ps.setString(1, p);
                ps.setString(2, pw);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new IllegalArgumentException("Invalid phone number or password.");
                    customerId = rs.getInt(1);
                    customerName = rs.getString(2);
                }
            }
            showCustomerApplication();
        }));

        register.addActionListener(e -> showRegistrationDialog());
        page.add(card);
        setContentPane(page);
        setVisible(true);
    }

    private void showRegistrationDialog() {
        JTextField name = new JTextField(18);
        JTextField phone = new JTextField(18);
        JPasswordField password = new JPasswordField(18);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Full name:")); form.add(name);
        form.add(new JLabel("Phone:")); form.add(phone);
        form.add(new JLabel("Password:")); form.add(password);

        int result = JOptionPane.showConfirmDialog(this, form,
            "Customer Registration", JOptionPane.OK_CANCEL_OPTION);
        if (result != JOptionPane.OK_OPTION) return;

        safe(() -> {
            if (name.getText().isBlank() || !phone.getText().trim().matches("\\d{10}")
                    || new String(password.getPassword()).length() < 4)
                throw new IllegalArgumentException("Enter a name, valid 10-digit phone and password (4+ characters).");

            try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO Customer(customer_name, phone, password_text) VALUES(?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, name.getText().trim());
                ps.setString(2, phone.getText().trim());
                ps.setString(3, new String(password.getPassword()));
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    customerId = keys.getInt(1);
                }
            }
            customerName = name.getText().trim();
            showCustomerApplication();
            info("Registration successful! Welcome, " + customerName +
                 ". Your Customer ID is C" + customerId);
        });
    }

    // ---------------- ADMIN DASHBOARD ----------------
private void showAdminDashboard() {

    JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
    mainPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

    JLabel heading = new JLabel("ADMIN DASHBOARD", SwingConstants.CENTER);
    heading.setFont(new Font("Arial", Font.BOLD, 24));
    heading.setForeground(blue);

    JTabbedPane tabs = new JTabbedPane();

    tabs.addTab("Customers", createAdminCustomersPanel());
    tabs.addTab("Vehicles", createAdminVehiclesPanel());
    tabs.addTab("Bookings", createAdminBookingsPanel());
    tabs.addTab("Vehicle Health", createAdminVehicleHealthPanel());

    JButton logout = new JButton("Logout");
    logout.addActionListener(e -> showLoginScreen());

    mainPanel.add(heading, BorderLayout.NORTH);
    mainPanel.add(tabs, BorderLayout.CENTER);
    mainPanel.add(logout, BorderLayout.SOUTH);

    setContentPane(mainPanel);
    revalidate();
    repaint();
}

// ---------------- ADMIN LOGIN ----------------
private void showAdminLoginDialog() {
    JTextField username = new JTextField(15);
    JPasswordField password = new JPasswordField(15);

    JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
    form.add(new JLabel("Admin Username:"));
    form.add(username);
    form.add(new JLabel("Password:"));
    form.add(password);

    int result = JOptionPane.showConfirmDialog(
        this, form, "Admin Login",
        JOptionPane.OK_CANCEL_OPTION
    );

    if (result != JOptionPane.OK_OPTION) return;

    safe(() -> {
        String sql = "SELECT admin_id FROM Admin WHERE username=? AND password_text=?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username.getText().trim());
            ps.setString(2, new String(password.getPassword()));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    showAdminDashboard();
                } else {
                    throw new IllegalArgumentException("Invalid admin username or password.");
                }
            }
        }
    });
}
// ---------------- ADMIN CUSTOMERS ----------------
private JPanel createAdminCustomersPanel() {

    JPanel panel = new JPanel(new BorderLayout(10, 10));

    DefaultTableModel customerModel = model(
        "Customer ID", "Customer Name", "Phone", "Registered Date"
    );

    JTable table = new JTable(customerModel);
    style(table);

    JButton refresh = new JButton("Refresh");
    JButton export = new JButton("Export CSV");
    export.addActionListener(e -> exportAdminTable(table));

    refresh.addActionListener(e -> safe(() -> {
        customerModel.setRowCount(0);

        String sql = "SELECT customer_id, customer_name, phone, created_at " +
                     "FROM Customer ORDER BY customer_id";

        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                customerModel.addRow(new Object[]{
                    rs.getInt("customer_id"),
                    rs.getString("customer_name"),
                    rs.getString("phone"),
                    rs.getTimestamp("created_at")
                });
            }
        }
    }));

    JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    top.add(refresh);
    top.add(export);

    panel.add(top, BorderLayout.NORTH);
    panel.add(new JScrollPane(table), BorderLayout.CENTER);

    refresh.doClick();

    return panel;
}

// ---------------- ADMIN VEHICLES ----------------
private JPanel createAdminVehiclesPanel() {

    JPanel panel = new JPanel(new BorderLayout(10, 10));

    DefaultTableModel vehicleAdminModel = model(
        "Vehicle ID", "Registration No", "Type", "Model",
        "Age (Years)", "Mileage", "Owner Name", "Owner Phone"
    );

    JTable table = new JTable(vehicleAdminModel);
    style(table);

    JButton refresh = new JButton("Refresh");
    JButton export = new JButton("Export CSV");
    export.addActionListener(e -> exportAdminTable(table));

    refresh.addActionListener(e -> safe(() -> {
        vehicleAdminModel.setRowCount(0);

        String sql = "SELECT v.vehicle_id, v.registration_no, " +
            "v.vehicle_type, v.model, v.age_years, v.mileage_km, " +
            "c.customer_name, c.phone " +
            "FROM Vehicle v JOIN Customer c " +
            "ON v.customer_id = c.customer_id " +
            "ORDER BY v.vehicle_id";

        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                vehicleAdminModel.addRow(new Object[]{
                    rs.getInt("vehicle_id"),
                    rs.getString("registration_no"),
                    rs.getString("vehicle_type"),
                    rs.getString("model"),
                    rs.getInt("age_years"),
                    rs.getDouble("mileage_km"),
                    rs.getString("customer_name"),
                    rs.getString("phone")
                });
            }
        }
    }));

    JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    top.add(refresh);
    top.add(export);

    panel.add(top, BorderLayout.NORTH);
    panel.add(new JScrollPane(table), BorderLayout.CENTER);

    refresh.doClick();

    return panel;
}

// ---------------- ADMIN BOOKINGS ----------------
private JPanel createAdminBookingsPanel() {

    JPanel panel = new JPanel(new BorderLayout(10, 10));

    DefaultTableModel bookingAdminModel = model(
        "Booking ID", "Customer", "Phone", "Vehicle No",
        "Appointment Date", "Status", "Services", "Service Center", "Total Amount",
        "Payment Status"
    );

    JTable table = new JTable(bookingAdminModel);
    style(table);

    JButton refresh = new JButton("Refresh");
    JButton export = new JButton("Export CSV");
    export.addActionListener(e -> exportAdminTable(table));

    refresh.addActionListener(e -> safe(() -> {
        bookingAdminModel.setRowCount(0);

        String sql = "SELECT b.booking_id, c.customer_name, c.phone, " +
            "v.registration_no, b.appointment_date, b.booking_status, " +
            "GROUP_CONCAT(s.service_name SEPARATOR ', ') AS services, " +
            "COALESCE(sc.center_name, 'Not selected') AS service_center, " +
            "SUM(bs.agreed_price) AS total, " +
            "COALESCE(p.payment_status, 'UNPAID') AS payment_status " +
            "FROM ServiceBooking b " +
            "JOIN Vehicle v ON b.vehicle_id = v.vehicle_id " +
            "JOIN Customer c ON v.customer_id = c.customer_id " +
            "LEFT JOIN ServiceCenter sc ON b.service_center_id = sc.center_id " +
            "JOIN BookingService bs ON b.booking_id = bs.booking_id " +
            "JOIN ServiceType s ON bs.service_id = s.service_id " +
            "LEFT JOIN Payment p ON b.booking_id = p.booking_id " +
            "GROUP BY b.booking_id, c.customer_name, c.phone, " +
            "v.registration_no, b.appointment_date, b.booking_status, " +
            "sc.center_name, p.payment_status " +
            "ORDER BY b.booking_id DESC";

        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                bookingAdminModel.addRow(new Object[]{
                    rs.getInt("booking_id"),
                    rs.getString("customer_name"),
                    rs.getString("phone"),
                    rs.getString("registration_no"),
                    rs.getDate("appointment_date"),
                    rs.getString("booking_status"),
                    rs.getString("services"),
                    rs.getString("service_center"),
                    rs.getDouble("total"),
                    rs.getString("payment_status")
                });
            }
        }
    }));

    JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    top.add(refresh);
    top.add(export);

    panel.add(top, BorderLayout.NORTH);
    panel.add(new JScrollPane(table), BorderLayout.CENTER);

    refresh.doClick();

    return panel;
}
// ---------------- ADMIN VEHICLE HEALTH ----------------
private JPanel createAdminVehicleHealthPanel() {

    JPanel panel = new JPanel(new BorderLayout(10, 10));

    DefaultTableModel healthModel = model(
        "Vehicle No", "Model", "Owner Name",
        "Age (Years)", "Mileage", "Health Score", "Priority"
    );

    JTable table = new JTable(healthModel);
    style(table);

    JButton refresh = new JButton("Refresh");
    JButton export = new JButton("Export CSV");
    export.addActionListener(e -> exportAdminTable(table));

    refresh.addActionListener(e -> safe(() -> {
        healthModel.setRowCount(0);

        String sql = "SELECT v.registration_no, v.model, c.customer_name, " +
            "v.age_years, v.mileage_km, " +
            "GREATEST(0, 100 - v.age_years * 2 - FLOOR(v.mileage_km / 10000) * 2) AS health_score " +
            "FROM Vehicle v JOIN Customer c ON v.customer_id = c.customer_id " +
            "ORDER BY health_score ASC";

        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int score = rs.getInt("health_score");

                String priority = score < 40 ? "HIGH" :
                                  score < 70 ? "MEDIUM" : "LOW";

                healthModel.addRow(new Object[]{
                    rs.getString("registration_no"),
                    rs.getString("model"),
                    rs.getString("customer_name"),
                    rs.getInt("age_years"),
                    rs.getDouble("mileage_km"),
                    score + "%",
                    priority
                });
            }
        }
    }));

    JLabel note = new JLabel(
        "Note: Health score is an estimated rule-based indicator, not a real vehicle diagnosis."
    );

    JPanel top = new JPanel(new BorderLayout());
    JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    actions.add(refresh);
    actions.add(export);
    top.add(actions, BorderLayout.EAST);
    top.add(note, BorderLayout.WEST);

    panel.add(top, BorderLayout.NORTH);
    panel.add(new JScrollPane(table), BorderLayout.CENTER);

    refresh.doClick();

    return panel;
}
// ---------------- EXPORT CSV ----------------
private void exportAdminTable(JTable table) {

    JFileChooser chooser = new JFileChooser();
    chooser.setDialogTitle("Export Records");

    if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
        File file = chooser.getSelectedFile();

        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getAbsolutePath() + ".csv");
        }

        try (FileWriter writer = new FileWriter(file)) {

            DefaultTableModel tableModel =
                (DefaultTableModel) table.getModel();

            for (int col = 0; col < tableModel.getColumnCount(); col++) {
                writer.append("\"")
                      .append(tableModel.getColumnName(col))
                      .append("\"");
                if (col < tableModel.getColumnCount() - 1) {
                    writer.append(",");
                }
            }
            writer.append("\n");

            for (int row = 0; row < tableModel.getRowCount(); row++) {
                for (int col = 0; col < tableModel.getColumnCount(); col++) {
                    String value = String.valueOf(
                        tableModel.getValueAt(row, col)
                    );

                    writer.append("\"")
                          .append(value.replace("\"", "\"\""))
                          .append("\"");

                    if (col < tableModel.getColumnCount() - 1) {
                        writer.append(",");
                    }
                }
                writer.append("\n");
            }

            JOptionPane.showMessageDialog(
                this, "Records exported successfully!"
            );

        } catch (Exception ex) {
            error(ex);
        }
    }
}


    // ---------------- CUSTOMER APPLICATION ----------------
    private void showCustomerApplication() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBackground(new Color(245, 247, 250));
        root.add(buildHeader(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("My Vehicles", buildVehiclesTab());
        tabs.addTab("AI Service Advisor", buildAdvisorTab());
        tabs.addTab("Book Service", buildBookingTab());
        tabs.addTab("Compare Service Centers", buildComparisonTab());
        tabs.addTab("My Bookings & Billing", buildHistoryTab());
        root.add(tabs, BorderLayout.CENTER);

        JButton logout = new JButton("Logout");
        logout.addActionListener(e -> {
            customerId = -1;
            customerName = "";
            showLoginScreen();
        });
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(logout);
        root.add(bottom, BorderLayout.SOUTH);

        setContentPane(root);
        refreshVehicles();
        refreshVehicleChoices();
        refreshComparisonChoices();
        refreshBookings();
        revalidate();
        repaint();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(blue);
        header.setBorder(BorderFactory.createEmptyBorder(13, 16, 13, 16));
        JLabel title = new JLabel("VEHICLE SERVICE MANAGEMENT SYSTEM");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        JLabel subtitle = new JLabel("Welcome, " + customerName + "   |   Customer ID: C" + customerId);
        subtitle.setForeground(new Color(225, 235, 248));
        JPanel labels = new JPanel(new GridLayout(2, 1));
        labels.setOpaque(false);
        labels.add(title);
        labels.add(subtitle);
        header.add(labels, BorderLayout.WEST);
        return header;
    }

    // ---------------- MY VEHICLES ----------------
    private JPanel buildVehiclesTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setBorder(BorderFactory.createTitledBorder("Register Your Vehicle"));
        JComboBox<String> type = new JComboBox<>(new String[]{"Car", "Bike", "Truck"});
        JTextField reg = new JTextField();
        JTextField model = new JTextField();
        JSpinner age = new JSpinner(new SpinnerNumberModel(1, 0, 60, 1));
        JSpinner mileage = new JSpinner(new SpinnerNumberModel(0, 0, 2000000, 500));
        JButton add = new JButton("Register Vehicle");
        form.add(new JLabel("Vehicle type:")); form.add(type);
        form.add(new JLabel("Registration number:")); form.add(reg);
        form.add(new JLabel("Model:")); form.add(model);
        form.add(new JLabel("Age (years):")); form.add(age);
        form.add(new JLabel("Mileage (km):")); form.add(mileage);
        form.add(new JLabel("")); form.add(add);

        add.addActionListener(e -> safe(() -> {
            if (reg.getText().isBlank() || model.getText().isBlank())
                throw new IllegalArgumentException("Registration number and model are required.");
            try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO Vehicle(customer_id, registration_no, vehicle_type, model, age_years, mileage_km) " +
                "VALUES(?,?,?,?,?,?)")) {
                ps.setInt(1, customerId);
                ps.setString(2, reg.getText().trim().toUpperCase());
                ps.setString(3, type.getSelectedItem().toString());
                ps.setString(4, model.getText().trim());
                ps.setInt(5, (Integer) age.getValue());
                ps.setInt(6, (Integer) mileage.getValue());
                ps.executeUpdate();
            }
            reg.setText(""); model.setText("");
            refreshVehicles(); refreshVehicleChoices();
            info("Vehicle registered successfully.");
        }));

        vehicleModel = model("Registration", "Type", "Model", "Age", "Mileage (km)", "Health");
        vehicleTable = new JTable(vehicleModel);
        style(vehicleTable);
        JScrollPane tableScroll = new JScrollPane(vehicleTable);
        tableScroll.setBorder(BorderFactory.createTitledBorder("My Registered Vehicles"));
        root.add(form, BorderLayout.NORTH);
        root.add(tableScroll, BorderLayout.CENTER);
        return root;
    }

    private void refreshVehicles() {
        if (vehicleModel == null) return;
        vehicleModel.setRowCount(0);
        String sql = "SELECT registration_no, vehicle_type, model, age_years, mileage_km, " +
            "GREATEST(0, 100-age_years*2-FLOOR(mileage_km/10000)*2) AS health " +
            "FROM Vehicle WHERE customer_id=? ORDER BY registration_no";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) vehicleModel.addRow(new Object[]{
                    rs.getString("registration_no"), rs.getString("vehicle_type"),
                    rs.getString("model"), rs.getInt("age_years"), rs.getInt("mileage_km"),
                    rs.getInt("health") + "/100"
                });
            }
        } catch (SQLException ex) { error(ex); }
    }

    // ---------------- AI ADVISOR ----------------
    private JPanel buildAdvisorTab() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        advisorVehicleBox = new JComboBox<>();
        JButton analyze = new JButton("Analyze Symptoms");
        JTextField symptoms = new JTextField(35);
        top.add(new JLabel("My vehicle:"));
        top.add(advisorVehicleBox);
        top.add(new JLabel("Symptoms (e.g. brake noise, smoke):"));
        top.add(symptoms);
        top.add(analyze);
        root.add(top, BorderLayout.NORTH);
        advisorOutput = new JTextArea();
        advisorOutput.setEditable(false);
        advisorOutput.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        root.add(new JScrollPane(advisorOutput), BorderLayout.CENTER);

        loadVehicleItems(advisorVehicleBox);
        analyze.addActionListener(e -> safe(() -> {
            VehicleItem v = (VehicleItem) advisorVehicleBox.getSelectedItem();
            if (v == null) throw new IllegalArgumentException("Register a vehicle first.");
            String symptom = symptoms.getText().toLowerCase();
            String recommendation = "Routine inspection";
            if (symptom.contains("brake")) recommendation = "Brake inspection - possible worn brake pads";
            else if (symptom.contains("noise")) recommendation = "General inspection - check loose components";
            else if (symptom.contains("smoke")) recommendation = "Engine and exhaust inspection";
            else if (symptom.contains("overheat")) recommendation = "Cooling system inspection";
            else if (symptom.contains("battery")) recommendation = "Battery and alternator test";
            else if (symptom.contains("vibration")) recommendation = "Engine mounts and wheel balancing check";
            advisorOutput.setText(
                "========== AI SERVICE ADVISOR ==========\n" +
                "Vehicle: " + v.registration + " (" + v.model + ")\n" +
                "Reported symptoms: " + (symptom.isBlank() ? "None" : symptom) + "\n\n" +
                "Preliminary recommendation:\n" + recommendation + "\n\n" +
                "Note: This is a rule-based academic prototype, not a medical/technical diagnosis.\n" +
                "A qualified mechanic must inspect the vehicle before repairs.");
        }));
        return root;
    }

    // ---------------- BOOK SERVICE ----------------
    private JPanel buildBookingTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.setBorder(BorderFactory.createTitledBorder("Create a Service Booking"));
        vehicleBox = new JComboBox<>();
        serviceBox = new JComboBox<>();
        JTextField date = new JTextField(LocalDate.now().plusDays(1).toString());
        JButton book = new JButton("Confirm Booking");
        form.add(new JLabel("Select your vehicle:")); form.add(vehicleBox);
        form.add(new JLabel("Select service:")); form.add(serviceBox);
        form.add(new JLabel("Appointment date (YYYY-MM-DD):")); form.add(date);
        form.add(new JLabel("")); form.add(book);
        root.add(form, BorderLayout.NORTH);

        JTextArea note = new JTextArea(
            "Booking process uses a database transaction:\n" +
            "1. Insert booking header.\n2. Insert selected service line.\n" +
            "3. Commit only when both inserts succeed; otherwise rollback.");
        note.setEditable(false);
        note.setBackground(root.getBackground());
        root.add(note, BorderLayout.CENTER);

        loadVehicleItems(vehicleBox);
        loadServiceItems();
        book.addActionListener(e -> safe(() -> {
            VehicleItem v = (VehicleItem) vehicleBox.getSelectedItem();
            ServiceItem s = (ServiceItem) serviceBox.getSelectedItem();
            if (v == null || s == null) throw new IllegalArgumentException("Register a vehicle and choose a service.");
            Date.valueOf(date.getText().trim()); // validates date
            createBookingTransaction(v, s, date.getText().trim());
            refreshBookings();
            info("Booking confirmed! Your booking and service line were saved.");
        }));
        return root;
    }

    // ---------------- SERVICE CENTER COMPARISON ----------------
    private JPanel buildComparisonTab() {
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel controls = new JPanel(new GridLayout(0, 2, 8, 8));
        controls.setBorder(BorderFactory.createTitledBorder("Compare Private and Authorized Service Centers"));
        compareVehicleBox = new JComboBox<>();
        compareServiceBox = new JComboBox<>();
        compareDateField = new JTextField(LocalDate.now().plusDays(1).toString());
        JButton compare = new JButton("Compare Centers");
        controls.add(new JLabel("Select your vehicle:")); controls.add(compareVehicleBox);
        controls.add(new JLabel("Select repair / service:")); controls.add(compareServiceBox);
        controls.add(new JLabel("Appointment date (YYYY-MM-DD):")); controls.add(compareDateField);
        controls.add(new JLabel("")); controls.add(compare);

        comparisonModel = model("Center", "Type", "Brand", "Location", "Estimated Cost (Rs.)",
                                "Parts / Quality", "Estimated Parts Life", "Warranty", "Center ID");
        comparisonTable = new JTable(comparisonModel);
        style(comparisonTable);
        JScrollPane tableScroll = new JScrollPane(comparisonTable);
        tableScroll.setBorder(BorderFactory.createTitledBorder("Service Center Comparison"));

        JButton book = new JButton("Book Selected Center");
        JLabel note = new JLabel("  Indicative estimates only; confirm final price, parts and warranty with the center.");
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(note, BorderLayout.WEST);
        bottom.add(book, BorderLayout.EAST);

        root.add(controls, BorderLayout.NORTH);
        root.add(tableScroll, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);

        loadVehicleItems(compareVehicleBox);
        loadServiceItemsInto(compareServiceBox);
        compare.addActionListener(e -> safe(() -> loadCenterComparison()));
        book.addActionListener(e -> safe(() -> bookSelectedCenter()));
        return root;
    }

    private void refreshComparisonChoices() {
        loadVehicleItems(compareVehicleBox);
        loadServiceItemsInto(compareServiceBox);
    }

    private void loadServiceItemsInto(JComboBox<ServiceItem> combo) {
        if (combo == null) return;
        combo.removeAllItems();
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(
                 "SELECT service_id, service_name, base_price FROM ServiceType ORDER BY service_name")) {
            while (rs.next()) combo.addItem(new ServiceItem(
                rs.getInt("service_id"), rs.getString("service_name"), rs.getBigDecimal("base_price")));
        } catch (SQLException ex) { error(ex); }
    }

    private void loadCenterComparison() throws SQLException {
        VehicleItem vehicle = (VehicleItem) compareVehicleBox.getSelectedItem();
        ServiceItem service = (ServiceItem) compareServiceBox.getSelectedItem();
        if (vehicle == null || service == null)
            throw new IllegalArgumentException("Register a vehicle and select a service first.");

        comparisonModel.setRowCount(0);
        String sql = "SELECT sc.center_id, sc.center_name, sc.center_type, sc.brand_name, sc.location, " +
            "cs.price, cs.parts_type, cs.estimated_life_months, cs.warranty_months " +
            "FROM ServiceCenter sc JOIN CenterService cs ON sc.center_id=cs.center_id " +
            "WHERE cs.service_id=? AND (sc.center_type='PRIVATE' OR sc.brand_name IS NULL " +
            "OR LOWER(?) LIKE CONCAT('%', LOWER(sc.brand_name), '%') " +
            "OR LOWER(sc.brand_name) LIKE CONCAT('%', LOWER(?), '%')) " +
            "ORDER BY CASE WHEN sc.center_type='PRIVATE' THEN 0 ELSE 1 END, cs.price";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, service.id);
            // A saved model may be "Activa 6G" while the authorized brand key is "Activa".
            ps.setString(2, vehicle.model == null ? "" : vehicle.model.trim());
            ps.setString(3, vehicle.model == null ? "" : vehicle.model.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int lifeMonths = rs.getInt("estimated_life_months");
                    int warrantyMonths = rs.getInt("warranty_months");
                    comparisonModel.addRow(new Object[]{
                        rs.getString("center_name"), rs.getString("center_type"),
                        rs.getString("brand_name") == null ? "Multi-brand" : rs.getString("brand_name"),
                        rs.getString("location"), rs.getBigDecimal("price"),
                        rs.getString("parts_type"), formatMonths(lifeMonths), formatMonths(warrantyMonths),
                        rs.getInt("center_id")
                    });
                }
            }
        }
        // The final hidden column stores the database ID for booking.
        if (comparisonModel.getColumnCount() == 9) {
            comparisonTable.getColumnModel().getColumn(8).setMinWidth(0);
            comparisonTable.getColumnModel().getColumn(8).setMaxWidth(0);
            comparisonTable.getColumnModel().getColumn(8).setWidth(0);
        }
        if (comparisonModel.getRowCount() == 0)
            info("No comparison records found for this service and vehicle brand. Ask the admin to add center quotations.");
    }

    private String formatMonths(int months) {
        if (months <= 0) return "Not specified";
        if (months < 12) return months + " months";
        int years = months / 12;
        int remaining = months % 12;
        return years + " year(s)" + (remaining == 0 ? "" : " " + remaining + " month(s)");
    }

    private void bookSelectedCenter() throws SQLException {
        int row = comparisonTable.getSelectedRow();
        if (row < 0) throw new IllegalArgumentException("Compare centers and select one row first.");
        VehicleItem vehicle = (VehicleItem) compareVehicleBox.getSelectedItem();
        ServiceItem service = (ServiceItem) compareServiceBox.getSelectedItem();
        if (vehicle == null || service == null) throw new IllegalArgumentException("Select a vehicle and service.");
        String dateText = compareDateField.getText().trim();
        Date appointment = Date.valueOf(dateText);
        int centerId = (Integer) comparisonModel.getValueAt(row, 8);
        java.math.BigDecimal price = (java.math.BigDecimal) comparisonModel.getValueAt(row, 4);
        String centerName = comparisonModel.getValueAt(row, 0).toString();
        createCenterBookingTransaction(vehicle, service, centerId, price, appointment);
        refreshBookings();
        info("Booking confirmed at " + centerName + ". Estimated cost: Rs. " + price);
    }

    private void createCenterBookingTransaction(VehicleItem vehicle, ServiceItem service,
            int centerId, java.math.BigDecimal price, Date appointment) throws SQLException {
        boolean oldAutoCommit = con.getAutoCommit();
        try {
            con.setAutoCommit(false);
            int bookingId;
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO ServiceBooking(vehicle_id, service_center_id, appointment_date, booking_status) " +
                    "VALUES(?,?,?,'BOOKED')", Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, vehicle.id);
                ps.setInt(2, centerId);
                ps.setDate(3, appointment);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Could not obtain booking ID.");
                    bookingId = keys.getInt(1);
                }
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO BookingService(booking_id, service_id, agreed_price) VALUES(?,?,?)")) {
                ps.setInt(1, bookingId);
                ps.setInt(2, service.id);
                ps.setBigDecimal(3, price);
                ps.executeUpdate();
            }
            con.commit();
        } catch (SQLException ex) {
            con.rollback();
            throw ex;
        } finally {
            con.setAutoCommit(oldAutoCommit);
        }
    }

    private void createBookingTransaction(VehicleItem v, ServiceItem s, String date) throws SQLException {
        boolean oldAutoCommit = con.getAutoCommit();
        try {
            con.setAutoCommit(false);
            int bookingId;
            try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO ServiceBooking(vehicle_id, appointment_date, booking_status) " +
                "VALUES(?, ?, 'BOOKED')", Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, v.id);
                ps.setDate(2, Date.valueOf(date));
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Could not obtain booking ID.");
                    bookingId = keys.getInt(1);
                }
            }
            try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO BookingService(booking_id, service_id, agreed_price) VALUES(?,?,?)")) {
                ps.setInt(1, bookingId);
                ps.setInt(2, s.id);
                ps.setBigDecimal(3, s.price);
                ps.executeUpdate();
            }
            con.commit();
        } catch (SQLException ex) {
            con.rollback();
            throw ex;
        } finally {
            con.setAutoCommit(oldAutoCommit);
        }
    }

    private void loadServiceItems() {
        if (serviceBox == null) return;
        serviceBox.removeAllItems();
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT service_id, service_name, base_price FROM ServiceType ORDER BY service_name")) {
            while (rs.next()) serviceBox.addItem(new ServiceItem(
                rs.getInt(1), rs.getString(2), rs.getBigDecimal(3)));
        } catch (SQLException ex) { error(ex); }
    }

    // ---------------- CUSTOMER BOOKINGS / BILLING ----------------
    private JPanel buildHistoryTab() {
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        bookingModel = model("Booking ID", "Vehicle", "Appointment", "Service", "Service Center", "Estimate (Rs.)", "Status", "Payment");
        bookingTable = new JTable(bookingModel);
        style(bookingTable);
        root.add(new JScrollPane(bookingTable), BorderLayout.CENTER);
        JButton pay = new JButton("Pay Selected Booking");
        JButton refresh = new JButton("Refresh");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(refresh); buttons.add(pay);
        root.add(buttons, BorderLayout.SOUTH);
        refresh.addActionListener(e -> refreshBookings());
        pay.addActionListener(e -> safe(() -> paySelectedBooking()));
        return root;
    }

    private void refreshBookings() {
        if (bookingModel == null) return;
        bookingModel.setRowCount(0);
        String sql = "SELECT b.booking_id, v.registration_no, b.appointment_date, " +
            "GROUP_CONCAT(s.service_name SEPARATOR ', ') AS services, " +
            "COALESCE(sc.center_name, 'Not selected') AS service_center, " +
            "SUM(bs.agreed_price) AS total, b.booking_status, " +
            "COALESCE(p.payment_status,'UNPAID') AS payment_status " +
            "FROM ServiceBooking b JOIN Vehicle v ON b.vehicle_id=v.vehicle_id " +
            "LEFT JOIN ServiceCenter sc ON b.service_center_id=sc.center_id " +
            "JOIN BookingService bs ON b.booking_id=bs.booking_id " +
            "JOIN ServiceType s ON bs.service_id=s.service_id " +
            "LEFT JOIN Payment p ON b.booking_id=p.booking_id " +
            "WHERE v.customer_id=? GROUP BY b.booking_id, v.registration_no, b.appointment_date, " +
            "b.booking_status, sc.center_name, p.payment_status " +
            "ORDER BY b.booking_id DESC";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) bookingModel.addRow(new Object[]{
                    rs.getInt("booking_id"), rs.getString("registration_no"),
                    rs.getDate("appointment_date"), rs.getString("services"),
                    rs.getString("service_center"), rs.getBigDecimal("total"),
                    rs.getString("booking_status"), rs.getString("payment_status")
                });
            }
        } catch (SQLException ex) { error(ex); }
    }

    private void paySelectedBooking() throws SQLException {
        int row = bookingTable.getSelectedRow();
        if (row < 0) throw new IllegalArgumentException("Select one of your bookings first.");
        int bookingId = (Integer) bookingModel.getValueAt(row, 0);
        boolean oldAutoCommit = con.getAutoCommit();
        try {
            con.setAutoCommit(false);
            try (PreparedStatement check = con.prepareStatement(
                "SELECT SUM(bs.agreed_price) FROM ServiceBooking b JOIN Vehicle v ON b.vehicle_id=v.vehicle_id " +
                "JOIN BookingService bs ON b.booking_id=bs.booking_id " +
                "WHERE b.booking_id=? AND v.customer_id=? AND b.booking_status<>'CANCELLED' GROUP BY b.booking_id")) {
                check.setInt(1, bookingId); check.setInt(2, customerId);
                try (ResultSet rs = check.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Booking not found for this customer.");
                    java.math.BigDecimal amount = rs.getBigDecimal(1);
                    try (PreparedStatement insert = con.prepareStatement(
                        "INSERT INTO Payment(booking_id, amount, payment_method, payment_status) VALUES(?,?, 'DEMO', 'PAID')")) {
                        insert.setInt(1, bookingId); insert.setBigDecimal(2, amount);
                        insert.executeUpdate();
                    }
                    try (PreparedStatement update = con.prepareStatement(
                        "UPDATE ServiceBooking SET booking_status='CONFIRMED' WHERE booking_id=? " +
                        "AND EXISTS (SELECT 1 FROM Vehicle v WHERE v.vehicle_id=ServiceBooking.vehicle_id AND v.customer_id=?)")) {
                        update.setInt(1, bookingId); update.setInt(2, customerId);
                        update.executeUpdate();
                    }
                }
            }
            con.commit();
        } catch (SQLException ex) {
            con.rollback();
            throw ex;
        } finally {
            con.setAutoCommit(oldAutoCommit);
        }
        refreshBookings();
        info("Demo payment recorded successfully.");
    }

    // ---------------- DATA HELPERS ----------------
    private void refreshVehicleChoices() {
        loadVehicleItems(vehicleBox);
        loadVehicleItems(advisorVehicleBox);
    }

    private void loadVehicleItems(JComboBox<VehicleItem> combo) {
        if (combo == null) return;
        combo.removeAllItems();
        try (PreparedStatement ps = con.prepareStatement(
            "SELECT vehicle_id, registration_no, model FROM Vehicle WHERE customer_id=? ORDER BY registration_no")) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) combo.addItem(new VehicleItem(
                    rs.getInt(1), rs.getString(2), rs.getString(3)));
            }
        } catch (SQLException ex) { error(ex); }
    }

    private static class VehicleItem {
        int id; String registration, model;
        VehicleItem(int id, String registration, String model) {
            this.id = id; this.registration = registration; this.model = model;
        }
        public String toString() { return registration + " - " + model; }
    }

    private static class ServiceItem {
        int id; String name; java.math.BigDecimal price;
        ServiceItem(int id, String name, java.math.BigDecimal price) {
            this.id = id; this.name = name; this.price = price;
        }
        public String toString() { return name + " (Rs. " + price + ")"; }
    }

    // ---------------- UI / ERROR HELPERS ----------------
    private static GridBagConstraints constraints() {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(8, 8, 8, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        return g;
    }

    private static void addAt(JPanel p, GridBagConstraints g, Component c, int x, int y, int width) {
        g.gridx = x; g.gridy = y; g.gridwidth = width;
        p.add(c, g);
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private static void style(JTable table) {
        table.setRowHeight(25);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
    }

    private void safe(Task task) {
        try { task.run(); }
        catch (Exception ex) { error(ex); }
    }

    private void info(String text) {
        JOptionPane.showMessageDialog(this, text, "Vehicle Service", JOptionPane.INFORMATION_MESSAGE);
    }

    private void error(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }

    @FunctionalInterface private interface Task { void run() throws Exception; }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) {}
new VehicleServiceGUI();
        });
    }
}
