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
import javax.swing.JScrollPane;

import interface_adapter.course_match.CourseMatchState;
import interface_adapter.course_match.CourseMatchState.EnrollmentRow;
import interface_adapter.course_match.CourseMatchState.MatchRow;

/** Course and section filters with the saved overlap, score and contact for each classmate. */
final class CourseBuddiesPanel extends JPanel {
    private static final String ALL = "All my courses";
    private static final String[] MODES = {"ALL", "SAME_LEC", "SAME_TUT"};
    private final JComboBox<String> courses = new JComboBox<>();
    private final JComboBox<String> sections = new JComboBox<>(new String[]{"Any section", "Same lecture",
        "Same tutorial"});
    private final JPanel cards = AgendaCards.column();
    private List<String> options = List.of();
    private CourseMatchState state = new CourseMatchState();
    private Consumer<String> openProfile;

    CourseBuddiesPanel(Runnable refresh) {
        super(new BorderLayout(0, CampusStyle.GAP));
        final JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filters.add(new JLabel("Course"));
        filters.add(courses);
        filters.add(new JLabel("Section"));
        filters.add(sections);
        filters.add(CampusStyle.button("Find matches", refresh, false));
        add(filters, BorderLayout.NORTH);
        final JPanel list = CampusStyle.panel(CampusStyle.PAPER, 0);
        list.add(cards, BorderLayout.NORTH);
        final JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(CampusStyle.PAD);
        add(scroll, BorderLayout.CENTER);
        courses.addActionListener(event -> renderCards());
        sections.addActionListener(event -> refresh.run());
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
        final JPanel details = CampusStyle.panel(CampusStyle.WHITE, 0);
        details.add(AgendaCards.copy(String.join(", ", overlaps), CampusStyle.BODY, CampusStyle.INK));
        String extra = "Match score " + row.getMatchScore();
        if (!row.getContactInfo().isBlank()) {
            extra += "     /     " + row.getContactInfo();
        }
        details.add(CampusStyle.label(extra, CampusStyle.SMALL, false), BorderLayout.SOUTH);
        final JPanel card = AgendaCards.section(row.getDisplayName(), details);
        if (openProfile != null) {
            final JButton open = CampusStyle.button("View profile", () -> openProfile.accept(row.getUserId()), false);
            card.add(AgendaCards.actions(open), BorderLayout.EAST);
        }
        return card;
    }
}
