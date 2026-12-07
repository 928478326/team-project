package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Fixed primary navigation with contextual links to each registered feature. */
final class CampusNavigation extends JPanel {
    private static final int BRAND_SIZE = 23;
    private static final int MARGIN = 16;
    private final JPanel primary = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
    private final JPanel secondary = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
    private final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
    private final JPanel featureActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
    private final JPanel top = new JPanel(new BorderLayout());
    private final JPanel headerRow = new JPanel(new BorderLayout());
    private final JLabel brand = CampusStyle.label("CampusBuddy", BRAND_SIZE, true);
    private final JButton logout;
    private final Consumer<String> open;
    private final EnumSet<CampusRoute> routes = EnumSet.noneOf(CampusRoute.class);
    private final Map<String, String> extra = new LinkedHashMap<>();
    private String selected = "";
    private String student = "";

    CampusNavigation(Consumer<String> open, Runnable signOut) {
        super(new BorderLayout(0, CampusStyle.GAP));
        this.open = open;
        logout = CampusStyle.button("Logout", signOut, false);
        brand.setIcon(new CampusMark());
        brand.setIconTextGap(CampusStyle.GAP);
        brand.setFont(brand.getFont().deriveFont(Font.BOLD));
        brand.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, MARGIN));
        headerRow.add(brand, BorderLayout.WEST);
        headerRow.add(primary, BorderLayout.CENTER);
        headerRow.add(actions, BorderLayout.EAST);
        top.add(headerRow, BorderLayout.NORTH);
        add(top, BorderLayout.NORTH);
        add(secondary, BorderLayout.SOUTH);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                arrangeHeader();
            }
        });
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, CampusStyle.LINE),
                BorderFactory.createEmptyBorder(MARGIN, MARGIN, CampusStyle.GAP, MARGIN)));
    }

    private void arrangeHeader() {
        final int available = getWidth() - getInsets().left - getInsets().right;
        final int needed = brand.getPreferredSize().width + primary.getPreferredSize().width
                + actions.getPreferredSize().width;
        final boolean wrap = primary.isVisible() && available > 0 && available < needed;
        if (wrap && primary.getParent() == headerRow) {
            top.add(primary, BorderLayout.SOUTH);
            revalidate();
        }
        else if (!wrap && primary.getParent() == top) {
            headerRow.add(primary, BorderLayout.CENTER);
            revalidate();
        }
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
        featureActions.add(button);
    }

    void update(String key, String displayName, boolean registering) {
        selected = key;
        student = displayName;
        primary.removeAll();
        actions.removeAll();
        secondary.removeAll();
        updateGroups();
        extra.forEach((id, label) -> {
            primary.add(CampusStyle.button(label, () -> open.accept(id), id.equals(selected)));
        });
        updateActions(registering);
        actions.add(featureActions);
        primary.setVisible(!registering);
        featureActions.setVisible(!registering && featureActions.getComponentCount() > 0);
        secondary.setVisible(!registering && secondary.getComponentCount() > 1);
        arrangeHeader();
        revalidate();
        repaint();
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
                primary.add(primaryLink(route, current.equals(route.group())));
            }
            if (route.group().equals(current) && !route.group().equals(CampusRoute.EVENTS.group())) {
                secondary.add(link(route, route.title(), route.key().equals(selected)));
            }
            lastGroup = route.group();
        }
    }

    private void updateActions(boolean registering) {
        if (!registering && routes.contains(CampusRoute.CREATE)) {
            actions.add(link(CampusRoute.CREATE, "+ New activity", true));
        }
        final boolean inProfile = CampusRoute.PROFILE.key().equals(selected)
                || CampusRoute.INTRO.key().equals(selected);
        if (!registering && routes.contains(CampusRoute.PROFILE)) {
            final JButton profile = link(CampusRoute.PROFILE, "Profile", inProfile);
            profile.setToolTipText(student + " / Profile and privacy");
            if (!student.isBlank()) {
                profile.setIcon(new AvatarIcon(student));
            }
            actions.add(profile);
        }
        if (registering || inProfile || !routes.contains(CampusRoute.PROFILE)) {
            actions.add(logout);
        }
    }

    private JButton primaryLink(CampusRoute route, boolean active) {
        final JButton tab = link(route, route.group(), false);
        tab.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        tab.setBackground(CampusStyle.PAPER);
        Color line = CampusStyle.PAPER;
        if (active) {
            line = CampusStyle.FOREST;
        }
        tab.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, line),
                BorderFactory.createEmptyBorder(CampusStyle.GAP, CampusStyle.GAP,
                        CampusStyle.GAP / 2, CampusStyle.GAP)));
        return tab;
    }

    private JButton link(CampusRoute route, String title, boolean active) {
        return CampusStyle.button(title, () -> open.accept(route.key()), active);
    }
}
