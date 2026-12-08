package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import interface_adapter.account.AccountState;
import interface_adapter.account.AccountViewModel;
import interface_adapter.account.LoginController;
import interface_adapter.account.SignupController;

/**
 * Login &amp; Registration Swing view.
 *
 * <p><b>Owner: Track A (Data Platform &amp; Auth Lead)</b>
 */
public final class AccountView extends JPanel implements PropertyChangeListener {

    private static final int SECTION_GAP = 12;
    private static final int OUTER_MARGIN = 32;
    private static final int FIELD_PADDING = 6;
    private static final int CARD_PADDING = 32;
    private static final int HEADING_GAP = 4;
    private static final String EMPTY_FEEDBACK = " ";

    private final AccountViewModel viewModel;
    private final JTabbedPane tabs = new JTabbedPane();
    private final JTextField loginUsernameField = new JTextField(18);
    private final JPasswordField loginPasswordField = new JPasswordField(18);
    private final JTextField signupUsernameField = new JTextField(18);
    private final JPasswordField signupPasswordField = new JPasswordField(18);
    private final JPasswordField signupConfirmField = new JPasswordField(18);
    private final JButton loginButton = new JButton("Log In");
    private final JButton signupButton = new JButton("Create Account");
    private final JLabel feedbackLabel = new JLabel(EMPTY_FEEDBACK);

    private int submittedTab;
    private LoginController loginController;
    private SignupController signupController;

    public AccountView(AccountViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel must not be null");
        this.viewModel.addPropertyChangeListener(this);

        setLayout(new BorderLayout());
        setBackground(CampusStyle.PAPER);
        CampusStyle.select(loginButton, true);
        CampusStyle.select(signupButton, true);
        add(new Hero(), BorderLayout.WEST);

        tabs.addTab("Login", buildLoginPanel());
        tabs.addTab("Sign Up", buildSignupPanel());
        tabs.addChangeListener(event -> feedbackLabel.setText(EMPTY_FEEDBACK));
        tabs.setBackground(CampusStyle.WHITE);
        tabs.putClientProperty("JTabbedPane.tabAreaAlignment", "fill");
        tabs.putClientProperty("JTabbedPane.tabWidthMode", "equal");
        tabs.putClientProperty("JTabbedPane.showContentSeparator", true);
        add(buildStage(), BorderLayout.CENTER);
    }

    private JPanel buildStage() {
        final JLabel welcome = CampusStyle.label("Welcome to CampusBuddy", CampusStyle.HEADLINE, true);
        final JLabel hint = CampusStyle.caption("Log in or create an account to get started.");
        final JPanel heading = new JPanel(new Stack(HEADING_GAP));
        heading.setOpaque(false);
        heading.add(welcome);
        heading.add(hint);

        feedbackLabel.setHorizontalAlignment(JLabel.CENTER);
        feedbackLabel.setFont(CampusStyle.medium(CampusStyle.SMALL));
        final CampusCard card = new CampusCard(CampusStyle.WHITE);
        card.setLayout(new BorderLayout(0, CampusStyle.SECTION));
        card.setPadding(CARD_PADDING);
        card.add(heading, BorderLayout.NORTH);
        card.add(tabs, BorderLayout.CENTER);
        card.add(feedbackLabel, BorderLayout.SOUTH);
        final JPanel stage = new JPanel(new GridBagLayout());
        stage.setBackground(CampusStyle.PAPER);
        stage.setBorder(BorderFactory.createEmptyBorder(OUTER_MARGIN, OUTER_MARGIN, OUTER_MARGIN, OUTER_MARGIN));
        stage.add(card);
        return stage;
    }

    public String getViewName() {
        return viewModel.getViewName();
    }

    public void setLoginController(LoginController loginController) {
        this.loginController = loginController;
    }

    public void setSignupController(SignupController signupController) {
        this.signupController = signupController;
    }

    private JPanel buildLoginPanel() {
        final JPanel panel = form();
        field(panel, "Username:", loginUsernameField, "Your CampusBuddy username");
        field(panel, "Password:", loginPasswordField, "Password");
        loginButton.addActionListener(
                event -> {
                    if (loginController != null) {
                        final String username = loginUsernameField.getText();
                        final String password = new String(loginPasswordField.getPassword());
                        submit(() -> loginController.execute(username, password));
                    }
                });
        loginPasswordField.addActionListener(event -> loginButton.doClick());
        submitRow(panel, loginButton);
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.anchor = GridBagConstraints.SOUTH;
        final JLabel hint = CampusStyle.caption("New here? Open the Sign Up tab to create an account.");
        hint.setForeground(CampusStyle.FAINT);
        panel.add(hint, gbc);
        return panel;
    }

