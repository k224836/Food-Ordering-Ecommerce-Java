package com.university.foodordering;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Entry point for the GUI-based food ordering and e-commerce application.
 * Runtime account data and invoices are saved in the local data/ directory.
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // The application can use Swing's default look and feel.
            }
            new FoodOrderingApp().setVisible(true);
        });
    }
}

class FoodOrderingApp extends JFrame {
    private static final String AUTH_CARD = "authentication";
    private static final String MENU_CARD = "menu";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final UserRepository userRepository = new UserRepository();
    private final List<MenuItem> menuItems = createMenuItems();
    private final Map<String, Integer> quantities = new LinkedHashMap<>();

    private User currentUser;
    private JPanel menuCard;
    private JLabel walletBalanceLabel;
    private JLabel subtotalLabel;
    private JLabel taxLabel;
    private JLabel totalLabel;
    private JTextArea orderSummaryArea;

    FoodOrderingApp() {
        super("Food Ordering & E-Commerce Application");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(950, 720);
        setMinimumSize(new Dimension(780, 600));
        setLocationRelativeTo(null);

        for (MenuItem item : menuItems) {
            quantities.put(item.name, 0);
        }

        cards.add(buildAuthenticationScreen(), AUTH_CARD);
        add(cards);
    }

    private JPanel buildAuthenticationScreen() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBorder(new EmptyBorder(30, 30, 30, 30));
        outer.setBackground(new Color(245, 247, 250));

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(28, 34, 28, 34));
        panel.setBackground(Color.WHITE);
        panel.setPreferredSize(new Dimension(440, 440));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(7, 4, 7, 4);

        JLabel title = new JLabel("Food Ordering Application", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        panel.add(title, c);

        JLabel subtitle = new JLabel("Log in or create an account", SwingConstants.CENTER);
        subtitle.setForeground(Color.DARK_GRAY);
        c.gridy++;
        c.insets = new Insets(0, 4, 22, 4);
        panel.add(subtitle, c);

        JTextField nameField = new JTextField(22);
        JTextField emailField = new JTextField(22);
        JPasswordField passwordField = new JPasswordField(22);

        c.gridwidth = 1;
        c.gridy++;
        c.insets = new Insets(7, 4, 4, 10);
        panel.add(new JLabel("Name (required for registration)"), c);
        c.gridx = 1;
        c.insets = new Insets(7, 4, 4, 4);
        panel.add(nameField, c);

        c.gridx = 0;
        c.gridy++;
        c.insets = new Insets(7, 4, 4, 10);
        panel.add(new JLabel("Email"), c);
        c.gridx = 1;
        c.insets = new Insets(7, 4, 4, 4);
        panel.add(emailField, c);

        c.gridx = 0;
        c.gridy++;
        c.insets = new Insets(7, 4, 4, 10);
        panel.add(new JLabel("Password"), c);
        c.gridx = 1;
        c.insets = new Insets(7, 4, 4, 4);
        panel.add(passwordField, c);

        JButton registerButton = new JButton("Create Account");
        JButton loginButton = new JButton("Log In");
        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        buttons.add(registerButton);
        buttons.add(loginButton);

        c.gridx = 0;
        c.gridy++;
        c.gridwidth = 2;
        c.insets = new Insets(24, 4, 8, 4);
        panel.add(buttons, c);

        JLabel note = new JLabel(
                "Demo application: account details are stored locally on this computer.",
                SwingConstants.CENTER);
        note.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        note.setForeground(Color.GRAY);
        c.gridy++;
        c.insets = new Insets(8, 4, 0, 4);
        panel.add(note, c);

        registerButton.addActionListener(event -> {
            String name = nameField.getText().trim();
            String email = emailField.getText().trim();
            char[] password = passwordField.getPassword();
            try {
                User createdUser = userRepository.register(name, email, password);
                passwordField.setText("");
                JOptionPane.showMessageDialog(this,
                        "Account created successfully. You are now logged in.",
                        "Registration complete", JOptionPane.INFORMATION_MESSAGE);
                showMenuFor(createdUser);
            } catch (IllegalArgumentException | IOException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        "Could not create account", JOptionPane.ERROR_MESSAGE);
            } finally {
                java.util.Arrays.fill(password, '\0');
            }
        });

        loginButton.addActionListener(event -> {
            String email = emailField.getText().trim();
            char[] password = passwordField.getPassword();
            try {
                User user = userRepository.authenticate(email, password);
                passwordField.setText("");
                if (user == null) {
                    JOptionPane.showMessageDialog(this, "Incorrect email or password.",
                            "Login failed", JOptionPane.ERROR_MESSAGE);
                } else {
                    showMenuFor(user);
                }
            } finally {
                java.util.Arrays.fill(password, '\0');
            }
        });

        outer.add(panel);
        return outer;
    }

    private void showMenuFor(User user) {
        currentUser = user;
        for (MenuItem item : menuItems) {
            quantities.put(item.name, 0);
        }
        if (menuCard != null) {
            cards.remove(menuCard);
        }
        menuCard = buildMenuScreen();
        cards.add(menuCard, MENU_CARD);
        cardLayout.show(cards, MENU_CARD);
        refreshOrderSummary();
    }

    private JPanel buildMenuScreen() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel header = new JPanel(new BorderLayout(12, 0));
        JLabel heading = new JLabel("MENU");
        heading.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        JLabel greeting = new JLabel("Welcome, " + currentUser.name);
        greeting.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));

        JPanel accountPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        walletBalanceLabel = new JLabel();
        JButton addFundsButton = new JButton("Add Demo Funds");
        JButton logoutButton = new JButton("Log Out");
        accountPanel.add(walletBalanceLabel);
        accountPanel.add(addFundsButton);
        accountPanel.add(logoutButton);

        JPanel headingPanel = new JPanel(new BorderLayout());
        headingPanel.add(heading, BorderLayout.WEST);
        headingPanel.add(greeting, BorderLayout.CENTER);
        header.add(headingPanel, BorderLayout.WEST);
        header.add(accountPanel, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JPanel itemGrid = new JPanel(new GridLayout(0, 2, 12, 12));
        for (MenuItem item : menuItems) {
            itemGrid.add(buildMenuItemCard(item));
        }
        JScrollPane menuScroll = new JScrollPane(itemGrid);
        menuScroll.setBorder(null);
        root.add(menuScroll, BorderLayout.CENTER);

        JPanel summaryPanel = new JPanel(new BorderLayout(12, 4));
        summaryPanel.setBorder(new LineBorder(new Color(210, 215, 220), 1, true));
        summaryPanel.setPreferredSize(new Dimension(100, 145));

        orderSummaryArea = new JTextArea(4, 35);
        orderSummaryArea.setEditable(false);
        orderSummaryArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        orderSummaryArea.setBorder(new EmptyBorder(6, 8, 6, 8));
        JScrollPane summaryScroll = new JScrollPane(orderSummaryArea);
        summaryScroll.setBorder(null);
        summaryPanel.add(summaryScroll, BorderLayout.CENTER);

        JPanel totalsAndCheckout = new JPanel(new GridLayout(0, 1, 2, 2));
        totalsAndCheckout.setBorder(new EmptyBorder(6, 8, 6, 8));
        subtotalLabel = new JLabel();
        taxLabel = new JLabel();
        totalLabel = new JLabel();
        totalLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        JButton checkoutButton = new JButton("Proceed to Checkout");
        totalsAndCheckout.add(subtotalLabel);
        totalsAndCheckout.add(taxLabel);
        totalsAndCheckout.add(totalLabel);
        totalsAndCheckout.add(checkoutButton);
        summaryPanel.add(totalsAndCheckout, BorderLayout.EAST);
        root.add(summaryPanel, BorderLayout.SOUTH);

        addFundsButton.addActionListener(event -> addWalletFunds());
        logoutButton.addActionListener(event -> {
            currentUser = null;
            cardLayout.show(cards, AUTH_CARD);
        });
        checkoutButton.addActionListener(event -> openCheckoutDialog());

        refreshWalletLabel();
        return root;
    }

    private JPanel buildMenuItemCard(MenuItem item) {
        JPanel card = new JPanel(new BorderLayout(6, 6));
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(215, 220, 225), 1, true),
                new EmptyBorder(10, 12, 10, 12)));

        JLabel name = new JLabel(item.name);
        name.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        JLabel price = new JLabel("Price: " + money(item.price)
                + "   Tax: " + item.taxRate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "%");
        JLabel description = new JLabel(item.description);
        description.setForeground(Color.DARK_GRAY);

        JPanel text = new JPanel(new GridLayout(0, 1, 2, 2));
        text.setOpaque(false);
        text.add(name);
        text.add(price);
        text.add(description);
        card.add(text, BorderLayout.CENTER);

        JLabel quantityLabel = new JLabel("0", SwingConstants.CENTER);
        quantityLabel.setPreferredSize(new Dimension(28, 26));
        JButton minus = new JButton("-");
        JButton plus = new JButton("+");
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        controls.add(minus);
        controls.add(quantityLabel);
        controls.add(plus);
        card.add(controls, BorderLayout.EAST);

        plus.addActionListener(event -> {
            quantities.put(item.name, quantities.get(item.name) + 1);
            quantityLabel.setText(String.valueOf(quantities.get(item.name)));
            refreshOrderSummary();
        });
        minus.addActionListener(event -> {
            int current = quantities.get(item.name);
            if (current > 0) {
                quantities.put(item.name, current - 1);
                quantityLabel.setText(String.valueOf(current - 1));
                refreshOrderSummary();
            }
        });
        return card;
    }

    private void refreshOrderSummary() {
        BigDecimal subtotal = calculateSubtotal();
        BigDecimal tax = calculateTax();
        BigDecimal total = subtotal.add(tax).setScale(2, RoundingMode.HALF_UP);

        StringBuilder summary = new StringBuilder();
        boolean hasItems = false;
        for (MenuItem item : menuItems) {
            int quantity = quantities.get(item.name);
            if (quantity > 0) {
                hasItems = true;
                summary.append(String.format(Locale.US, "%-18s x %-3d %s%n",
                        item.name, quantity, money(item.price.multiply(BigDecimal.valueOf(quantity)))));
            }
        }
        if (!hasItems) {
            summary.append("Your order is empty. Select items from the menu.");
        }
        orderSummaryArea.setText(summary.toString());
        subtotalLabel.setText("Subtotal: " + money(subtotal));
        taxLabel.setText("Tax: " + money(tax));
        totalLabel.setText("Total: " + money(total));
    }

    private BigDecimal calculateSubtotal() {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (MenuItem item : menuItems) {
            int quantity = quantities.get(item.name);
            subtotal = subtotal.add(item.price.multiply(BigDecimal.valueOf(quantity)));
        }
        return subtotal.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateTax() {
        BigDecimal tax = BigDecimal.ZERO;
        for (MenuItem item : menuItems) {
            int quantity = quantities.get(item.name);
            BigDecimal lineTax = item.price
                    .multiply(BigDecimal.valueOf(quantity))
                    .multiply(item.taxRate);
            tax = tax.add(lineTax);
        }
        return tax.setScale(2, RoundingMode.HALF_UP);
    }

    private void refreshWalletLabel() {
        if (walletBalanceLabel != null && currentUser != null) {
            walletBalanceLabel.setText("Demo wallet: " + money(currentUser.wallet));
        }
    }

    private void addWalletFunds() {
        String amountText = JOptionPane.showInputDialog(this,
                "Enter the amount to add to your demo wallet:", "Add Demo Funds", JOptionPane.PLAIN_MESSAGE);
        if (amountText == null) {
            return;
        }
        try {
            BigDecimal amount = new BigDecimal(amountText.trim()).setScale(2, RoundingMode.HALF_UP);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new NumberFormatException("Amount must be greater than zero.");
            }
            currentUser.wallet = currentUser.wallet.add(amount);
            userRepository.save(currentUser);
            refreshWalletLabel();
            JOptionPane.showMessageDialog(this, "Demo funds added successfully.");
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid positive amount.",
                    "Invalid amount", JOptionPane.ERROR_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not save wallet balance: " + ex.getMessage(),
                    "Storage error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openCheckoutDialog() {
        if (calculateSubtotal().compareTo(BigDecimal.ZERO) <= 0) {
            JOptionPane.showMessageDialog(this, "Please add at least one item to your order.",
                    "Empty order", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(this, "Checkout", true);
        dialog.setSize(510, 530);
        dialog.setLocationRelativeTo(this);
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(18, 22, 18, 22));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(7, 6, 7, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        JTextField addressField = new JTextField(25);
        JTextField phoneField = new JTextField(25);
        ButtonGroup paymentGroup = new ButtonGroup();
        JRadioButton walletOption = new JRadioButton("Wallet");
        JRadioButton cashOption = new JRadioButton("Cash");
        JRadioButton cardOption = new JRadioButton("Card (demo only)");
        paymentGroup.add(walletOption);
        paymentGroup.add(cashOption);
        paymentGroup.add(cardOption);
        cashOption.setSelected(true);

        ButtonGroup deliveryGroup = new ButtonGroup();
        JRadioButton urgentOption = new JRadioButton("Urgent");
        JRadioButton standardOption = new JRadioButton("On turn / standard");
        deliveryGroup.add(urgentOption);
        deliveryGroup.add(standardOption);
        standardOption.setSelected(true);

        int row = 0;
        addFormRow(panel, c, row++, "Delivery address", addressField);
        addFormRow(panel, c, row++, "Phone number", phoneField);
        addFormRow(panel, c, row++, "Payment method", radioPanel(walletOption, cashOption, cardOption));
        addFormRow(panel, c, row++, "Delivery preference", radioPanel(urgentOption, standardOption));

        JLabel total = new JLabel("Order total: " + money(calculateSubtotal().add(calculateTax())));
        total.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        c.gridx = 0;
        c.gridy = row++;
        c.gridwidth = 2;
        panel.add(total, c);

        JButton placeOrderButton = new JButton("Place Order");
        JButton cancelButton = new JButton("Cancel");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancelButton);
        buttons.add(placeOrderButton);
        c.gridy = row;
        panel.add(buttons, c);

        cancelButton.addActionListener(event -> dialog.dispose());
        placeOrderButton.addActionListener(event -> {
            String address = addressField.getText().trim();
            String phone = phoneField.getText().trim();
            if (address.isEmpty() || phone.isEmpty()) {
                showCheckoutError(dialog, "Please enter both your address and phone number.");
                return;
            }
            if (!phone.matches("[0-9+()\\-\\s]{7,20}")) {
                showCheckoutError(dialog, "Please enter a valid phone number.");
                return;
            }
            if (!walletOption.isSelected() && !cashOption.isSelected() && !cardOption.isSelected()) {
                showCheckoutError(dialog, "Please select a payment method.");
                return;
            }
            if (!urgentOption.isSelected() && !standardOption.isSelected()) {
                showCheckoutError(dialog, "Please select a delivery preference.");
                return;
            }

            BigDecimal subtotal = calculateSubtotal();
            BigDecimal tax = calculateTax();
            BigDecimal totalAmount = subtotal.add(tax).setScale(2, RoundingMode.HALF_UP);
            String paymentMethod = walletOption.isSelected() ? "Wallet"
                    : cashOption.isSelected() ? "Cash" : "Card (demo only; no charge processed)";
            String deliveryPreference = urgentOption.isSelected() ? "Urgent" : "On turn / standard";

            if (walletOption.isSelected() && currentUser.wallet.compareTo(totalAmount) < 0) {
                showCheckoutError(dialog, "Your wallet does not have enough funds. Add demo funds or choose another payment method.");
                return;
            }

            BigDecimal previousWallet = currentUser.wallet;
            if (walletOption.isSelected()) {
                currentUser.wallet = currentUser.wallet.subtract(totalAmount);
            }
            try {
                if (walletOption.isSelected()) {
                    userRepository.save(currentUser);
                }
                Path invoice = createInvoice(address, phone, paymentMethod,
                        deliveryPreference, subtotal, tax, totalAmount);
                dialog.dispose();
                refreshWalletLabel();
                JOptionPane.showMessageDialog(this,
                        "Order placed successfully.\nInvoice saved to:\n" + invoice.toAbsolutePath(),
                        "Order complete", JOptionPane.INFORMATION_MESSAGE);
                for (MenuItem item : menuItems) {
                    quantities.put(item.name, 0);
                }
                refreshOrderSummary();
            } catch (IOException ex) {
                currentUser.wallet = previousWallet;
                try {
                    userRepository.save(currentUser);
                } catch (IOException ignored) {
                    // Preserve the original error for the user; the wallet file may need attention.
                }
                showCheckoutError(dialog, "Could not complete the order: " + ex.getMessage());
            }
        });

        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }

    private void addFormRow(JPanel panel, GridBagConstraints c, int row, String label, JComponent component) {
        c.gridy = row;
        c.gridx = 0;
        c.gridwidth = 1;
        c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        panel.add(component, c);
    }

    private JPanel radioPanel(JRadioButton... buttons) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        for (JRadioButton button : buttons) {
            panel.add(button);
        }
        return panel;
    }

    private void showCheckoutError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Checkout", JOptionPane.WARNING_MESSAGE);
    }

    private Path createInvoice(String address, String phone, String paymentMethod,
                               String deliveryPreference, BigDecimal subtotal,
                               BigDecimal tax, BigDecimal total) throws IOException {
        Path invoiceDirectory = UserRepository.DATA_DIRECTORY.resolve("invoices");
        Files.createDirectories(invoiceDirectory);

        LocalDateTime now = LocalDateTime.now();
        String timestamp = now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String safeEmail = currentUser.email.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path invoicePath = invoiceDirectory.resolve("invoice-" + safeEmail + "-" + timestamp
                + "-" + UUID.randomUUID().toString().substring(0, 8) + ".txt");

        StringBuilder invoice = new StringBuilder();
        invoice.append("FOOD ORDERING APPLICATION - INVOICE\n");
        invoice.append("===================================\n");
        invoice.append("Date: ").append(now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append('\n');
        invoice.append("Customer: ").append(currentUser.name).append('\n');
        invoice.append("Email: ").append(currentUser.email).append('\n');
        invoice.append("Address: ").append(address).append('\n');
        invoice.append("Phone: ").append(phone).append('\n');
        invoice.append("Payment: ").append(paymentMethod).append('\n');
        invoice.append("Delivery: ").append(deliveryPreference).append("\n\n");
        invoice.append("ITEMS\n-----\n");
        for (MenuItem item : menuItems) {
            int quantity = quantities.get(item.name);
            if (quantity > 0) {
                invoice.append(item.name).append(" x ").append(quantity)
                        .append(" = ").append(money(item.price.multiply(BigDecimal.valueOf(quantity))))
                        .append('\n');
            }
        }
        invoice.append("\nSubtotal: ").append(money(subtotal)).append('\n');
        invoice.append("Tax: ").append(money(tax)).append('\n');
        invoice.append("TOTAL: ").append(money(total)).append('\n');
        if ("Card (demo only; no charge processed)".equals(paymentMethod)) {
            invoice.append("\nNOTE: This project does not process real card payments.\n");
        }
        Files.write(invoicePath, invoice.toString().getBytes(StandardCharsets.UTF_8));
        return invoicePath;
    }

    private static String money(BigDecimal amount) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.US);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        return "Rs. " + format.format(amount.setScale(2, RoundingMode.HALF_UP));
    }

    private static List<MenuItem> createMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(new MenuItem("Pizza", "Classic pizza", "500", "0.05"));
        items.add(new MenuItem("Burger", "Beef burger", "1000", "0.07"));
        items.add(new MenuItem("French Fries", "Crispy fries", "250", "0.03"));
        items.add(new MenuItem("Arabian Rice", "Arabian-style rice", "600", "0.07"));
        items.add(new MenuItem("Wings", "Chicken wings", "50", "0.10"));
        items.add(new MenuItem("Ice-Cream", "Ice cream", "100", "0.06"));
        items.add(new MenuItem("BBQ", "Barbecue serving", "650", "0.02"));
        items.add(new MenuItem("Roll", "Chicken roll", "100", "0.10"));
        return items;
    }
}

