package view;

import java.awt.Component;
import java.util.Optional;

/** The questions the edit and cancel buttons ask before they act. Tests answer them directly. */
interface EventActionDialogs {

    /**
     * Asks the student to confirm an action.
     *
     * @param parent component the dialog belongs to
     * @param title dialog title
     * @param message what will happen
     * @return whether the student confirmed
     */
    boolean confirm(Component parent, String title, String message);

    /**
     * Asks the organizer for new details.
     *
     * @param parent component the dialog belongs to
     * @param fields details to start from
     * @param problem why the last attempt was not saved, or empty the first time
     * @return the new details, or empty if the organizer closed the dialog
     */
    Optional<EventEditFields> edit(Component parent, EventEditFields fields, String problem);
}
