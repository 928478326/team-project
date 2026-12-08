package view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import interface_adapter.social.QuestionnaireState;
import interface_adapter.social.SocialController;
import interface_adapter.social.SocialController.Answers;

/** Required registration choices followed by optional gallery and private availability. */
final class QuestionnairePanel extends JPanel {
    private static final String EMPTY_STATUS = " ";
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
    private final JLabel status = new JLabel(EMPTY_STATUS);
    private final JButton reload = new JButton("Reload saved answers");
    private final JTabbedPane tabs = new JTabbedPane();
    private final SocialController controller;
    private QuestionnaireState original;

    QuestionnairePanel(SocialController controller, Consumer<QuestionnaireState> saved) {
        super(new BorderLayout(0, CampusStyle.SPACE));
        this.controller = controller;
        setOpaque(false);
        add(CampusStyle.heading("Your matching profile",
                "Tell us what you are looking for so introductions fit you. You can update this any time."),
                BorderLayout.NORTH);
        buildTabs();
        final JPanel sheet = CampusStyle.panel(CampusStyle.WHITE, CampusStyle.GAP - 2);
        tabs.setBackground(CampusStyle.WHITE);
        sheet.add(tabs);
        add(sheet, BorderLayout.CENTER);
        add(footer(saved), BorderLayout.SOUTH);
        load();
    }

