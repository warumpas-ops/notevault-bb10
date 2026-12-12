package com.notevault.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class TaskEditorActivity extends Activity {

    private StorageManager storage;
    private NoteRepository repo;
    private Note note;

    private View rootView;
    private LinearLayout headerBar;
    private Button btnBack;
    private TextView tvHeaderTitle;
    private TextView tvCategoryBadge;
    private Button btnEditMeta;
    private View headerDivider;

    private ListView listTasks;
    private TextView tvEmptyTasks;
    private TaskAdapter adapter;

    private View bottomDivider;
    private LinearLayout inlineAddRow;
    private EditText etNewTask;
    private Button btnSubmitTask;
    private Button btnCloseAddRow;

    private LinearLayout bottomBar;
    private Button btnOpenAdd;
    private TextView tvTaskStats;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_task_editor);

        storage = new StorageManager(this);
        repo = new NoteRepository(storage);

        rootView = findViewById(R.id.rootView);
        headerBar = (LinearLayout) findViewById(R.id.headerBar);
        btnBack = (Button) findViewById(R.id.btnBack);
        tvHeaderTitle = (TextView) findViewById(R.id.tvHeaderTitle);
        tvCategoryBadge = (TextView) findViewById(R.id.tvCategoryBadge);
        btnEditMeta = (Button) findViewById(R.id.btnEditMeta);
        headerDivider = findViewById(R.id.headerDivider);

        listTasks = (ListView) findViewById(R.id.listTasks);
        tvEmptyTasks = (TextView) findViewById(R.id.tvEmptyTasks);

        bottomDivider = findViewById(R.id.bottomDivider);
        inlineAddRow = (LinearLayout) findViewById(R.id.inlineAddRow);
        etNewTask = (EditText) findViewById(R.id.etNewTask);
        etNewTask.addTextChangedListener(new VietnameseTelex.Watcher());
        btnSubmitTask = (Button) findViewById(R.id.btnSubmitTask);
        btnCloseAddRow = (Button) findViewById(R.id.btnCloseAddRow);

        bottomBar = (LinearLayout) findViewById(R.id.bottomBar);
        btnOpenAdd = (Button) findViewById(R.id.btnOpenAdd);
        tvTaskStats = (TextView) findViewById(R.id.tvTaskStats);

        applyTheme();

        String noteId = getIntent().getStringExtra("note_id");
        boolean isNew = false;
        if (noteId != null && !noteId.isEmpty()) {
            File f = storage.noteFile(noteId);
            if (f.exists()) {
                try {
                    note = repo.load(f);
                } catch (Exception e) {
                    note = new Note(NoteType.TASK);
                    isNew = true;
                }
            } else {
                note = new Note(NoteType.TASK);
                isNew = true;
            }
        } else {
            note = new Note(NoteType.TASK);
            isNew = true;
        }

        updateMetaDisplay();

        adapter = new TaskAdapter();
        listTasks.setAdapter(adapter);

        updateStats();

        // Listeners
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
                finish();
            }
        });

        btnEditMeta.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showEditMetaDialog();
            }
        });

        findViewById(R.id.titleHeaderGroup).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showEditMetaDialog();
            }
        });

        btnOpenAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddRow(true);
            }
        });

        btnCloseAddRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddRow(false);
            }
        });

        btnSubmitTask.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submitNewTask();
            }
        });

        etNewTask.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                    submitNewTask();
                    return true;
                }
                return false;
            }
        });

        // If brand new, open add row immediately
        if (isNew && note.tasks.isEmpty()) {
            showAddRow(true);
        }

        FontHelper.apply(rootView, this);
    }

    private void applyTheme() {
        ThemeManager.Palette p = ThemeManager.get(storage);
        rootView.setBackgroundColor(p.bg);
        headerBar.setBackgroundColor(p.headerBg);
        tvHeaderTitle.setTextColor(p.textPrimary);
        tvCategoryBadge.setTextColor(p.textSecondary);
        tvCategoryBadge.setBackgroundDrawable(ThemeManager.createBox(p.inputBg, p.divider, 4));
        btnBack.setTextColor(p.textSecondary);
        btnEditMeta.setTextColor(p.textPrimary);
        headerDivider.setBackgroundColor(p.divider);

        listTasks.setBackgroundColor(p.bg);
        listTasks.setDivider(new ColorDrawable(p.divider));
        listTasks.setDividerHeight(1);
        tvEmptyTasks.setTextColor(p.textSecondary);

        bottomDivider.setBackgroundColor(p.divider);
        inlineAddRow.setBackgroundColor(p.headerBg);
        etNewTask.setBackgroundDrawable(ThemeManager.createBox(p.inputBg, p.divider, 6));
        etNewTask.setTextColor(p.textPrimary);
        etNewTask.setHintTextColor(p.textSecondary);

        btnSubmitTask.setBackgroundDrawable(ThemeManager.createBox(p.btnBg, p.btnBorder, 6));
        btnSubmitTask.setTextColor(p.textPrimary);
        btnCloseAddRow.setTextColor(p.textSecondary);

        bottomBar.setBackgroundColor(p.headerBg);
        btnOpenAdd.setTextColor(p.textPrimary);
        tvTaskStats.setTextColor(p.textSecondary);
    }

    private void updateMetaDisplay() {
        if (note.title != null && !note.title.trim().isEmpty()) {
            tvHeaderTitle.setText(note.title.trim());
        } else {
            tvHeaderTitle.setText("Untitled List");
        }

        if (note.category != null && !note.category.trim().isEmpty()) {
            String cat = note.category.trim();
            if (!cat.startsWith("#")) cat = "#" + cat;
            tvCategoryBadge.setText(cat);
            tvCategoryBadge.setVisibility(View.VISIBLE);
        } else {
            tvCategoryBadge.setVisibility(View.GONE);
        }
    }

    private void updateStats() {
        int total = note.tasks != null ? note.tasks.size() : 0;
        int done = 0;
        if (note.tasks != null) {
            for (TaskItem t : note.tasks) {
                if (t.done) done++;
            }
        }
        tvTaskStats.setText(done + " / " + total + " done");
        tvEmptyTasks.setVisibility(total == 0 ? View.VISIBLE : View.GONE);
    }

    private void showAddRow(boolean show) {
        if (show) {
            inlineAddRow.setVisibility(View.VISIBLE);
            etNewTask.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(etNewTask, InputMethodManager.SHOW_IMPLICIT);
            }
        } else {
            inlineAddRow.setVisibility(View.GONE);
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(etNewTask.getWindowToken(), 0);
            }
        }
    }

    private void submitNewTask() {
        String itemText = etNewTask.getText().toString().trim();
        if (!itemText.isEmpty()) {
            note.tasks.add(new TaskItem(itemText, false));
            etNewTask.setText("");
            adapter.notifyDataSetChanged();
            updateStats();
            listTasks.setSelection(adapter.getCount() - 1);
            save();
        }
    }

    private void showEditMetaDialog() {
        final ThemeManager.Palette p = ThemeManager.get(storage);
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("[edit list details]");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 16, 24, 8);

        final EditText inputTitle = new EditText(this);
        inputTitle.addTextChangedListener(new VietnameseTelex.Watcher());
        inputTitle.setHint("title (e.g. Groceries)");
        inputTitle.setText(note.title == null ? "" : note.title);
        inputTitle.setTextColor(p.textPrimary);
        inputTitle.setHintTextColor(p.textSecondary);
        inputTitle.setSingleLine(true);
        layout.addView(inputTitle);

        final EditText inputCategory = new EditText(this);
        inputCategory.addTextChangedListener(new VietnameseTelex.Watcher());
        inputCategory.setHint("category (optional, e.g. home)");
        inputCategory.setText(note.category == null ? "" : note.category);
        inputCategory.setTextColor(p.textPrimary);
        inputCategory.setHintTextColor(p.textSecondary);
        inputCategory.setSingleLine(true);
        layout.addView(inputCategory);

        final String[] pendingDue = new String[]{ note.dueDate == null ? "" : note.dueDate };
        final String[] pendingNotify = new String[]{
                (note.notifyMode == null || note.notifyMode.isEmpty()) ? TaskReminderScheduler.MODE_OFF : note.notifyMode
        };

        final Button btnDueDate = new Button(this);
        LinearLayout.LayoutParams dueLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        dueLp.topMargin = 14;
        btnDueDate.setLayoutParams(dueLp);
        btnDueDate.setAllCaps(false);
        btnDueDate.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        btnDueDate.setPadding(16, 14, 16, 14);
        btnDueDate.setTextSize(13f);
        btnDueDate.setTextColor(p.textPrimary);
        btnDueDate.setBackgroundDrawable(ThemeManager.createBox(p.btnBg, p.btnBorder, 6));
        updateDueButtonText(btnDueDate, pendingDue[0], pendingNotify[0]);
        btnDueDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDueDatePickerDialog(pendingDue, pendingNotify, new Runnable() {
                    @Override
                    public void run() {
                        updateDueButtonText(btnDueDate, pendingDue[0], pendingNotify[0]);
                    }
                });
            }
        });
        layout.addView(btnDueDate);

        FontHelper.apply(layout, this);
        builder.setView(layout);

        builder.setPositiveButton("[save]", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                note.title = inputTitle.getText().toString().trim();
                note.category = inputCategory.getText().toString().trim();
                note.dueDate = pendingDue[0];
                note.notifyMode = pendingNotify[0];
                updateMetaDisplay();
                save();
                TaskReminderScheduler.scheduleForNote(TaskEditorActivity.this, note);
            }
        });
        builder.setNegativeButton("[cancel]", null);
        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void updateDueButtonText(Button btn, String dueDate, String notifyMode) {
        if (dueDate == null || dueDate.trim().isEmpty()) {
            btn.setText("[due date]  none >");
        } else {
            String dayLabel = TaskReminderScheduler.formatDueDateLabel(dueDate);
            String pingLabel = TaskReminderScheduler.formatNotifyLabel(notifyMode);
            if ("off".equals(pingLabel)) {
                btn.setText("[due date]  " + dayLabel + " >");
            } else {
                btn.setText("[due date]  " + dayLabel + " · " + pingLabel + " >");
            }
        }
    }

    private void showDueDatePickerDialog(final String[] pendingDue, final String[] pendingNotify, final Runnable onSaved) {
        final ThemeManager.Palette p = ThemeManager.get(storage);
        final String[] draftDue = new String[]{ pendingDue[0] };
        final String[] draftNotify = new String[]{ pendingNotify[0] };

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("[due date & pings]");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 14, 24, 10);

        final TextView tvDayLabel = new TextView(this);
        tvDayLabel.setText("day for this list: " + TaskReminderScheduler.formatDueDateLabel(draftDue[0]));
        tvDayLabel.setTextColor(p.textSecondary);
        tvDayLabel.setTextSize(12f);
        root.addView(tvDayLabel);

        LinearLayout dayRow = new LinearLayout(this);
        dayRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = 8;
        rowLp.bottomMargin = 14;
        dayRow.setLayoutParams(rowLp);

        final Button bToday = makeChipButton(p, "today");
        final Button bTmrw = makeChipButton(p, "tmrw");
        final Button bPick = makeChipButton(p, "pick");
        final Button bNone = makeChipButton(p, "none");
        dayRow.addView(bToday);
        dayRow.addView(bTmrw);
        dayRow.addView(bPick);
        dayRow.addView(bNone);
        root.addView(dayRow);

        final TextView tvPingLabel = new TextView(this);
        tvPingLabel.setText("notify during that day: " + TaskReminderScheduler.formatNotifyLabel(draftNotify[0]));
        tvPingLabel.setTextColor(p.textSecondary);
        tvPingLabel.setTextSize(12f);
        root.addView(tvPingLabel);

        LinearLayout pingRow = new LinearLayout(this);
        pingRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams pingLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pingLp.topMargin = 8;
        pingRow.setLayoutParams(pingLp);

        final Button bPickTime = makeChipButton(p, "pick");
        final Button b3x = makeChipButton(p, "9a·2p·7p");
        final Button b3h = makeChipButton(p, "every 3h");
        final Button bOff = makeChipButton(p, "off");
        pingRow.addView(bPickTime);
        pingRow.addView(b3x);
        pingRow.addView(b3h);
        pingRow.addView(bOff);
        root.addView(pingRow);

        final Runnable refreshChips = new Runnable() {
            @Override
            public void run() {
                String d = draftDue[0] == null ? "" : draftDue[0];
                String n = draftNotify[0] == null ? TaskReminderScheduler.MODE_OFF : draftNotify[0];
                tvDayLabel.setText("day for this list: " + TaskReminderScheduler.formatDueDateLabel(d));
                tvPingLabel.setText("notify during that day: " + TaskReminderScheduler.formatNotifyLabel(n));

                boolean isToday = d.equals(TaskReminderScheduler.todayIso());
                boolean isTmrw = d.equals(TaskReminderScheduler.tomorrowIso());
                boolean isCustom = !d.isEmpty() && !isToday && !isTmrw;
                styleChipButton(p, bToday, isToday);
                styleChipButton(p, bTmrw, isTmrw);
                styleChipButton(p, bPick, isCustom);
                styleChipButton(p, bNone, d.isEmpty());

                boolean isCustomTime = TaskReminderScheduler.parseCustomTime(n) != null;
                styleChipButton(p, bPickTime, isCustomTime);
                styleChipButton(p, b3x, TaskReminderScheduler.MODE_THREE_TIMES.equals(n));
                styleChipButton(p, b3h, TaskReminderScheduler.MODE_EVERY_3H.equals(n));
                styleChipButton(p, bOff, TaskReminderScheduler.MODE_OFF.equals(n));
            }
        };

        View.OnClickListener dayClick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (v == bToday) {
                    draftDue[0] = TaskReminderScheduler.todayIso();
                } else if (v == bTmrw) {
                    draftDue[0] = TaskReminderScheduler.tomorrowIso();
                } else if (v == bNone) {
                    draftDue[0] = "";
                    draftNotify[0] = TaskReminderScheduler.MODE_OFF;
                }
                if (!draftDue[0].isEmpty() && TaskReminderScheduler.MODE_OFF.equals(draftNotify[0])) {
                    draftNotify[0] = TaskReminderScheduler.MODE_THREE_TIMES;
                }
                refreshChips.run();
            }
        };
        bToday.setOnClickListener(dayClick);
        bTmrw.setOnClickListener(dayClick);
        bNone.setOnClickListener(dayClick);
        bPick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar cal = TaskReminderScheduler.parseDate(draftDue[0]);
                if (cal == null) cal = Calendar.getInstance();
                new DatePickerDialog(TaskEditorActivity.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        Calendar picked = Calendar.getInstance();
                        picked.set(year, month, dayOfMonth);
                        draftDue[0] = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(picked.getTime());
                        if (TaskReminderScheduler.MODE_OFF.equals(draftNotify[0])) {
                            draftNotify[0] = TaskReminderScheduler.MODE_THREE_TIMES;
                        }
                        refreshChips.run();
                    }
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
            }
        });

        View.OnClickListener pingClick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (v == b3x) draftNotify[0] = TaskReminderScheduler.MODE_THREE_TIMES;
                else if (v == b3h) draftNotify[0] = TaskReminderScheduler.MODE_EVERY_3H;
                else if (v == bOff) draftNotify[0] = TaskReminderScheduler.MODE_OFF;
                if (!TaskReminderScheduler.MODE_OFF.equals(draftNotify[0]) && (draftDue[0] == null || draftDue[0].isEmpty())) {
                    draftDue[0] = TaskReminderScheduler.todayIso();
                }
                refreshChips.run();
            }
        };
        bPickTime.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int[] existing = TaskReminderScheduler.parseCustomTime(draftNotify[0]);
                Calendar now = Calendar.getInstance();
                int initHour = existing != null ? existing[0] : now.get(Calendar.HOUR_OF_DAY);
                int initMin = existing != null ? existing[1] : now.get(Calendar.MINUTE);
                new TimePickerDialog(TaskEditorActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                        draftNotify[0] = String.format(Locale.US, "%02d:%02d", hourOfDay, minute);
                        if (draftDue[0] == null || draftDue[0].isEmpty()) {
                            draftDue[0] = TaskReminderScheduler.todayIso();
                        }
                        refreshChips.run();
                    }
                }, initHour, initMin, DateFormat.is24HourFormat(TaskEditorActivity.this)).show();
            }
        });
        b3x.setOnClickListener(pingClick);
        b3h.setOnClickListener(pingClick);
        bOff.setOnClickListener(pingClick);

        refreshChips.run();
        FontHelper.apply(root, this);
        builder.setView(root);

        builder.setPositiveButton("[ok]", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                pendingDue[0] = draftDue[0];
                pendingNotify[0] = draftNotify[0];
                if (onSaved != null) onSaved.run();
            }
        });
        builder.setNegativeButton("[cancel]", null);
        builder.create().show();
    }

    private Button makeChipButton(ThemeManager.Palette p, String label) {
        Button b = new Button(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = 3;
        lp.rightMargin = 3;
        b.setLayoutParams(lp);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(11f);
        b.setPadding(4, 10, 4, 10);
        styleChipButton(p, b, false);
        return b;
    }

    private void styleChipButton(ThemeManager.Palette p, Button b, boolean active) {
        if (active) {
            b.setTextColor(p.bg);
            b.setBackgroundDrawable(ThemeManager.createBox(p.textPrimary, p.textPrimary, 4));
        } else {
            b.setTextColor(p.textSecondary);
            b.setBackgroundDrawable(ThemeManager.createBox(p.btnBg, p.btnBorder, 4));
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        // Physical keyboard shortcut 'A' opens quick add row
        if (keyCode == KeyEvent.KEYCODE_A && inlineAddRow.getVisibility() != View.VISIBLE) {
            showAddRow(true);
            return true;
        }
        // Physical keyboard shortcut 'E' edits details
        if (keyCode == KeyEvent.KEYCODE_E && inlineAddRow.getVisibility() != View.VISIBLE) {
            showEditMetaDialog();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK && inlineAddRow.getVisibility() == View.VISIBLE) {
            showAddRow(false);
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void save() {
        if (note == null) return;
        boolean hasTitle = note.title != null && !note.title.trim().isEmpty();
        boolean hasTasks = note.tasks != null && !note.tasks.isEmpty();
        boolean hasCat = note.category != null && !note.category.trim().isEmpty();

        if (!hasTitle && !hasTasks && !hasCat) {
            return;
        }
        if (!hasTitle) {
            note.title = "Untitled List";
        }

        try {
            repo.save(note);
        } catch (Exception e) {
            // silent save
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        save();
    }

    private class TaskAdapter extends BaseAdapter {
        private int expandedPosition = -1;
        private int editingPosition = -1;
        private long lastTapTime = 0;
        private int lastTapPosition = -1;
        private final Handler tapHandler = new Handler();
        private Runnable pendingTapRunnable = null;

        @Override
        public int getCount() {
            return note.tasks != null ? note.tasks.size() : 0;
        }

        @Override
        public Object getItem(int position) {
            return note.tasks.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        private void commitDetails(final TaskItem item, final int position, final EditText et) {
            item.details = et.getText().toString().trim();
            editingPosition = -1;
            expandedPosition = item.details.isEmpty() ? -1 : position;
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(et.getWindowToken(), 0);
            notifyDataSetChanged();
            save();
        }

        @Override
        public View getView(final int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(TaskEditorActivity.this).inflate(R.layout.item_task, parent, false);
            }
            final TaskItem item = note.tasks.get(position);
            final ThemeManager.Palette p = ThemeManager.get(storage);

            convertView.setBackgroundColor(p.bg);

            CheckBox cb = (CheckBox) convertView.findViewById(R.id.cbTask);
            final TextView tv = (TextView) convertView.findViewById(R.id.tvTaskText);
            Button btnDel = (Button) convertView.findViewById(R.id.btnDeleteTask);

            LinearLayout layoutDetails = (LinearLayout) convertView.findViewById(R.id.layoutTaskDetails);
            ArrowView arrowView = (ArrowView) convertView.findViewById(R.id.arrowView);
            TextView tvDetails = (TextView) convertView.findViewById(R.id.tvTaskDetails);
            final EditText etDetails = (EditText) convertView.findViewById(R.id.etTaskDetails);

            tv.setText(item.text);
            btnDel.setTextColor(p.textSecondary);

            cb.setOnCheckedChangeListener(null);
            cb.setChecked(item.done);
            applyStrikethrough(tv, item.done, p);

            final boolean hasDetails = item.details != null && !item.details.trim().isEmpty();

            if (editingPosition == position) {
                layoutDetails.setVisibility(View.VISIBLE);
                arrowView.setArrowColor(p.textSecondary);
                tvDetails.setVisibility(View.GONE);
                etDetails.setVisibility(View.VISIBLE);

                etDetails.setBackgroundDrawable(ThemeManager.createBox(p.inputBg, p.btnBorder, 4));
                etDetails.setTextColor(p.textPrimary);
                etDetails.setHintTextColor(p.textSecondary);

                if (!etDetails.hasFocus()) {
                    etDetails.setText(item.details == null ? "" : item.details);
                    etDetails.setSelection(etDetails.getText().length());
                    etDetails.requestFocus();
                    etDetails.post(new Runnable() {
                        @Override
                        public void run() {
                            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                            if (imm != null) imm.showSoftInput(etDetails, InputMethodManager.SHOW_IMPLICIT);
                        }
                    });
                }

                etDetails.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                    @Override
                    public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                        if (actionId == EditorInfo.IME_ACTION_DONE ||
                            (event != null && (event.getKeyCode() == KeyEvent.KEYCODE_ENTER || event.getKeyCode() == KeyEvent.KEYCODE_NUMPAD_ENTER))) {
                            commitDetails(item, position, etDetails);
                            return true;
                        }
                        return false;
                    }
                });

                etDetails.setOnKeyListener(new View.OnKeyListener() {
                    @Override
                    public boolean onKey(View v, int keyCode, KeyEvent event) {
                        if (event.getAction() == KeyEvent.ACTION_DOWN &&
                            (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER)) {
                            commitDetails(item, position, etDetails);
                            return true;
                        }
                        return false;
                    }
                });
            } else if (expandedPosition == position && hasDetails) {
                layoutDetails.setVisibility(View.VISIBLE);
                arrowView.setArrowColor(p.textSecondary);
                tvDetails.setVisibility(View.VISIBLE);
                tvDetails.setText(item.details);
                tvDetails.setTextColor(p.textSecondary);
                etDetails.setVisibility(View.GONE);

                tvDetails.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        editingPosition = position;
                        notifyDataSetChanged();
                    }
                });
            } else {
                layoutDetails.setVisibility(View.GONE);
            }

            // Single tap: reveal/hide details if present (or toggle done if no details)
            // Double tap: open inline arrow editor to add/edit details
            convertView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    long now = System.currentTimeMillis();
                    if (lastTapPosition == position && (now - lastTapTime) < 320) {
                        if (pendingTapRunnable != null) {
                            tapHandler.removeCallbacks(pendingTapRunnable);
                            pendingTapRunnable = null;
                        }
                        lastTapTime = 0;
                        lastTapPosition = -1;
                        editingPosition = position;
                        expandedPosition = position;
                        notifyDataSetChanged();
                    } else {
                        lastTapTime = now;
                        lastTapPosition = position;
                        if (pendingTapRunnable != null) {
                            tapHandler.removeCallbacks(pendingTapRunnable);
                        }
                        pendingTapRunnable = new Runnable() {
                            @Override
                            public void run() {
                                if (hasDetails) {
                                    expandedPosition = (expandedPosition == position) ? -1 : position;
                                    editingPosition = -1;
                                    notifyDataSetChanged();
                                } else {
                                    item.done = !item.done;
                                    applyStrikethrough(tv, item.done, p);
                                    notifyDataSetChanged();
                                    updateStats();
                                    save();
                                }
                            }
                        };
                        tapHandler.postDelayed(pendingTapRunnable, 270);
                    }
                }
            });

            cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    item.done = isChecked;
                    applyStrikethrough(tv, isChecked, p);
                    updateStats();
                    save();
                }
            });

            btnDel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (expandedPosition == position) expandedPosition = -1;
                    else if (expandedPosition > position) expandedPosition--;
                    if (editingPosition == position) editingPosition = -1;
                    else if (editingPosition > position) editingPosition--;
                    note.tasks.remove(position);
                    notifyDataSetChanged();
                    updateStats();
                    save();
                }
            });

            FontHelper.apply(convertView, TaskEditorActivity.this);
            return convertView;
        }

        private void applyStrikethrough(TextView tv, boolean isDone, ThemeManager.Palette p) {
            if (isDone) {
                tv.setPaintFlags(tv.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                tv.setTextColor(p.textSecondary);
            } else {
                tv.setPaintFlags(tv.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                tv.setTextColor(p.textPrimary);
            }
        }
    }
}
