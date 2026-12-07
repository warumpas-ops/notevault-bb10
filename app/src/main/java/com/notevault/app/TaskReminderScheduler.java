package com.notevault.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TaskReminderScheduler {

    public static final String MODE_OFF = "off";
    public static final String MODE_MORNING = "9am";
    public static final String MODE_THREE_TIMES = "3x";
    public static final String MODE_EVERY_3H = "3h";

    private static final int MAX_SLOTS = 6;

    public static int[] getHoursForMode(String mode) {
        if (MODE_MORNING.equals(mode)) {
            return new int[]{9};
        }
        if (MODE_THREE_TIMES.equals(mode)) {
            return new int[]{9, 14, 19};
        }
        if (MODE_EVERY_3H.equals(mode)) {
            return new int[]{9, 12, 15, 18, 21};
        }
        return new int[0];
    }

    public static void scheduleForNote(Context ctx, Note note) {
        if (ctx == null || note == null || note.id == null) return;
        cancelForNote(ctx, note.id);

        if (note.type != NoteType.TASK) return;
        if (note.dueDate == null || note.dueDate.trim().isEmpty()) return;
        if (note.notifyMode == null || MODE_OFF.equals(note.notifyMode)) return;

        int[] hours = getHoursForMode(note.notifyMode);
        int customHour = -1;
        int customMin = 0;
        if (hours.length == 0) {
            int[] hm = parseCustomTime(note.notifyMode);
            if (hm == null) return;
            customHour = hm[0];
            customMin = hm[1];
        }

        Calendar base = parseDate(note.dueDate.trim());
        if (base == null) return;

        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        long now = System.currentTimeMillis();
        if (customHour >= 0) {
            Calendar cal = (Calendar) base.clone();
            cal.set(Calendar.HOUR_OF_DAY, customHour);
            cal.set(Calendar.MINUTE, customMin);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);

            long triggerMs = cal.getTimeInMillis();
            if (triggerMs > now) {
                PendingIntent pi = buildPendingIntent(ctx, note.id, 0, PendingIntent.FLAG_UPDATE_CURRENT);
                am.set(AlarmManager.RTC_WAKEUP, triggerMs, pi);
            }
            return;
        }

        for (int i = 0; i < hours.length && i < MAX_SLOTS; i++) {
            Calendar cal = (Calendar) base.clone();
            cal.set(Calendar.HOUR_OF_DAY, hours[i]);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);

            long triggerMs = cal.getTimeInMillis();
            if (triggerMs <= now) continue;

            PendingIntent pi = buildPendingIntent(ctx, note.id, i, PendingIntent.FLAG_UPDATE_CURRENT);
            am.set(AlarmManager.RTC_WAKEUP, triggerMs, pi);
        }
    }

    public static void cancelForNote(Context ctx, String noteId) {
        if (ctx == null || noteId == null) return;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        for (int i = 0; i < MAX_SLOTS; i++) {
            PendingIntent pi = buildPendingIntent(ctx, noteId, i, PendingIntent.FLAG_NO_CREATE);
            if (pi != null) {
                am.cancel(pi);
                pi.cancel();
            }
        }
    }

    public static void rescheduleAll(Context ctx) {
        if (ctx == null) return;
        try {
            StorageManager storage = new StorageManager(ctx);
            NoteRepository repo = new NoteRepository(storage);
            List<Note> all = repo.loadAll();
            for (Note n : all) {
                if (n.type == NoteType.TASK) {
                    scheduleForNote(ctx, n);
                }
            }
        } catch (Exception ignored) {}
    }

    private static PendingIntent buildPendingIntent(Context ctx, String noteId, int slot, int flags) {
        Intent intent = new Intent(ctx, TaskReminderReceiver.class);
        intent.setAction("com.notevault.app.TASK_REMINDER_" + noteId + "_" + slot);
        intent.putExtra("note_id", noteId);
        int reqCode = (noteId.hashCode() & 0x0FFFFFFF) * 10 + slot;
        return PendingIntent.getBroadcast(ctx, reqCode, intent, flags);
    }

    public static Calendar parseDate(String yyyyMmDd) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            sdf.setLenient(false);
            Date d = sdf.parse(yyyyMmDd);
            if (d == null) return null;
            Calendar cal = Calendar.getInstance();
            cal.setTime(d);
            return cal;
        } catch (Exception e) {
            return null;
        }
    }

    public static String todayIso() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static String tomorrowIso() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, 1);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime());
    }

    public static String formatDueDateLabel(String dueDate) {
        if (dueDate == null || dueDate.trim().isEmpty()) return "none";
        String d = dueDate.trim();
        if (d.equals(todayIso())) return "today";
        if (d.equals(tomorrowIso())) return "tomorrow";
        Calendar cal = parseDate(d);
        if (cal == null) return d;
        return new SimpleDateFormat("MMM d", Locale.US).format(cal.getTime()).toLowerCase(Locale.US);
    }

    public static int[] parseCustomTime(String mode) {
        if (mode == null) return null;
        String m = mode.trim();
        if (!m.matches("\\d{1,2}:\\d{2}")) return null;
        try {
            String[] parts = m.split(":");
            int h = Integer.parseInt(parts[0]);
            int min = Integer.parseInt(parts[1]);
            if (h >= 0 && h <= 23 && min >= 0 && min <= 59) {
                return new int[]{h, min};
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static String formatNotifyLabel(String mode) {
        if (MODE_MORNING.equals(mode)) return "9am";
        if (MODE_THREE_TIMES.equals(mode)) return "9a·2p·7p";
        if (MODE_EVERY_3H.equals(mode)) return "every 3h";
        if (parseCustomTime(mode) != null) return mode.trim();
        return "off";
    }
}