    private JPanel buildSignupPanel() {
        final JPanel panel = form();
        field(panel, "Username:", signupUsernameField, "Pick a username");
        field(panel, "Password:", signupPasswordField, "At least 8 characters");
        field(panel, "Confirm Password:", signupConfirmField, "Repeat the password");
        signupButton.addActionListener(
                event -> {
                    if (signupController != null) {
                        final String username = signupUsernameField.getText();
                        final String password = new String(signupPasswordField.getPassword());
                        final String confirmation = new String(signupConfirmField.getPassword());
                        submit(() -> signupController.execute(username, password, confirmation));
                    }
                });
        signupConfirmField.addActionListener(event -> signupButton.doClick());
        submitRow(panel, signupButton);
        return panel;
    }

    private static JPanel form() {
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(CampusStyle.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(SECTION_GAP, 2, 2, 2));
        return panel;
    }

    private static void field(JPanel panel, String caption, JTextField input, String placeholder) {
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(FIELD_PADDING, 0, 2, 0);
        final JLabel label = new JLabel(caption);
        label.setFont(CampusStyle.medium(CampusStyle.SMALL));
        label.setForeground(CampusStyle.MUTED);
        label.setLabelFor(input);
        panel.add(label, gbc);
        gbc.insets = new Insets(2, 0, FIELD_PADDING, 0);
        input.putClientProperty("JTextField.placeholderText", placeholder);
        if (input instanceof JPasswordField) {
            input.putClientProperty("FlatLaf.style", "showRevealButton: true");
        }
        panel.add(input, gbc);
    }

    private static void submitRow(JPanel panel, JButton button) {
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.insets = new Insets(SECTION_GAP, 0, 0, 0);
        button.setFont(CampusStyle.display(CampusStyle.BODY));
        button.setMargin(new Insets(CampusStyle.GAP - 1, SECTION_GAP, CampusStyle.GAP - 1, SECTION_GAP));
        panel.add(button, gbc);
    }

    private void submit(Runnable request) {
        submittedTab = tabs.getSelectedIndex();
        loginButton.setEnabled(false);
        signupButton.setEnabled(false);
        CompletableFuture.runAsync(request).whenComplete((unused, error) -> {
            SwingUtilities.invokeLater(() -> {
                loginButton.setEnabled(true);
                signupButton.setEnabled(true);
                if (error != null) {
                    showFormError("Could not complete the request. Please try again.");
                }
            });
        });
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (AccountViewModel.STATE_PROPERTY.equals(evt.getPropertyName())) {
            final AccountState state = (AccountState) evt.getNewValue();
            if (SwingUtilities.isEventDispatchThread()) {
                showFeedback(state);
            }
            else {
                SwingUtilities.invokeLater(() -> showFeedback(state));
            }
        }
    }

    private void showFeedback(AccountState state) {
        if (!state.getErrorMessage().isBlank()) {
            showFormError(state.getErrorMessage());
        }
        else {
            tabs.setSelectedIndex(0);
            loginUsernameField.setText("");
            signupUsernameField.setText("");
            loginPasswordField.setText("");
            signupPasswordField.setText("");
            signupConfirmField.setText("");
            feedbackLabel.setForeground(CampusStyle.SUCCESS);
            if (state.getStatusMessage().isEmpty()) {
                feedbackLabel.setText(EMPTY_FEEDBACK);
            }
            else {
                feedbackLabel.setText(state.getStatusMessage());
            }
        }
    }

    private void showFormError(String message) {
        if (tabs.getSelectedIndex() == submittedTab) {
            feedbackLabel.setForeground(CampusStyle.ERROR);
            feedbackLabel.setText(message);
        }
    }

    /** Brand panel beside the form: wordmark, promise and three things students do here. */
    private static final class Hero extends JPanel {
        private static final int MIN_WIDTH = 380;
        private static final int MAX_WIDTH = 560;
        private static final int SHARE = 44;
        private static final int HEADLINE = 36;
        private static final int EDGE = 44;
        private static final Color TOP = new Color(0x1A5540);
        private static final Color BOTTOM = new Color(0x0D2A20);
        private static final Color SOFT = new Color(0xC5D8CD);
        private static final Color POINT = new Color(0xE6F0EA);
        private static final Color FOOTNOTE = new Color(0x86A696);
        private static final Color GLOW = new Color(255, 255, 255, 10);
        private static final Color EMBER = new Color(243, 191, 85, 26);
        private static final int HEAD_ROOM = EDGE - 8;
        private static final int FOOT_ROOM = EDGE - 12;
        private static final int PERCENT = 100;
        private static final int THIRD = 3;
        private static final float SWEEP = 0.4f;
        private static final String DOT = "\u00b7";

