package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Insets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;

/** Shared type, color and controls for the campus desktop. */
public final class CampusStyle {
    /** App canvas behind every page. */
    static final Color PAPER = new Color(0xF3F5F1);
    /** Card and field surface. */
    static final Color WHITE = new Color(0xFFFFFF);
    static final Color ERROR = new Color(0xB5432F);
    static final Color INK = new Color(0x14261F);
    /** Primary action color. */
    static final Color FOREST = new Color(0x1D6B4D);
    /** Sidebar and hero surface. */
    static final Color DEEP = new Color(0x113528);
    static final Color MUTED = new Color(0x5E7067);
    static final Color FAINT = new Color(0x8A9A91);
    static final Color LINE = new Color(0xDFE6DE);
    static final Color MINT = new Color(0xE4F1E9);
    static final Color GOLD = new Color(0xF3BF55);
    static final Color SUCCESS = new Color(0x1D7A4F);
    static final int SMALL = 13;
    static final int BODY = 14;
    /** Card and section headings. */
    static final int TITLE = 18;
    static final int PAD = 20;
    /** Page headings. */
    static final int LARGE = 28;
    static final int GAP = 10;
    /** Outer margin of a page inside the shell. */
    static final int PAGE = 28;
    static final int ARC = 16;
    /** Corner radius of the larger hero cards. */
    static final int HERO_ARC = 20;
    /** Space between closely related items. */
    static final int TIGHT = 6;
    /** Space between an icon and its caption. */
    static final int ICON_GAP = 7;
    /** Space between loosely related items. */
    static final int SPACE = 14;
    /** Space between the sections of a card. */
    static final int SECTION = 16;
    /** Space around the content of a roomy card. */
    static final int WIDE = 24;
    /** Margin above the first heading of a page. */
    static final int PAGE_TOP = 24;
    /** Margin under the last card of a page. */
    static final int PAGE_BOTTOM = 20;
    /** Type size of a page heading that shares its row with controls. */
    static final int HEADLINE = 24;
    /** Type size of supporting notes, a touch under SMALL. */
    static final float FINE = 12.5f;
    /** Type size of buttons and other controls. */
    static final float CONTROL_SIZE = 13.5f;

