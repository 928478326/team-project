package data_access.in_memory;

import java.util.HashMap;
import java.util.Map;

import use_case.edit_class_times.ClassTimesDataAccessInterface;

/** In-memory implementation of the owner-scoped class timetable store. */
public final class InMemoryClassTimesDataAccess implements ClassTimesDataAccessInterface {
    private final Map<String, String> schedules = new HashMap<>();

    @Override
    public synchronized String load(String userId) {
        return schedules.getOrDefault(userId, "");
    }

    @Override
    public synchronized void save(String userId, String text) {
        schedules.put(userId, text);
    }
}
