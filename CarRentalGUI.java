import java.awt.*;
import java.io.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Assignment 3: event-driven Swing interface for the Assignment 2 rental system. */
public class CarRentalGUI extends JFrame {

    private final RentalAgency agency = new RentalAgency("MSU Car Rental");
    private Customer customer;                       // created from the text fields

    // ===== GUI components =====
    final JTextField nameField = new JTextField(10);
    final JTextField licenceField = new JTextField(10);
    final JSpinner daysSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 30, 1));
    final JSpinner kmSpinner = new JSpinner(new SpinnerNumberModel(50, 1, 1000, 10));
    final JSlider energySlider = new JSlider(10, 100, 30);
    final JCheckBox turboBox = new JCheckBox("Turbo (sports car only)");
    final JButton rentButton = new JButton("Rent");
    final JButton driveButton = new JButton("Drive");
    final JButton refuelButton = new JButton("Refuel / Charge");
    final JButton returnButton = new JButton("Return");
    final JButton demoButton = new JButton("Compare All Cars");
    private final JProgressBar energyBar = new JProgressBar(0, 100);
    private final JLabel revenueLabel = new JLabel();
    private final JTextArea log = new JTextArea(11, 60);
    private final DefaultTableModel model = new DefaultTableModel(
            new String[] {"Type", "Car", "Rate / day", "Quote", "Energy", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) { return false; }
    };
    final JTable table = new JTable(model);

    public CarRentalGUI() {
        super("MSU Car Rental System");
        // base-class references (Car) holding base and derived objects
        agency.addCar(new Car("Toyota", "Vios", 2023, "Silver", 15000, 60, false, 120));
        agency.addCar(new Car("Honda", "City", 2024, "Blue", 8000, 45, false, 130));
        agency.addCar(new ElectricCar("Tesla", "Model3", 2024, "White", 5000, 80, 60, 250));
        agency.addCar(new SportsCar("Porsche", "911", 2023, "Red", 3000, 70, 308, 600));

        buildLayout();
        redirectOutput();
        addListeners();
        refresh();
        table.setRowSelectionInterval(0, 0);
    }

    private void buildLayout() {
        JLabel title = new JLabel("  MSU CAR RENTAL");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(Color.WHITE);
        title.setOpaque(true);
        title.setBackground(new Color(155, 17, 30));
        title.setPreferredSize(new Dimension(0, 46));
        add(title, BorderLayout.NORTH);

        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane tablePane = new JScrollPane(table);
        tablePane.setPreferredSize(new Dimension(640, 130));

        energySlider.setMajorTickSpacing(30);
        energySlider.setPaintLabels(true);
        energyBar.setStringPainted(true);
        energyBar.setPreferredSize(new Dimension(220, 22));

        JPanel controls = new JPanel(new GridLayout(0, 1, 0, 4));
        controls.setBorder(BorderFactory.createTitledBorder("Controls"));
        controls.add(row(new JLabel("Name:"), nameField, new JLabel("Licence:"), licenceField));
        controls.add(row(new JLabel("Days:"), daysSpinner, rentButton, returnButton));
        controls.add(row(new JLabel("Distance (km):"), kmSpinner, turboBox, driveButton));
        controls.add(row(new JLabel("Add energy (%):"), energySlider, refuelButton));
        controls.add(row(new JLabel("Selected car:"), energyBar, demoButton, revenueLabel));

        JPanel centre = new JPanel(new BorderLayout());
        centre.add(tablePane, BorderLayout.NORTH);
        centre.add(controls, BorderLayout.CENTER);
        add(centre, BorderLayout.CENTER);

        log.setEditable(false);
        log.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane logPane = new JScrollPane(log);
        logPane.setBorder(BorderFactory.createTitledBorder("Activity log"));
        add(logPane, BorderLayout.SOUTH);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel row(JComponent... parts) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        for (JComponent part : parts) {
            panel.add(part);
        }
        return panel;
    }

    /** Sends the System.out messages of the Assignment 2 classes to the log area. */
    private void redirectOutput() {
        System.setOut(new PrintStream(new OutputStream() {
            private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            @Override
            public void write(int b) {
                buffer.write(b);
                if (b == '\n') {
                    log.append(buffer.toString());
                    log.setCaretPosition(log.getDocument().getLength());
                    buffer.reset();
                }
            }
        }, true));
    }

    // ===== Event handling =====
    private void addListeners() {
        rentButton.addActionListener(e -> rent());
        driveButton.addActionListener(e -> drive());
        refuelButton.addActionListener(e -> refuel());
        returnButton.addActionListener(e -> returnCar());
        demoButton.addActionListener(e -> compareAll());
        daysSpinner.addChangeListener(e -> refresh());
        table.getSelectionModel().addListSelectionListener(e -> showSelected());
    }

    private Car selectedCar() {
        int row = table.getSelectedRow();
        return row < 0 ? null : agency.getCar(row);
    }

    /** Returns the active booking of the selected car, or null after warning the user. */
    private RentalBooking selectedBooking() {
        Car car = selectedCar();
        for (int id = 1; car != null && id < 1000; id++) {
            RentalBooking booking = agency.findActiveBooking(id);
            if (booking != null && booking.getCar() == car) {
                return booking;
            }
        }
        warn("Select a car that you have rented.");
        return null;
    }

    private void rent() {
        String name = nameField.getText().trim();
        String licence = licenceField.getText().trim();
        if (name.isEmpty() || licence.isEmpty()) {
            warn("Enter name and licence first.");
            return;
        }
        if (selectedCar() == null || !selectedCar().isAvailable()) {
            warn("Please select an available car.");
            return;
        }
        if (customer == null) {
            customer = new Customer(name, "C001", licence);
            nameField.setEditable(false);
            licenceField.setEditable(false);
        }
        agency.rentCar(customer, table.getSelectedRow() + 1, (int) daysSpinner.getValue());
        refresh();
    }

    private void drive() {
        RentalBooking booking = selectedBooking();
        if (booking == null) {
            return;
        }
        Car car = booking.getCar();
        if (!car.isEngineOn()) {
            car.startEngine();
        }
        if (car instanceof SportsCar) {               // feature unique to one subclass
            SportsCar sports = (SportsCar) car;
            if (turboBox.isSelected() && !sports.isTurboOn()) {
                sports.activateTurbo();
            } else if (!turboBox.isSelected() && sports.isTurboOn()) {
                sports.deactivateTurbo();
            }
        }
        car.drive((int) kmSpinner.getValue());        // POLYMORPHIC CALL
        refresh();
    }

    private void refuel() {
        RentalBooking booking = selectedBooking();
        if (booking != null) {
            booking.getCar().refuel(energySlider.getValue());   // POLYMORPHIC CALL
            refresh();
        }
    }

    private void returnCar() {
        RentalBooking booking = selectedBooking();
        if (booking != null) {
            agency.returnCar(booking.getBookingId());
            turboBox.setSelected(false);
            refresh();
        }
    }

    private void compareAll() {
        System.out.println("=== " + daysSpinner.getValue() + "-day price, before loyalty discount ===");
        for (int i = 0; i < agency.getFleetSize(); i++) {
            Car car = agency.getCar(i);               // base-class reference
            System.out.printf("  %-8s %-8s RM%.2f | %s%n", car.getCarType(), car.getModel(),
                    car.calculateRentalCost((int) daysSpinner.getValue()), car.getEnergyInfo());
        }
    }

    // ===== Display updates =====
    private void refresh() {
        int selected = table.getSelectedRow();
        model.setRowCount(0);
        for (int i = 0; i < agency.getFleetSize(); i++) {
            Car car = agency.getCar(i);
            model.addRow(new Object[] {car.getCarType(), car.getBrand() + " " + car.getModel(),
                    String.format("RM%.2f", car.getDailyRate()),
                    String.format("RM%.2f", car.calculateRentalCost((int) daysSpinner.getValue())),
                    String.format("%.1f%%", energyOf(car)),
                    car.isAvailable() ? "Available" : "Rented"});
        }
        if (selected >= 0) {
            table.setRowSelectionInterval(selected, selected);
        }
        revenueLabel.setText(String.format("Revenue: RM%.2f", agency.getRevenue()));
    }

    private double energyOf(Car car) {
        return car instanceof ElectricCar ? ((ElectricCar) car).getBatteryLevel() : car.getFuelLevel();
    }

    private void showSelected() {
        Car car = selectedCar();
        if (car != null) {
            energyBar.setValue((int) Math.round(energyOf(car)));
            energyBar.setString(car.getEnergyInfo());   // polymorphic
            turboBox.setEnabled(car instanceof SportsCar);
        }
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "Check input", JOptionPane.WARNING_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CarRentalGUI().setVisible(true));
    }
}
