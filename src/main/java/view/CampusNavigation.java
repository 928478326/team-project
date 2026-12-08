package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Fixed side navigation with contextual links to each registered feature. */
final class CampusNavigation extends JPanel {
    private static final int WIDTH = 228;
    private static final int BRAND_SIZE = 17;
    private static final int MARGIN = 14;
    private static final int ICON = 18;
    private static final float LINK_SIZE = 14f;
    private static final Color QUIET = new Color(0xB9CDC1);
    private static final Color ACTIVE = new Color(0x1E4E3B);
    private static final Color RULE = new Color(0x1F4737);
    private static final Color HOVER = new Color(0x194333);
    private static final Color SUBTLE = new Color(0x9DB5A8);
    private static final Color CREATE_INK = new Color(0x2B2205);
    private static final int CONTEXT_INSET = CampusStyle.PAGE - 6;
    private static final int RULE_INSET = 4;
    private static final String ELLIPSIS = "\u2026";
    private static final String STYLE = "FlatLaf.style";
    private static final String LINK_STYLE = "arc: 14; borderWidth: 0; focusWidth: 0; hoverBackground: #194333;"
            + "pressedBackground: #235743; selectedBackground: #1E4E3B; selectedForeground: #FFFFFF;"
            + "disabledBackground: #113528; disabledText: #6F8C7E";
    private static final String CREATE_STYLE = "arc: 14; borderWidth: 0; focusWidth: 0; hoverBackground: #F7CB6E;"
            + "pressedBackground: #E9B040";
    private final JPanel primary = new JPanel(new Stack(4));
    private final JPanel secondary = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    private final JPanel create = new JPanel(new BorderLayout());
    private final JPanel actions = new JPanel(new Stack(4));
    private final JButton logout;
    private final Consumer<String> open;
    private final EnumSet<CampusRoute> routes = EnumSet.noneOf(CampusRoute.class);
    private final Map<String, String> extra = new LinkedHashMap<>();
    private final Map<String, JButton> featured = new LinkedHashMap<>();
    private String selected = "";
    private String student = "";