        Hero() {
            super(new BorderLayout());
            setBorder(BorderFactory.createEmptyBorder(HEAD_ROOM, EDGE, FOOT_ROOM, EDGE));
            final JLabel brand = CampusStyle.label("CampusBuddy", CampusStyle.PAD, true);
            brand.setIcon(new CampusMark(CARD_PADDING + 2));
            brand.setIconTextGap(SECTION_GAP);
            brand.setForeground(Color.WHITE);
            final JPanel pitch = new JPanel(new Stack(0));
            pitch.setOpaque(false);
            pitch.add(headline("Find your people"));
            pitch.add(headline("on campus."));
            final javax.swing.JTextArea promise = AgendaCards.copy(
                    "Study tables, pickup games and course buddies for University of Toronto students.",
                    CampusStyle.BODY + 1, SOFT);
            promise.setBorder(BorderFactory.createEmptyBorder(SECTION_GAP + 2, 0, CampusStyle.PAGE, 0));
            pitch.add(promise);
            pitch.add(point(CampusIcon.Shape.COMPASS, "Join activities that fit your week"));
            pitch.add(point(CampusIcon.Shape.USERS, "Meet classmates from your own courses"));
            pitch.add(point(CampusIcon.Shape.CALENDAR, "Keep every plan in one calendar"));
            final JPanel middle = new JPanel(new GridBagLayout());
            middle.setOpaque(false);
            final GridBagConstraints gbc = new GridBagConstraints();
            gbc.weightx = 1;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            middle.add(pitch, gbc);
            final JLabel foot = CampusStyle.label("CSC207 team project  " + DOT + "  University of Toronto",
                    CampusStyle.SMALL - 1, false);
            foot.setForeground(FOOTNOTE);
            add(brand, BorderLayout.NORTH);
            add(middle, BorderLayout.CENTER);
            add(foot, BorderLayout.SOUTH);
        }

        private static JLabel headline(String words) {
            final JLabel line = CampusStyle.label(words, HEADLINE, true);
            line.setForeground(Color.WHITE);
            return line;
        }

        private static JLabel point(CampusIcon.Shape shape, String words) {
            final JLabel row = CampusStyle.label(words, CampusStyle.BODY, false);
            row.setFont(CampusStyle.medium(CampusStyle.BODY));
            row.setForeground(POINT);
            row.setIcon(new Badge(shape));
            row.setIconTextGap(SECTION_GAP + 2);
            row.setBorder(BorderFactory.createEmptyBorder(FIELD_PADDING, 0, FIELD_PADDING, 0));
            return row;
        }

        @Override
        public java.awt.Dimension getPreferredSize() {
            int width = MIN_WIDTH;
            if (getParent() != null) {
                width = Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, getParent().getWidth() * SHARE / PERCENT));
            }
            return new java.awt.Dimension(width, super.getPreferredSize().height);
        }

        @Override
        protected void paintComponent(java.awt.Graphics graphics) {
            final java.awt.Graphics2D pen = (java.awt.Graphics2D) graphics.create();
            pen.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            pen.setPaint(new java.awt.GradientPaint(0, 0, TOP, getWidth() * SWEEP, getHeight(), BOTTOM));
            pen.fillRect(0, 0, getWidth(), getHeight());
            pen.setColor(GLOW);
            final int big = getWidth();
            pen.fillOval(getWidth() - big / 2, -big / THIRD, big, big);
            pen.setColor(EMBER);
            final int small = getWidth() / 2;
            pen.fillOval(-small / THIRD, getHeight() - small * 2 / THIRD, small, small);
            pen.dispose();
        }
    }

    /** A line icon on a translucent rounded tile. */
    private static final class Badge implements javax.swing.Icon {
        private static final int SIDE = 34;
        private static final int GLYPH = 18;
        private static final Color TILE = new Color(255, 255, 255, 24);
        private final CampusIcon icon;

        Badge(CampusIcon.Shape shape) {
            icon = new CampusIcon(shape, GLYPH, CampusStyle.GOLD);
        }

        @Override
        public int getIconWidth() {
            return SIDE;
        }

        @Override
        public int getIconHeight() {
            return SIDE;
        }

        @Override
        public void paintIcon(java.awt.Component owner, java.awt.Graphics graphics, int x, int y) {
            final java.awt.Graphics2D pen = (java.awt.Graphics2D) graphics.create();
            pen.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            pen.setColor(TILE);
            pen.fillRoundRect(x, y, SIDE, SIDE, SECTION_GAP, SECTION_GAP);
            icon.paintIcon(owner, pen, x + (SIDE - GLYPH) / 2, y + (SIDE - GLYPH) / 2);
            pen.dispose();
        }
    }
}
