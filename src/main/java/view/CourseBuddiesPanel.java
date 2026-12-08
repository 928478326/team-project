package view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

import interface_adapter.course_match.CourseMatchState;
import interface_adapter.course_match.CourseMatchState.EnrollmentRow;
import interface_adapter.course_match.CourseMatchState.MatchRow;

/** Course and section filters with shared classes and contact details for each classmate. */
final class CourseBuddiesPanel extends JPanel {
    private static final String ALL = "All my courses";
    private static final String[] MODES = {"ALL", "SAME_LEC", "SAME_TUT"};
    private static final int FACE = 36;
    private static final int CAPTION_INSET = 4;
    private final JComboBox<String> courses = new JComboBox<>();
    private final JComboBox<String> sections = new JComboBox<>(new String[]{"Any section", "Same lecture",
        "Same tutorial"});
    private final JPanel cards = AgendaCards.column();
    private List<String> options = List.of();
    private CourseMatchState state = new CourseMatchState();
    private Consumer<String> openProfile;

    CourseBuddiesPanel(Runnable refresh) {
        super(new BorderLayout(0, CampusStyle.SECTION));
        setOpaque(false);
        final JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, CampusStyle.GAP, 0));
        filters.setOpaque(false);
        filters.setBorder(BorderFactory.createEmptyBorder(0, -CampusStyle.GAP, 0, 0));
        filters.add(caption("Course"));
        filters.add(courses);
        filters.add(caption("Section"));
        filters.add(sections);
        final JButton find = CampusStyle.button("Find matches", refresh, true);
        find.setIcon(new CampusIcon(CampusIcon.Shape.SEARCH, CampusStyle.BODY));
        filters.add(find);
        final JPanel bar = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.SPACE);
        bar.add(filters, BorderLayout.CENTER);
        add(bar, BorderLayout.NORTH);
        final JPanel list = CampusStyle.panel(CampusStyle.PAPER, 0);
        list.add(cards, BorderLayout.NORTH);
        add(CampusStyle.scroll(list, CampusStyle.PAPER), BorderLayout.CENTER);
        courses.addActionListener(event -> renderCards());
        sections.addActionListener(event -> refresh.run());
    }

    private static JLabel caption(String text) {
        final JLabel label = new JLabel(text);
        label.setFont(CampusStyle.medium(CampusStyle.SMALL));
        label.setForeground(CampusStyle.MUTED);
        label.setBorder(BorderFactory.createEmptyBorder(0, CAPTION_INSET, 0, 0));
        return label;
    }

    String mode() {
        return MODES[sections.getSelectedIndex()];
    }

    void setOpenProfile(Consumer<String> open) {
        openProfile = open;
    }

    void display(CourseMatchState next) {
        state = next;
        final List<String> codes = state.getEnrollments().stream().map(EnrollmentRow::getCourseCode)
                .collect(Collectors.toList());
        if (!options.equals(codes) || courses.getItemCount() == 0) {
            final Object selected = courses.getSelectedItem();
            options = codes;
            final DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
            model.addElement(ALL);
            codes.forEach(model::addElement);
            courses.setModel(model);
            if (codes.contains(selected)) {
                courses.setSelectedItem(selected);
            }
        }
        renderCards();
    }

    private void renderCards() {
        cards.removeAll();
        for (MatchRow row : state.getMatches()) {
            final List<String> overlaps = row.getOverlapSummaries().stream().filter(this::matchesCourse)
                    .collect(Collectors.toList());
            if (!overlaps.isEmpty()) {
                cards.add(card(row, overlaps));
                cards.add(Box.createVerticalStrut(CampusStyle.GAP));
            }
        }
        if (cards.getComponentCount() == 0) {
            cards.add(AgendaCards.section("No classmates in this view",
                    CampusStyle.label("Check your courses or try another section.", CampusStyle.BODY, false)));
        }
        cards.revalidate();
        cards.repaint();
    }

    private boolean matchesCourse(String summary) {
        final Object selected = courses.getSelectedItem();
        boolean matches = ALL.equals(selected);
        if (!matches && summary.startsWith(selected + " ")) {
            matches = sections.getSelectedIndex() == 0 || state.getEnrollments().stream()
                    .filter(course -> course.getCourseCode().equals(selected))
                    .anyMatch(course -> sharesSection(summary, course));
        }
        return matches;
    }

    private boolean sharesSection(String summary, EnrollmentRow course) {
        String section = course.getLecSection();
        if (sections.getSelectedIndex() == 2) {
            section = course.getTutSection();
        }
        return !section.isBlank() && summary.contains(" / " + section);
    }

    private JPanel card(MatchRow row, List<String> overlaps) {
        final JPanel details = new JPanel(new Stack(CampusStyle.TIGHT));
        details.setOpaque(false);
        details.setBorder(BorderFactory.createEmptyBorder(0, FACE + CampusStyle.GAP + 2, 0, 0));
        details.add(AgendaCards.copy(String.join(", ", overlaps), CampusStyle.BODY, CampusStyle.INK));
        if (!row.getContactInfo().isBlank()) {
            details.add(CampusStyle.caption(row.getContactInfo()));
        }
        final JPanel card = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.PAD - 2);
        ((BorderLayout) card.getLayout()).setVgap(2);
        final JLabel name = CampusStyle.label(row.getDisplayName(), CampusStyle.TITLE - 1, true);
        name.setIcon(new AvatarIcon(row.getDisplayName(), FACE));
        name.setIconTextGap(CampusStyle.GAP + 2);
        card.add(name, BorderLayout.NORTH);
        card.add(details, BorderLayout.CENTER);
        if (openProfile != null) {
            final JButton open = CampusStyle.tonal(CampusStyle.button("View profile",
                    () -> openProfile.accept(row.getUserId()), false));
            final JPanel side = new JPanel(new java.awt.GridBagLayout());
            side.setOpaque(false);
            side.add(open);
            card.add(side, BorderLayout.EAST);
        }
        return card;
    }
}