    CampusNavigation(Consumer<String> open, Runnable signOut) {
        super(new BorderLayout(0, CampusStyle.PAD + 2));
        this.open = open;
        logout = link("Logout", CampusIcon.Shape.LOGOUT, false, signOut);
        final JLabel brand = CampusStyle.label("CampusBuddy", BRAND_SIZE, true);
        brand.setIcon(new CampusMark());
        brand.setIconTextGap(CampusStyle.GAP + 1);
        brand.setForeground(Color.WHITE);
        brand.setBorder(BorderFactory.createEmptyBorder(2, CampusStyle.TIGHT, 0, 0));
        final JPanel links = new JPanel(new BorderLayout(0, CampusStyle.PAD));
        final JPanel anchor = new JPanel(new BorderLayout());
        for (JPanel clear : new JPanel[]{primary, create, actions, links, anchor}) {
            clear.setOpaque(false);
        }
        anchor.add(create, BorderLayout.NORTH);
        links.add(primary, BorderLayout.NORTH);
        links.add(anchor, BorderLayout.CENTER);
        add(brand, BorderLayout.NORTH);
        add(links, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
        setBackground(CampusStyle.DEEP);
        setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAD, MARGIN, MARGIN, MARGIN));
        secondary.setBackground(CampusStyle.PAPER);
        secondary.setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAD, CONTEXT_INSET, 0, CONTEXT_INSET));
    }

    /**
     * Links between sibling destinations, shown above the active page.
     * @return the contextual link row
     */
    JPanel contextLinks() {
        return secondary;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(WIDTH, super.getPreferredSize().height);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(WIDTH, super.getMinimumSize().height);
    }

    void register(String key, String label) {
        boolean known = false;
        for (CampusRoute route : CampusRoute.values()) {
            if (route.key().equals(key)) {
                routes.add(route);
                known = true;
            }
        }
        if (!known) {
            extra.put(key, label);
        }
    }

    void registerHeaderAction(String key, JButton button) {
        extra.remove(key);
        featured.put(key, button);
    }

    void update(String key, String displayName, boolean registering) {
        selected = key;
        student = displayName;
        primary.removeAll();
        actions.removeAll();
        secondary.removeAll();
        create.removeAll();
        updateGroups();
        extra.forEach((id, label) -> {
            primary.add(link(label, CampusIcon.Shape.GRID, id.equals(selected), () -> open.accept(id)));
        });
        featured.forEach((id, action) -> {
            dress(action, id.equals(selected));
            primary.add(action);
        });
        updateActions(registering);
        primary.setVisible(!registering);
        secondary.setVisible(!registering && secondary.getComponentCount() > 1);
        revalidate();
        repaint();
        secondary.revalidate();
        secondary.repaint();
    }

    private void updateGroups() {
        String lastGroup = "";
        String current = "";
        for (CampusRoute route : routes) {
            if (route.key().equals(selected)) {
                current = route.group();
            }
        }
        for (CampusRoute route : routes) {
            if (!route.group().equals(lastGroup) && !route.group().equals(CampusRoute.PROFILE.group())) {
                primary.add(link(route.group(), icon(route), current.equals(route.group()),
                        () -> open.accept(route.key())));
            }
            if (route.group().equals(current) && !route.group().equals(CampusRoute.EVENTS.group())) {
                final JButton sibling = CampusStyle.button(route.title(), () -> open.accept(route.key()),
                        route.key().equals(selected));
                CampusStyle.chip(sibling);
                secondary.add(sibling);
            }
            lastGroup = route.group();
        }
    }

    private void updateActions(boolean registering) {
        if (!registering && routes.contains(CampusRoute.CREATE)) {
            create.add(createButton(), BorderLayout.CENTER);
        }
        final boolean inProfile = CampusRoute.PROFILE.key().equals(selected)
                || CampusRoute.INTRO.key().equals(selected);
        final boolean signOut = registering || inProfile || !routes.contains(CampusRoute.PROFILE);
        actions.add(divider());
        if (!registering && routes.contains(CampusRoute.PROFILE)) {
            final JButton profile = new Account(student, inProfile);
            profile.addActionListener(event -> open.accept(CampusRoute.PROFILE.key()));
            profile.setToolTipText(student + " / Profile and privacy");
            actions.add(profile);
        }
        if (signOut) {
            actions.add(logout);
        }
    }

    private static JPanel divider() {
        final JPanel rule = new JPanel();
        rule.setBackground(RULE);
        rule.setPreferredSize(new Dimension(1, 1));
        final JPanel spaced = new JPanel(new BorderLayout());
        spaced.setOpaque(false);
        spaced.setBorder(BorderFactory.createEmptyBorder(0, RULE_INSET, CampusStyle.TIGHT, RULE_INSET));
        spaced.add(rule);
        return spaced;
    }

    private JButton createButton() {
        final JButton button = new JButton("+ New activity");
        button.addActionListener(event -> open.accept(CampusRoute.CREATE.key()));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFont(CampusStyle.display(CampusStyle.CONTROL_SIZE));
        button.setBackground(CampusStyle.GOLD);
        button.setForeground(CREATE_INK);
        button.setMargin(new Insets(CampusStyle.GAP, MARGIN, CampusStyle.GAP, MARGIN));
        button.putClientProperty(STYLE, CREATE_STYLE);
        return button;
    }

    private static CampusIcon.Shape icon(CampusRoute route) {
        final CampusIcon.Shape shape;
        switch (route) {
            case TODAY:
                shape = CampusIcon.Shape.HOME;
                break;
            case EVENTS:
            case CREATE:
                shape = CampusIcon.Shape.COMPASS;
                break;
            case ADD_PEOPLE:
            case PEOPLE:
            case COURSES:
                shape = CampusIcon.Shape.USERS;
                break;
            case MESSAGES:
                shape = CampusIcon.Shape.CHAT;
                break;
            default:
                shape = CampusIcon.Shape.CALENDAR;
                break;
        }
        return shape;
    }

    private static JButton link(String title, CampusIcon.Shape shape, boolean active, Runnable click) {
        final JButton link = new JButton(title);
        link.addActionListener(event -> click.run());
        link.setIcon(new CampusIcon(shape, ICON));
        dress(link, active);
        return link;
    }

    private static void dress(JButton link, boolean active) {
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.setHorizontalAlignment(SwingConstants.LEFT);
        link.setIconTextGap(MARGIN - 2);
        link.setMargin(new Insets(CampusStyle.GAP - 1, MARGIN - 2, CampusStyle.GAP - 1, MARGIN - 2));
        link.putClientProperty(STYLE, LINK_STYLE);
        if (active) {
            link.setFont(CampusStyle.display(LINK_SIZE));
            link.setBackground(ACTIVE);
            link.setForeground(Color.WHITE);
        }
        else {
            link.setFont(CampusStyle.medium(LINK_SIZE));
            link.setBackground(CampusStyle.DEEP);
            link.setForeground(QUIET);
        }
    }

    /** The signed-in student's card at the foot of the sidebar; opens the profile. */
    private static final class Account extends JButton {
        private static final int HEIGHT = 54;
        private static final int FACE = 34;
        private static final int ARC = 14;
        private final String name;
        private final boolean active;

        Account(String name, boolean active) {
            super("Profile");
            this.name = name;
            this.active = active;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(WIDTH - 2 * MARGIN, HEIGHT);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            final Graphics2D pen = (Graphics2D) graphics.create();
            pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            pen.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (active || getModel().isRollover() || isFocusOwner()) {
                Color fill = HOVER;
                if (active) {
                    fill = ACTIVE;
                }
                pen.setColor(fill);
                pen.fillRoundRect(0, 0, getWidth(), getHeight(), ARC, ARC);
            }
            final int top = (getHeight() - FACE) / 2;
            int left = CampusStyle.GAP;
            if (name.isBlank()) {
                new CampusIcon(CampusIcon.Shape.USER, ICON, QUIET).paintIcon(this, pen, left + 2,
                        (getHeight() - ICON) / 2);
                left += ICON + MARGIN - 2;
            }
            else {
                new AvatarIcon(name, FACE).paintIcon(this, pen, left, top);
                left += FACE + CampusStyle.GAP + 1;
            }
            paintWords(pen, left);
            pen.dispose();
        }

        private void paintWords(Graphics2D pen, int left) {
            final int room = getWidth() - left - MARGIN + 4;
            pen.setFont(CampusStyle.display(CampusStyle.CONTROL_SIZE));
            final FontMetrics heading = pen.getFontMetrics();
            if (name.isBlank()) {
                pen.setColor(QUIET);
                pen.drawString(getText(), left, (getHeight() - heading.getHeight()) / 2 + heading.getAscent());
            }
            else {
                pen.setColor(Color.WHITE);
                pen.drawString(clip(name, heading, room), left, getHeight() / 2 - 2);
                pen.setFont(CampusStyle.text(LINK_SIZE - 2));
                pen.setColor(SUBTLE);
                pen.drawString(getText(), left, getHeight() / 2 + pen.getFontMetrics().getAscent() + 1);
            }
        }

        private static String clip(String words, FontMetrics metrics, int room) {
            String shown = words;
            while (shown.length() > 1 && metrics.stringWidth(shown) > room) {
                shown = shown.substring(0, shown.length() - 1);
            }
            if (!shown.equals(words)) {
                shown = shown.substring(0, Math.max(1, shown.length() - 1)).trim() + ELLIPSIS;
            }
            return shown;
        }
    }
}
