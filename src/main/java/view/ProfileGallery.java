package view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** Shows one whole gallery photo at a time and allows keyboard or pointer navigation. */
final class ProfileGallery extends JPanel {
    private static final int EDGE = 336;
    private static final int MIN_HEIGHT = 222;
    private final List<String> photos;
    private final String student;
    private final JLabel photo = new JLabel("", SwingConstants.CENTER);
    private final JLabel position = CampusStyle.label("", CampusStyle.SMALL, false);
    private final JButton previous = CampusStyle.button("Previous", () -> select(-1), false);
    private final JButton next = CampusStyle.button("Next", () -> select(1), false);
    private int index;

    ProfileGallery(List<String> photos, String student) {
        super(new BorderLayout());
        this.photos = photos;
        this.student = student;
        setOpaque(false);
        setBackground(CampusStyle.MINT);
        photo.setBorder(javax.swing.BorderFactory.createEmptyBorder(CampusStyle.GAP, CampusStyle.GAP,
                CampusStyle.GAP, CampusStyle.GAP));
        add(photo);
        if (photos.size() > 1) {
            final JPanel controls = new JPanel(new BorderLayout(CampusStyle.GAP, 0));
            controls.setOpaque(false);
            controls.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, CampusStyle.GAP, CampusStyle.GAP,
                    CampusStyle.GAP));
            previous.setIcon(new CampusIcon(CampusIcon.Shape.CHEVRON_LEFT, CampusStyle.BODY));
            next.setIcon(new CampusIcon(CampusIcon.Shape.CHEVRON_RIGHT, CampusStyle.BODY));
            next.setHorizontalTextPosition(SwingConstants.LEFT);
            controls.add(previous, BorderLayout.WEST);
            position.setHorizontalAlignment(SwingConstants.CENTER);
            position.setForeground(CampusStyle.MUTED);
            controls.add(position);
            controls.add(next, BorderLayout.EAST);
            add(controls, BorderLayout.SOUTH);
        }
        select(0);
    }

    private void select(int step) {
        index += step;
        try {
            photo.setIcon(ProfilePhotos.icon(photos.get(index), EDGE));
            photo.setText("");
        }
        catch (IllegalArgumentException ex) {
            photo.setIcon(null);
            photo.setText("Photo unavailable");
        }
        position.setText((index + 1) + " / " + photos.size());
        photo.getAccessibleContext().setAccessibleName(student + ", photo " + position.getText());
        previous.setEnabled(index > 0);
        next.setEnabled(index < photos.size() - 1);
    }

    @Override
    public Dimension getPreferredSize() {
        final Dimension size = super.getPreferredSize();
        return new Dimension(EDGE, Math.max(MIN_HEIGHT, size.height));
    }

    @Override
    protected void paintComponent(java.awt.Graphics graphics) {
        final java.awt.Graphics2D pen = (java.awt.Graphics2D) graphics.create();
        pen.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        pen.setColor(getBackground());
        pen.fillRoundRect(0, 0, getWidth(), getHeight(), CampusStyle.ARC + 2, CampusStyle.ARC + 2);
        pen.dispose();
    }
}
