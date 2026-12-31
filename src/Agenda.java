package dev.vlad.paperhome;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

// Calendar Wave's selection rules. CalendarContract encodes all-day dates at UTC midnight.
final class Agenda {
    record Row(String title, String date, boolean allDay, long start, long expiry) {
        String details(String localTime) {
            return date+" · "+(allDay?"All day":localTime);
        }
    }
    final List<Row> rows = new ArrayList<>(5);
    private final Set<String> holidays = new HashSet<>();
    private final long now;
    private final ZoneId zone;
    private final LocalDate today;

    Agenda(long now, ZoneId zone) {
        this.now = now;
        this.zone = zone;
        today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
    }

    boolean full() { return rows.size() == 5; }

    void add(long start, long end, boolean all, String title, boolean masked) {
        if (full() || (!all && start < now)) return;
        LocalDate day = Instant.ofEpochMilli(start).atZone(all ? ZoneOffset.UTC : zone).toLocalDate();
        long expiry = start + 1000;
        if (all) {
            expiry = Instant.ofEpochMilli(end).atZone(ZoneOffset.UTC).toLocalDate()
                    .atStartOfDay(zone).toInstant().toEpochMilli();
            if (expiry <= now) return;
            if (day.isBefore(today)) day = today;
        }
        String label = masked || title == null ? "" : title.replaceAll("[\\s\\p{Z}]+", " ").trim();
        if (all && !label.isEmpty()) {
            String key = start + ":" + end + ":" + label.replace('’',(char)39).toLowerCase(Locale.ROOT);
            if (!holidays.add(key)) return;
        }
        String date = day.equals(today) ? "Today" : day.equals(today.plusDays(1)) ? "Tomorrow"
                : day.format(DateTimeFormatter.ofPattern("EEE, MMM d"));
        rows.add(new Row(label.isEmpty() ? "Busy" : label, date, all, start, expiry));
    }

    long nextRefresh() {
        long next = Math.min(now + 1800000, today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli());
        for (var row : rows) next = Math.min(next, row.expiry());
        return next;
    }
}