    private static final String STYLE = "FlatLaf.style";
    private static final String TEXT_FACE = face("Avenir Next", "Segoe UI");
    private static final String MEDIUM_FACE = face("AvenirNext-Medium", "Segoe UI Semibold");
    private static final String DISPLAY_FACE = face("AvenirNext-DemiBold", "Segoe UI Semibold");
    private static final int ROW = 38;
    private static final float EYEBROW_SIZE = 11f;
    private static final float EYEBROW_TRACKING = 0.08f;
    private static final int RGB_MASK = 0xFFFFFF;
    private static final int HEADING_GAP = 4;
    private static final String PRIMARY_STYLE = "arc: 16; borderWidth: 0; hoverBackground: #185C42;"
            + "pressedBackground: #134B36; focusedBackground: #1D6B4D; selectedBackground: #1D6B4D;"
            + "selectedForeground: #FFFFFF; disabledBackground: #D9E7DE; disabledText: #6F8479;"
            + "disabledSelectedBackground: #D9E7DE";
    private static final String PLAIN_STYLE = "arc: 16; borderWidth: 1; borderColor: #D3DCD2;"
            + "hoverBorderColor: #B9C8BB; focusedBorderColor: #1D6B4D; hoverBackground: #F3F8F4;"
            + "pressedBackground: #E4F1E9; focusedBackground: #FFFFFF; selectedBackground: #FFFFFF;"
            + "selectedForeground: #14261F; disabledBackground: #F3F5F1; disabledText: #9AA79F;"
            + "disabledBorderColor: #E3E9E2";
    private static final String GHOST_STYLE = "arc: 16; borderWidth: 0; hoverBackground: #E4F1E9;"
            + "pressedBackground: #D5E8DC; focusedBackground: #F3F5F1";
    private static final String TONAL_STYLE = "arc: 16; borderWidth: 0; hoverBackground: #D7EADF;"
            + "pressedBackground: #C8E0D2; focusedBackground: #E4F1E9; selectedBackground: #E4F1E9;"
            + "selectedForeground: #1D6B4D; disabledBackground: #EEF2ED; disabledText: #9AA79F";
    private static final Map<String, Object> SHAPES = Map.ofEntries(
            Map.entry("Component.arc", ARC - 4),
            Map.entry("Button.arc", ARC),
            Map.entry("TextComponent.arc", ARC - 4),
            Map.entry("CheckBox.arc", 6),
            Map.entry("ScrollPane.arc", ARC - 4),
            Map.entry("Component.focusWidth", 2),
            Map.entry("Component.innerFocusWidth", 0),
            Map.entry("Component.focusColor", new Color(0x1D, 0x6B, 0x4D, 0x40)),
            Map.entry("Component.borderColor", new Color(0xD3DCD2)),
            Map.entry("Component.focusedBorderColor", FOREST),
            Map.entry("Component.disabledBorderColor", new Color(0xE3E9E2)),
            Map.entry("Panel.background", PAPER),
            Map.entry("Viewport.background", PAPER),
            Map.entry("Label.foreground", INK),
            Map.entry("CheckBox.background", PAPER),
            Map.entry("ScrollBar.width", 12),
            Map.entry("ScrollBar.thumbArc", 999),
            Map.entry("ScrollBar.thumbInsets", new Insets(3, 3, 3, 3)),
            Map.entry("ScrollBar.track", PAPER),
            Map.entry("SplitPane.dividerSize", 9),
            Map.entry("SplitPane.background", PAPER),
            Map.entry("ToolTip.background", INK),
            Map.entry("ToolTip.foreground", WHITE),
            Map.entry("ToolTip.border", BorderFactory.createEmptyBorder(6, GAP, 6, GAP)),
            Map.entry("TitledBorder.titleColor", MUTED),
            Map.entry("TitledBorder.font", new FontUIResource(medium(SMALL))),
            Map.entry("PopupMenu.borderCornerRadius", ARC - 4),
            Map.entry("OptionPane.background", WHITE),
            Map.entry("TabbedPane.tabHeight", ROW),
            Map.entry("TabbedPane.font", new FontUIResource(medium(BODY))),
            Map.entry("TabbedPane.underlineColor", FOREST),
            Map.entry("TabbedPane.inactiveUnderlineColor", FOREST),
            Map.entry("TabbedPane.tabSelectionHeight", 3),
            Map.entry("TabbedPane.tabSelectionArc", 3),
            Map.entry("TabbedPane.hoverColor", MINT),
            Map.entry("TabbedPane.focusColor", MINT),
            Map.entry("TabbedPane.contentAreaColor", LINE));
    private static final Map<String, Object> BUTTONS = Map.ofEntries(
            Map.entry("Button.font", new FontUIResource(medium(CONTROL_SIZE))),
            Map.entry("Button.margin", new Insets(7, 16, 7, 16)),
            Map.entry("Button.minimumWidth", 0),
            Map.entry("Button.background", WHITE),
            Map.entry("Button.foreground", INK),
            Map.entry("Button.focusedBackground", WHITE),
            Map.entry("Button.hoverBackground", new Color(0xF3F8F4)),
            Map.entry("Button.pressedBackground", MINT),
            Map.entry("Button.borderColor", new Color(0xD3DCD2)),
            Map.entry("Button.hoverBorderColor", new Color(0xB9C8BB)),
            Map.entry("Button.focusedBorderColor", FOREST),
            Map.entry("Button.disabledBackground", PAPER),
            Map.entry("Button.disabledText", new Color(0x9AA79F)),
            Map.entry("Button.disabledBorderColor", new Color(0xE3E9E2)),
            Map.entry("Button.default.boldText", false));
    private static final Map<String, Object> FIELDS = Map.ofEntries(
            Map.entry("TextField.margin", new Insets(7, 11, 7, 11)),
            Map.entry("PasswordField.margin", new Insets(7, 11, 7, 11)),
            Map.entry("FormattedTextField.margin", new Insets(7, 11, 7, 11)),
            Map.entry("TextArea.margin", new Insets(9, 11, 9, 11)),
            Map.entry("ComboBox.padding", new Insets(6, 11, 6, 11)),
            Map.entry("Spinner.padding", new Insets(7, 11, 7, 11)),
            Map.entry("TextField.placeholderForeground", FAINT),
            Map.entry("PasswordField.placeholderForeground", FAINT),
            Map.entry("ComboBox.selectionArc", GAP),
            Map.entry("ComboBox.selectionInsets", new Insets(2, 4, 2, 4)),
            Map.entry("ComboBox.popupInsets", new Insets(4, 0, 4, 0)),
            Map.entry("ComboBox.selectionBackground", MINT),
            Map.entry("ComboBox.selectionForeground", INK),
            Map.entry("ComboBox.buttonBackground", WHITE),
            Map.entry("MenuItem.selectionArc", GAP),
            Map.entry("MenuItem.selectionInsets", new Insets(0, 4, 0, 4)),
            Map.entry("MenuItem.selectionBackground", MINT),
            Map.entry("MenuItem.selectionForeground", INK),
            Map.entry("MenuItem.margin", new Insets(6, GAP, 6, GAP)),
            Map.entry("CheckBox.icon.selectedBackground", FOREST),
            Map.entry("CheckBox.icon.selectedBorderColor", FOREST),
            Map.entry("CheckBox.icon.checkmarkColor", WHITE),
            Map.entry("CheckBox.iconTextGap", GAP - 2));
    private static final Map<String, Object> LISTS = Map.ofEntries(
            Map.entry("Table.rowHeight", ROW),
            Map.entry("Table.showHorizontalLines", true),
            Map.entry("Table.showVerticalLines", false),
            Map.entry("Table.intercellSpacing", new java.awt.Dimension(0, 1)),
            Map.entry("Table.gridColor", new Color(0xEDF1EC)),
            Map.entry("Table.background", WHITE),
            Map.entry("Table.cellMargins", new Insets(0, 14, 0, 14)),
            Map.entry("Table.selectionBackground", MINT),
            Map.entry("Table.selectionForeground", INK),
            Map.entry("Table.selectionInactiveBackground", MINT),
            Map.entry("Table.selectionInactiveForeground", INK),
            Map.entry("Table.cellFocusColor", MINT),
            Map.entry("TableHeader.height", ROW),
            Map.entry("TableHeader.cellMargins", new Insets(0, 14, 0, 14)),
            Map.entry("TableHeader.background", new Color(0xF7F9F6)),
            Map.entry("TableHeader.foreground", MUTED),
            Map.entry("TableHeader.font", new FontUIResource(medium(SMALL - 1))),
            Map.entry("TableHeader.separatorColor", new Color(0xF7F9F6)),
            Map.entry("TableHeader.bottomSeparatorColor", LINE),
            Map.entry("List.background", WHITE),
            Map.entry("List.selectionBackground", MINT),
            Map.entry("List.selectionForeground", INK),
            Map.entry("List.selectionInactiveBackground", MINT),
            Map.entry("List.selectionInactiveForeground", INK),
            Map.entry("List.selectionArc", GAP),
            Map.entry("List.selectionInsets", new Insets(1, 6, 1, 6)),
            Map.entry("List.cellMargins", new Insets(8, 14, 8, 14)));
    private static boolean installed;

