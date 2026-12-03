package interface_adapter.class_times;

import interface_adapter.ViewModel;

/** Observable timetable editor state. */
public final class ClassTimesViewModel extends ViewModel<ClassTimesState> {
    public static final String VIEW_NAME = "class_times";

    public ClassTimesViewModel() {
        super(VIEW_NAME);
        setState(new ClassTimesState("", "", "", false));
    }
}
