package com.notevault.app;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.io.File;

public class TaskReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            TaskReminderScheduler.rescheduleAll(context);
            return;
        }

        String noteId = intent.getStringExtra("note_id");
        if (noteId == null || noteId.isEmpty()) return;

        try {
            StorageManager storage = new StorageManager(context);
            NoteRepository repo = new NoteRepository(storage);
            File f = storage.noteFile(noteId);
            if (!f.exists()) return;

            Note note = repo.load(f);
            if (note == null || note.type != NoteType.TASK) return;
            if (note.dueDate == null || note.dueDate.trim().isEmpty()) return;
            if (note.notifyMode == null || TaskReminderScheduler.MODE_OFF.equals(note.notifyMode)) return;

            int remaining = 0;
            StringBuilder preview = new StringBuilder();
            if (note.tasks != null) {
                for (TaskItem item : note.tasks) {
                    if (!item.done) {
                        remaining++;
                        if (preview.length() > 0) preview.append(" • ");
                        if (preview.length() < 120) {
                            preview.append(item.text);
                        }
                    }
                }
            }

            // Skip notification automatically if all tasks are already done
            if (remaining == 0) return;

            Intent openIntent = new Intent(context, TaskEditorActivity.class);
            openIntent.putExtra("note_id", note.id);
            openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(
                    context,
                    note.id.hashCode(),
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT
            );

            String title = note.displayTitle() + " (" + remaining + " left)";
            String text = preview.length() > 0 ? preview.toString() : "tap to open checklist";

            Notification.Builder builder = new Notification.Builder(context)
                    .setSmallIcon(R.drawable.ic_launcher)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .setDefaults(Notification.DEFAULT_ALL);

            Notification notif = Build.VERSION.SDK_INT >= 16
                    ? builder.build()
                    : builder.getNotification();

            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.notify(note.id.hashCode(), notif);
            }
        } catch (Exception ignored) {}
    }
}