class MenuItem {
    final String name;
    final String description;
    final BigDecimal price;
    final BigDecimal taxRate;

    MenuItem(String name, String description, String price, String taxRate) {
        this.name = name;
        this.description = description;
        this.price = new BigDecimal(price);
        this.taxRate = new BigDecimal(taxRate);
    }
}

class User {
    final String name;
    final String email;
    final String passwordSalt;
    final String passwordHash;
    BigDecimal wallet;

    User(String name, String email, String passwordSalt, String passwordHash, BigDecimal wallet) {
        this.name = name;
        this.email = email;
        this.passwordSalt = passwordSalt;
        this.passwordHash = passwordHash;
        this.wallet = wallet;
    }
}

/** Local file-based account storage. Passwords are stored as salted PBKDF2 hashes. */
class UserRepository {
    static final Path DATA_DIRECTORY = Path.of("data");
    private static final Path USERS_FILE = DATA_DIRECTORY.resolve("users.txt");
    private static final int SALT_LENGTH = 16;
    private static final int HASH_LENGTH_BITS = 256;
    private static final int PBKDF2_ITERATIONS = 120_000;

    private final Map<String, User> users = new LinkedHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();

    UserRepository() {
        try {
            load();
        } catch (IOException ex) {
            throw new IllegalStateException("Could not load local account data: " + ex.getMessage(), ex);
        }
    }

