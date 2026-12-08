package view;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

import interface_adapter.community.CommunityEventsState.CommunityOption;
import interface_adapter.community.CreateEventController;

/** Collects the community, time and capacity for a new event. */
final class CommunityEventForm {
    private static final int GAP = 8;
    private static final int LABEL_GAP = 3;
    private static final int PUBLISH_INSET = GAP * 3;
    private static final int TEXT_COLUMNS = 16;
    private static final String BLANK_LABEL = " ";
    private static final int DESCRIPTION_ROWS = 3;
    private static final int DEFAULT_CAPACITY = 4;
    private static final int MIN_CAPACITY = 2;
    private static final int MAX_CAPACITY = 100;
    private static final int DEFAULT_START_HOUR = 19;
    private static final int DEFAULT_LENGTH_HOURS = 2;
    private static final ZoneId TORONTO = ZoneId.of("America/Toronto");
    private static final DateTimeFormatter START_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final DefaultComboBoxModel<CommunityOption> createCommunityModel = new DefaultComboBoxModel<>();
    private final JComboBox<CommunityOption> createCommunityCombo = new JComboBox<>(createCommunityModel);
    private final JTextField titleField = new JTextField(TEXT_COLUMNS);
    private final JTextArea descriptionArea = new JTextArea(DESCRIPTION_ROWS, TEXT_COLUMNS);
    private final JSpinner capacitySpinner =
            new JSpinner(new SpinnerNumberModel(DEFAULT_CAPACITY, MIN_CAPACITY, MAX_CAPACITY, 1));
    private final JTextField startsAtField = new JTextField(TEXT_COLUMNS);
    private final JTextField endsAtField = new JTextField(TEXT_COLUMNS);
    private final JButton publishButton = new JButton("Publish event");

    JPanel build(Runnable publish) {
        final JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(2, 2, 0, 2));
        CampusStyle.select(publishButton, true);
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 0, 2, 0);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.gridx = 0;
        gbc.gridy = 0;
        explainFields();

        addFormRow(form, gbc, "Quick template", templates());
        addFormRow(form, gbc, "Community", createCommunityCombo);
        addFormRow(form, gbc, "Title", titleField);
        addFormRow(form, gbc, "Description (optional)", new JScrollPane(descriptionArea));
        addFormRow(form, gbc, "Max people, including you (" + MIN_CAPACITY + "-" + MAX_CAPACITY + ")",
                capacitySpinner);
        addFormRow(form, gbc, "Starts at (yyyy-MM-dd HH:mm, Toronto)", startsAtField);
        addFormRow(form, gbc, "Ends at (yyyy-MM-dd HH:mm, Toronto)", endsAtField);
        addPublishRow(form, gbc);
        publishButton.addActionListener(event -> publish.run());
        return form;
    }

    private Component templates() {
        final JButton study = CampusStyle.tonal(CampusStyle.button("Study table", this::useStudyTemplate, false));
        study.setIcon(new CampusIcon(CampusIcon.Shape.BOOK, CampusStyle.BODY));
        CampusStyle.chip(study);
        return AgendaCards.actions(study);
    }

    private void addPublishRow(JPanel form, GridBagConstraints gbc) {
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.EAST;
        gbc.insets = new Insets(GAP + GAP, 0, 0, 0);
        publishButton.setFont(CampusStyle.display(CampusStyle.BODY));
        publishButton.setMargin(new Insets(GAP + 1, PUBLISH_INSET, GAP + 1, PUBLISH_INSET));
        form.add(publishButton, gbc);
        gbc.gridy++;
        gbc.weighty = 1;
        form.add(new JLabel(BLANK_LABEL), gbc);
    }

    private void explainFields() {
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        startsAtField.setToolTipText("Toronto time, for example 2026-12-03 14:00");
        endsAtField.setToolTipText("Toronto time, after the start and at most 24 hours later");
    }

    private void useStudyTemplate() {
        for (int index = 0; index < createCommunityModel.getSize(); index++) {
            if ("study".equals(createCommunityModel.getElementAt(index).getCommunityId())) {
                createCommunityCombo.setSelectedIndex(index);
            }
        }
        if (titleField.getText().isBlank()) {
            titleField.setText("Study table");
        }
        titleField.requestFocusInWindow();
    }

    private static void addFormRow(JPanel form, GridBagConstraints gbc, String label, Component field) {
        final JLabel caption = new JLabel(label);
        caption.setFont(CampusStyle.medium(CampusStyle.SMALL));
        caption.setForeground(CampusStyle.MUTED);
        final Insets usual = gbc.insets;
        gbc.insets = new Insets(GAP + 2, 0, LABEL_GAP, 0);
        if (gbc.gridy == 0) {
            gbc.insets = new Insets(0, 0, LABEL_GAP, 0);
        }
        form.add(caption, gbc);
        gbc.insets = usual;
        gbc.gridy++;
        form.add(field, gbc);
        gbc.gridy++;
    }

    private static String communityIdOf(CommunityOption option) {
        String communityId = "";
        if (option != null) {
            communityId = option.getCommunityId();
        }
        return communityId;
    }

    void reset() {
        titleField.setText("");
        descriptionArea.setText("");
        capacitySpinner.setValue(DEFAULT_CAPACITY);
        final LocalDateTime start = LocalDate.now(TORONTO).plusDays(1).atTime(LocalTime.of(DEFAULT_START_HOUR, 0));
        startsAtField.setText(start.format(START_FORMAT));
        endsAtField.setText(start.plusHours(DEFAULT_LENGTH_HOURS).format(START_FORMAT));
    }

    void setCommunities(List<CommunityOption> communities) {
        final String selected = communityIdOf((CommunityOption) createCommunityCombo.getSelectedItem());
        createCommunityModel.removeAllElements();
        for (CommunityOption community : communities) {
            createCommunityModel.addElement(community);
            if (community.getCommunityId().equalsIgnoreCase(selected)) {
                createCommunityCombo.setSelectedItem(community);
            }
        }
    }

    void publish(CreateEventController controller, String userId) {
        final CommunityOption community = (CommunityOption) createCommunityCombo.getSelectedItem();
        controller.execute(userId, communityIdOf(community), titleField.getText(), descriptionArea.getText(),
                String.valueOf(capacitySpinner.getValue()), startsAtField.getText(), endsAtField.getText());
    }
}