    private CampusStyle() {
    }

    /** Applies the desktop theme before feature views are created. */
    public static void install() {
        if (!installed || !(UIManager.getLookAndFeel() instanceof FlatLightLaf)) {
            final Map<String, String> theme = new HashMap<>();
            theme.put("@accentColor", hex(FOREST));
            theme.put("@background", hex(PAPER));
            theme.put("@foreground", hex(INK));
            FlatLaf.setGlobalExtraDefaults(theme);
            FlatLightLaf.setup();
            installed = true;
        }
        UIManager.put("defaultFont", new FontUIResource(text(BODY)));
        SHAPES.forEach(UIManager::put);
        BUTTONS.forEach(UIManager::put);
        FIELDS.forEach(UIManager::put);
        LISTS.forEach(UIManager::put);
    }

    /**
     * Regular interface type.
     * @param size point size
     * @return the body font
     */
    static Font text(float size) {
        return new Font(TEXT_FACE, Font.PLAIN, 1).deriveFont(size);
    }

    /**
     * Slightly heavier type for controls and emphasis.
     * @param size point size
     * @return the medium-weight font
     */
    static Font medium(float size) {
        return weighted(MEDIUM_FACE, size);
    }

    /**
     * Heading type.
     * @param size point size
     * @return the display font
     */
    static Font display(float size) {
        return weighted(DISPLAY_FACE, size);
    }

