package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import interface_adapter.social.SocialController;
import interface_adapter.social.SocialController.Answers;

/** Required registration choices followed by optional gallery and private availability. */
final class QuestionnairePanel extends JPanel {
    private static final int MAX_PHOTOS = 5;
    private final Map<String, JCheckBox> goals = new LinkedHashMap<>();
    private final Map<String, JCheckBox> interests = new LinkedHashMap<>();
    private final Map<String, JCheckBox> formats = new LinkedHashMap<>();
    private final JComboBox<String> visibility = new JComboBox<>(Answers.VISIBILITY.toArray(new String[0]));
    private final JTextArea bio = new JTextArea(2, 45);
    private final JTextArea times = new JTextArea(3, 45);
    private final JTextField place = new JTextField(40);
    private final List<String> photos = new ArrayList<>();
    private final JPanel gallery = new JPanel(new FlowLayout(FlowLayout.LEFT));
    private final JLabel status = new JLabel(" ");
    private final SocialController controller;
    private boolean editingTimes;
    private final JTabbedPane tabs = new JTabbedPane();

    QuestionnairePanel(SocialController controller, Runnable saved) {
        super(new BorderLayout());
        this.controller = controller;
        buildTabs();
        setBorder(BorderFactory.createEmptyBorder(CampusStyle.PAD, CampusStyle.PAD, CampusStyle.PAD, CampusStyle.PAD));
        add(CampusStyle.label("Your matching profile", CampusStyle.LARGE, true), BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        final JButton save = new JButton("Save matching profile");
        save.addActionListener(event -> save(saved));
        final JPanel footer = new JPanel(new BorderLayout());
        footer.add(status, BorderLayout.CENTER);
        footer.add(save, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
        load();
    }

    private void buildTabs() {
        final JPanel fields = AgendaCards.column();
        fields.add(choices("What are you here for? (required)", Answers.GOALS, goals));
        fields.add(choices("Which communities interest you? (required)", Answers.INTERESTS, interests));
        fields.add(choices("How do you like to participate? (required)", Answers.FORMATS, formats));
        fields.add(field("Who may see your card and match with you? (required)", visibility));
        tabs.addTab("Matching preferences", new JScrollPane(fields));
        final JPanel card = AgendaCards.column();
        card.add(field("Public bio (optional)", new JScrollPane(bio)));
        final JButton upload = new JButton("Add photos");
        upload.addActionListener(event -> addPhotos());
        card.add(field("Profile photos (up to five, click a thumbnail to remove)", upload));
        card.add(gallery);
        tabs.addTab("Public card", new JScrollPane(card));
        final JPanel schedule = AgendaCards.column();
        schedule.add(field("Private weekly free time in Toronto (optional, one line such as MON 09:00-12:00)",
                new JScrollPane(times)));
        final JButton timetable = new JButton("Import UofT timetable...");
        timetable.addActionListener(event -> TimetableImport.select(timetable, controller, times::setText));
        schedule.add(timetable);
        schedule.add(field("Private preferred campus or meeting place (optional)", place));
        tabs.addTab("Free time", new JScrollPane(schedule));
    }

    static void edit(Component parent, SocialController controller, Runnable saved) {
        openEditor(parent, controller, saved, false);
    }

    static void editTimes(Component parent, SocialController controller, Runnable saved) {
        openEditor(parent, controller, saved, true);
    }

    private static void openEditor(Component parent, SocialController controller, Runnable saved, boolean timesFirst) {
        final var owner = SwingUtilities.getWindowAncestor(parent);
        final var dialog = new JDialog(owner, "Edit matching profile",
                Dialog.ModalityType.DOCUMENT_MODAL);
        try {
            final var panel = new QuestionnairePanel(controller, () -> {
                dialog.dispose();
                saved.run();
            });
            if (timesFirst) {
                panel.editingTimes = true;
                panel.tabs.removeTabAt(0);
                panel.tabs.removeTabAt(0);
            }
            dialog.setContentPane(panel);
            dialog.setSize(owner.getSize());
            dialog.setLocationRelativeTo(owner);
            dialog.setVisible(true);
        }
        finally {
            dialog.dispose();
        }
    }

    private void load() {
        final var form = controller.mine();
        goals.forEach((name, box) -> box.setSelected(form.getGoals().contains(name)));
        interests.forEach((name, box) -> box.setSelected(form.getInterests().contains(name)));
        formats.forEach((name, box) -> box.setSelected(form.getFormats().contains(name)));
        visibility.setSelectedIndex(-1);
        if (!form.getVisibility().isEmpty()) {
            visibility.setSelectedItem(form.getVisibility());
        }
        bio.setText(form.getBio());
        times.setText(form.getAvailability().getTimes());
        place.setText(form.getAvailability().getPlace());
        photos.addAll(form.getPhotos());
        renderPhotos();
    }

    private void save(Runnable saved) {
        try {
            final Answers answers = new Answers();
            if (editingTimes) {
                final var current = controller.mine();
                answers.setGoals(current.getGoals());
                answers.setInterests(current.getInterests());
                answers.setFormats(current.getFormats());
                answers.setVisibility(current.getVisibility());
                answers.setBio(current.getBio());
                answers.setPhotos(current.getPhotos());
            }
            else {
                answers.setGoals(selected(goals));
                answers.setInterests(selected(interests));
                answers.setFormats(selected(formats));
                answers.setVisibility(Objects.toString(visibility.getSelectedItem(), ""));
                answers.setBio(bio.getText());
                answers.setPhotos(List.copyOf(photos));
            }
            answers.setTimes(times.getText());
            answers.setPlace(place.getText());
            controller.save(answers);
            saved.run();
        }
        catch (IllegalArgumentException | IllegalStateException ex) {
            status.setText(ex.getMessage());
        }
    }

    private void addPhotos() {
        try {
            photos.addAll(ProfilePhotos.choose(this, MAX_PHOTOS - photos.size()));
            renderPhotos();
            status.setText(" ");
        }
        catch (IOException ex) {
            status.setText(ex.getMessage());
        }
    }

    private void renderPhotos() {
        gallery.removeAll();
        for (String photo : photos) {
            final JButton remove = new JButton(ProfilePhotos.icon(photo, 56));
            remove.setToolTipText("Remove photo");
            remove.addActionListener(event -> {
                photos.remove(photo);
                renderPhotos();
            });
            gallery.add(remove);
        }
        gallery.revalidate();
        gallery.repaint();
    }

    private static JPanel field(String label, Component content) {
        final JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(label));
        panel.add(content);
        return panel;
    }

    private static JPanel choices(String label, List<String> options, Map<String, JCheckBox> boxes) {
        final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (String option : options) {
            final JCheckBox box = new JCheckBox(option);
            boxes.put(option, box);
            row.add(box);
        }
        return field(label, row);
    }

    private static Set<String> selected(Map<String, JCheckBox> boxes) {
        final Set<String> values = new LinkedHashSet<>();
        boxes.forEach((key, box) -> {
            if (box.isSelected()) {
                values.add(key);
            }
        });
        return values;
    }
}