    private JPanel footer(Consumer<QuestionnaireState> saved) {
        final JButton save = new JButton("Save matching profile");
        CampusStyle.select(save, true);
        save.addActionListener(event -> save(saved));
        final JPanel footer = new JPanel(new BorderLayout(CampusStyle.GAP, 0));
        footer.setOpaque(false);
        status.putClientProperty("html.disable", true);
        status.setFont(CampusStyle.medium(CampusStyle.SMALL));
        status.setForeground(CampusStyle.ERROR);
        footer.add(status, BorderLayout.CENTER);
        final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, CampusStyle.GAP - 2, 0));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 2 - CampusStyle.GAP));
        CampusStyle.select(reload, false);
        reload.setVisible(false);
        reload.addActionListener(event -> {
            try {
                load();
            }
            catch (IllegalStateException ex) {
                status.setText(ex.getMessage());
            }
        });
        actions.add(reload);
        actions.add(save);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private void buildTabs() {
        tabs.addTab("Matching preferences", sheet(preferences()));
        tabs.addTab("Public card", sheet(publicCard()));
        tabs.addTab("Free time", sheet(freeTime()));
    }

    private JPanel preferences() {
        final JPanel fields = AgendaCards.column();
        fields.add(choices("What are you here for? (required)", Answers.GOALS, goals));
        fields.add(choices("Which communities interest you? (required)", Answers.INTERESTS, interests));
        fields.add(choices("How do you like to participate? (required)", Answers.FORMATS, formats));
        fields.add(field("Who may see your card and match with you? (required)", visibility));
        final JLabel privacy = new JLabel("<html>With buddy matching on, another student's match request can send your "
                + "public bio and matching goals<br>to Google Gemini. Details you write in your bio "
                + "could identify you.</html>");
        privacy.setFont(CampusStyle.text(CampusStyle.SMALL));
        privacy.setForeground(CampusStyle.MUTED);
        privacy.setAlignmentX(LEFT_ALIGNMENT);
        fields.add(privacy);
        return fields;
    }

    private JPanel publicCard() {
        final JPanel card = AgendaCards.column();
        card.add(field("Public bio (optional)", new JScrollPane(bio)));
        final JButton upload = new JButton("Add photos");
        CampusStyle.tonal(upload);
        upload.setIcon(new CampusIcon(CampusIcon.Shape.PLUS, CampusStyle.BODY));
        upload.addActionListener(event -> addPhotos());
        card.add(field("Profile photos (up to five, click a thumbnail to remove)", upload));
        gallery.setOpaque(false);
        gallery.setAlignmentX(LEFT_ALIGNMENT);
        card.add(gallery);
        return card;
    }

    private JPanel freeTime() {
        final JPanel schedule = AgendaCards.column();
        schedule.add(field("Private weekly free time in Toronto (optional, one line such as MON 09:00-12:00)",
                new JScrollPane(times)));
        final JButton timetable = new JButton("Import UofT timetable...");
        CampusStyle.select(timetable, false);
        timetable.setIcon(new CampusIcon(CampusIcon.Shape.DOWNLOAD, CampusStyle.BODY));
        timetable.addActionListener(event -> TimetableImport.select(timetable, controller, times::setText));
        final JPanel importer = field("Already have a timetable file?", timetable);
        schedule.add(importer);
        schedule.add(field("Private preferred campus or meeting place (optional)", place));
        return schedule;
    }

    private static JScrollPane sheet(JPanel column) {
        column.setOpaque(false);
        final JPanel top = new JPanel(new BorderLayout());
        top.setBackground(CampusStyle.WHITE);
        top.setBorder(BorderFactory.createEmptyBorder(CampusStyle.GAP - 2, CampusStyle.GAP, CampusStyle.GAP,
                CampusStyle.GAP));
        top.add(column, BorderLayout.NORTH);
        return CampusStyle.scroll(top, CampusStyle.WHITE);
    }

    static void edit(Component parent, SocialController controller, Consumer<QuestionnaireState> saved) {
        openEditor(parent, controller, saved, false);
    }

    static void editTimes(Component parent, SocialController controller, Runnable saved) {
        openEditor(parent, controller, form -> saved.run(), true);
    }

    private static void openEditor(Component parent, SocialController controller,
            Consumer<QuestionnaireState> saved, boolean timesFirst) {
        final MainShellView shell = MainShellView.containing(parent);
        final var panel = new QuestionnairePanel(controller, form -> {
            shell.back();
            saved.accept(form);
        });
        String back = "Back to my profile";
        if (timesFirst) {
            panel.tabs.removeTabAt(0);
            panel.tabs.removeTabAt(0);
            back = "Back to courses & free time";
        }
        shell.showDetail(panel, back);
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
        times.setText(form.getTimes());
        place.setText(form.getPlace());
        photos.clear();
        photos.addAll(form.getPhotos());
        original = form;
        reload.setVisible(false);
        status.setText(EMPTY_STATUS);
        renderPhotos();
    }

    private void save(Consumer<QuestionnaireState> saved) {
        final Answers answers = new Answers();
        answers.setGoals(selected(goals));
        answers.setInterests(selected(interests));
        answers.setFormats(selected(formats));
        answers.setVisibility(Objects.toString(visibility.getSelectedItem(), ""));
        answers.setBio(bio.getText());
        answers.setTimes(times.getText());
        answers.setPlace(place.getText());
        answers.setPhotos(List.copyOf(photos));
        try {
            saved.accept(controller.save(original, answers));
        }
        catch (IllegalStateException ex) {
            reload.setVisible(true);
            status.setText(ex.getMessage());
        }
        catch (IllegalArgumentException ex) {
            status.setText(ex.getMessage());
        }
    }

    private void addPhotos() {
        try {
            photos.addAll(ProfilePhotos.choose(this, MAX_PHOTOS - photos.size()));
            renderPhotos();
            status.setText(EMPTY_STATUS);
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
        final JPanel panel = new JPanel(new BorderLayout(0, CampusStyle.ICON_GAP));
        panel.setOpaque(false);
        panel.setAlignmentX(LEFT_ALIGNMENT);
        panel.setBorder(BorderFactory.createEmptyBorder(CampusStyle.GAP, 0, CampusStyle.GAP - 2, 0));
        final JLabel caption = CampusStyle.label(label, CampusStyle.BODY, false);
        caption.setFont(CampusStyle.medium(CampusStyle.BODY));
        panel.add(caption, BorderLayout.NORTH);
        if (content instanceof JButton || content instanceof JComboBox) {
            final JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            left.setOpaque(false);
            left.add(content);
            panel.add(left, BorderLayout.CENTER);
        }
        else {
            panel.add(content, BorderLayout.CENTER);
        }
        return panel;
    }

    private static JPanel choices(String label, List<String> options, Map<String, JCheckBox> boxes) {
        final int gap = CampusStyle.GAP + 8;
        final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, gap, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(0, -gap, 0, 0));
        for (String option : options) {
            final JCheckBox box = new JCheckBox(option);
            box.setOpaque(false);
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