    private static Font weighted(String name, float size) {
        Font font = new Font(TEXT_FACE, Font.BOLD, 1);
        if (name != null) {
            font = new Font(name, Font.PLAIN, 1);
        }
        return font.deriveFont(size);
    }

    private static String face(String preferred, String fallback) {
        String found = null;
        for (String name : new String[]{preferred, fallback}) {
            final boolean present = !Font.DIALOG.equalsIgnoreCase(new Font(name, Font.PLAIN, 1).getFamily(Locale.ROOT));
            if (found == null && present) {
                found = name;
            }
        }
        if (found == null && preferred.indexOf('-') < 0) {
            found = Font.SANS_SERIF;
        }
        return found;
    }

    static String hex(Color color) {
        return String.format(Locale.ROOT, "#%06X", color.getRGB() & RGB_MASK);
    }

    /**
     * Blends a color toward transparency.
     * @param color base color
     * @param alpha opacity from 0 to 255
     * @return the translucent color
     */
    static Color alpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    static JLabel label(String text, int size, boolean heading) {
        final JLabel label = new JLabel(text);
        label.putClientProperty("html.disable", true);
        Font font = text(size);
        if (heading) {
            font = display(size);
        }
        label.setFont(font);
        label.setForeground(INK);
        return label;
    }

    /**
     * Quiet supporting text.
     * @param text caption
     * @return a muted small label
     */
    static JLabel caption(String text) {
        final JLabel label = label(text, SMALL, false);
        label.setForeground(MUTED);
        return label;
    }

    /**
     * Small uppercase label above a group of content.
     * @param text words to show
     * @return the eyebrow label
     */
    static JLabel eyebrow(String text) {
        final JLabel label = new JLabel(text.toUpperCase(Locale.ROOT));
        label.putClientProperty("html.disable", true);
        label.setFont(medium(EYEBROW_SIZE)
                .deriveFont(Map.of(java.awt.font.TextAttribute.TRACKING, EYEBROW_TRACKING)));
        label.setForeground(FAINT);
        return label;
    }

    /**
     * A page title with one line of supporting text underneath.
     * @param title page name
     * @param hint what the page is for
     * @return the stacked heading
     */
    static JPanel heading(String title, String hint) {
        final JPanel heading = new JPanel(new Stack(HEADING_GAP));
        heading.setOpaque(false);
        heading.add(label(title, LARGE, true));
        heading.add(caption(hint));
        return heading;
    }

    static JButton button(String text, Runnable click, boolean primary) {
        final JButton button = new JButton(text);
        button.addActionListener(event -> click.run());
        select(button, primary);
        return button;
    }