    synchronized User register(String name, String email, char[] password) throws IOException {
        String cleanName = name == null ? "" : name.trim();
        String cleanEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);

        if (cleanName.isEmpty()) {
            throw new IllegalArgumentException("Please enter your name.");
        }
        if (!cleanEmail.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        if (password == null || password.length < 6) {
            throw new IllegalArgumentException("Password must contain at least 6 characters.");
        }
        if (users.containsKey(cleanEmail)) {
            throw new IllegalArgumentException("An account with this email address already exists.");
        }

        byte[] salt = new byte[SALT_LENGTH];
        secureRandom.nextBytes(salt);
        String saltText = Base64.getEncoder().encodeToString(salt);
        String hashText = hashPassword(password, salt);
        User user = new User(cleanName, cleanEmail, saltText, hashText, BigDecimal.ZERO.setScale(2));
        users.put(cleanEmail, user);
        try {
            writeAll();
        } catch (IOException ex) {
            users.remove(cleanEmail);
            throw ex;
        }
        return user;
    }

    synchronized User authenticate(String email, char[] password) {
        String cleanEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        User user = users.get(cleanEmail);
        if (user == null || password == null) {
            return null;
        }
        try {
            byte[] salt = Base64.getDecoder().decode(user.passwordSalt);
            byte[] expectedHash = Base64.getDecoder().decode(user.passwordHash);
            byte[] suppliedHash = Base64.getDecoder().decode(hashPassword(password, salt));
            return MessageDigest.isEqual(expectedHash, suppliedHash) ? user : null;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    synchronized void save(User user) throws IOException {
        users.put(user.email, user);
        writeAll();
    }

    private void load() throws IOException {
        if (!Files.exists(USERS_FILE)) {
            return;
        }
        List<String> lines = Files.readAllLines(USERS_FILE, StandardCharsets.UTF_8);
        for (String line : lines) {
            if (line.trim().isEmpty()) {
                continue;
            }
            try {
                String[] parts = line.split("\\|", -1);
                if (parts.length != 5) {
                    continue;
                }
                String name = decode(parts[0]);
                String email = decode(parts[1]);
                String salt = parts[2];
                String hash = parts[3];
                BigDecimal wallet = new BigDecimal(parts[4]).setScale(2, RoundingMode.HALF_UP);
                users.put(email, new User(name, email, salt, hash, wallet));
            } catch (IllegalArgumentException ex) {
                // Ignore malformed lines instead of preventing the application from opening.
            }
        }
    }

    private void writeAll() throws IOException {
        Files.createDirectories(DATA_DIRECTORY);
        List<String> lines = new ArrayList<>();
        for (User user : users.values()) {
            lines.add(encode(user.name) + "|" + encode(user.email) + "|"
                    + user.passwordSalt + "|" + user.passwordHash + "|" + user.wallet.toPlainString());
        }
        Path temporaryFile = DATA_DIRECTORY.resolve("users.txt.tmp");
        Files.write(temporaryFile, lines, StandardCharsets.UTF_8);
        try {
            Files.move(temporaryFile, USERS_FILE,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temporaryFile, USERS_FILE, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private static String hashPassword(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, PBKDF2_ITERATIONS, HASH_LENGTH_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return Base64.getEncoder().encodeToString(factory.generateSecret(spec).getEncoded());
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Password hashing is unavailable on this Java installation.", ex);
        } finally {
            spec.clearPassword();
        }
    }
}
