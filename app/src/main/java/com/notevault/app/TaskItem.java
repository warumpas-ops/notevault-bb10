package com.notevault.app;

public class TaskItem {
    public String text;
    public boolean done;
    public String details;

    public TaskItem(String text, boolean done, String details) {
        this.text = text;
        this.done = done;
        this.details = details == null ? "" : details;
    }

    public TaskItem(String text, boolean done) {
        this(text, done, "");
    }

    public TaskItem(String text) {
        this(text, false, "");
    }
}