    /**
     * A borderless text button for low-emphasis navigation.
     * @param text caption
     * @param click action
     * @return the ghost button
     */
    static JButton ghost(String text, Runnable click) {
        final JButton button = new JButton(text);
        button.addActionListener(event -> click.run());
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBackground(PAPER);
        button.setForeground(FOREST);
        button.putClientProperty(STYLE, GHOST_STYLE);
        return button;
    }

    static void select(JButton button, boolean selected) {
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (selected) {
            button.setBackground(FOREST);
            button.setForeground(WHITE);
            button.putClientProperty(STYLE, PRIMARY_STYLE);
        }
        else {
            button.setBackground(WHITE);
            button.setForeground(INK);
            button.putClientProperty(STYLE, PLAIN_STYLE);
        }
    }

    /**
     * Gives a button the soft green fill used for secondary calls to action.
     * @param button button to restyle
     * @return the same button
     */
    static JButton tonal(JButton button) {
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBackground(MINT);
        button.setForeground(FOREST);
        button.putClientProperty(STYLE, TONAL_STYLE);
        return button;
    }

    /**
     * Makes a toggle button a fully rounded filter chip.
     * @param button chip to shape
     */
    static void chip(JButton button) {
        button.putClientProperty("JButton.buttonType", "roundRect");
        button.setMargin(new Insets(TIGHT, SPACE, TIGHT, SPACE));
    }

    static JPanel panel(Color surface, int padding) {
        final JPanel panel;
        if (padding > 0 && !PAPER.equals(surface)) {
            panel = new CampusCard(surface);
            panel.setLayout(new BorderLayout(GAP, GAP));
            ((CampusCard) panel).setPadding(padding);
        }
        else {
            panel = new JPanel(new BorderLayout(GAP, GAP));
            panel.setBackground(surface);
            panel.setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        }
        return panel;
    }

    /**
     * Gives a table left-aligned column titles and a clean surface.
     * @param table table to restyle
     */
    static void table(javax.swing.JTable table) {
        final javax.swing.table.JTableHeader header = table.getTableHeader();
        final javax.swing.table.TableCellRenderer base = header.getDefaultRenderer();
        header.setReorderingAllowed(false);
        header.setDefaultRenderer((owner, value, selected, focused, row, column) -> {
            final java.awt.Component cell = base.getTableCellRendererComponent(owner, value, selected, focused,
                    row, column);
            if (cell instanceof JLabel) {
                ((JLabel) cell).setHorizontalAlignment(javax.swing.SwingConstants.LEADING);
            }
            return cell;
        });
        table.setFillsViewportHeight(true);
    }

    /**
     * A page container with the standard outer margin.
     * @return the padded page
     */
    static JPanel page() {
        final JPanel page = new JPanel(new BorderLayout(0, PAD));
        page.setBackground(PAPER);
        page.setBorder(BorderFactory.createEmptyBorder(PAGE_TOP, PAGE, PAGE_BOTTOM, PAGE));
        return page;
    }

    /**
     * Wraps content in a borderless scroll pane that blends into its surface.
     * @param content scrolled view
     * @param surface background behind the content
     * @return the scroll pane
     */
    static JScrollPane scroll(JComponent content, Color surface) {
        final JScrollPane scroll = new JScrollPane(content);
        scroll.getViewport().setLayout(new FitWidth());
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(PAD);
        scroll.getViewport().setBackground(surface);
        scroll.setBackground(surface);
        return scroll;
    }

    /** Keeps a scrolled page exactly as wide as its viewport so nothing is cut off at the right edge. */
    private static final class FitWidth extends javax.swing.ViewportLayout {
        @Override
        public void layoutContainer(java.awt.Container parent) {
            super.layoutContainer(parent);
            final javax.swing.JViewport port = (javax.swing.JViewport) parent;
            final java.awt.Component view = port.getView();
            if (view != null && view.getWidth() != port.getWidth()) {
                port.setViewSize(new java.awt.Dimension(port.getWidth(), view.getHeight()));
            }
        }
    }
}
