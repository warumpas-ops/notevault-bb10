package com.notevault.app;

import android.app.Activity;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

public class SettingsActivity extends Activity {

    private StorageManager storage;
    private NoteRepository repo;

    private ScrollView rootScrollView;
    private LinearLayout rootView;
    private LinearLayout headerBar;
    private TextView tvHeaderTitle;
    private Button btnBack;
    private Button btnSave;
    private View headerDivider;

    private TextView tvThemeHeader;
    private LinearLayout themeRow;
    private TextView tvThemeLabel;
    private CheckBox cbDarkMode;
    private TextView tvNoteSizeLabel;
    private Button btnSize14, btnSize16, btnSize18, btnSize20;
    private TextView tvNoteSizeSample;
    private View themeDivider;

    private TextView tvStorageHeader;
    private LinearLayout sdRow;
    private TextView tvSdLabel;
    private CheckBox cbSdCard;
    private TextView tvCustomPathLabel;
    private EditText etCustomPath;
    private TextView tvCurrentPath;
    private View storageDivider;

    private TextView tvExportHeader;
    private Button btnExport;
    private TextView tvExportResult;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        storage = new StorageManager(this);
        repo = new NoteRepository(storage);

        rootScrollView = (ScrollView) findViewById(R.id.rootScrollView);
        rootView = (LinearLayout) findViewById(R.id.rootView);
        headerBar = (LinearLayout) findViewById(R.id.headerBar);
        tvHeaderTitle = (TextView) findViewById(R.id.tvHeaderTitle);
        btnBack = (Button) findViewById(R.id.btnBack);
        btnSave = (Button) findViewById(R.id.btnSave);
        headerDivider = findViewById(R.id.headerDivider);

        tvThemeHeader = (TextView) findViewById(R.id.tvThemeHeader);
        themeRow = (LinearLayout) findViewById(R.id.themeRow);
        tvThemeLabel = (TextView) findViewById(R.id.tvThemeLabel);
        cbDarkMode = (CheckBox) findViewById(R.id.cbDarkMode);
        tvNoteSizeLabel = (TextView) findViewById(R.id.tvNoteSizeLabel);
        btnSize14 = (Button) findViewById(R.id.btnSize14);
        btnSize16 = (Button) findViewById(R.id.btnSize16);
        btnSize18 = (Button) findViewById(R.id.btnSize18);
        btnSize20 = (Button) findViewById(R.id.btnSize20);
        tvNoteSizeSample = (TextView) findViewById(R.id.tvNoteSizeSample);
        themeDivider = findViewById(R.id.themeDivider);

        tvStorageHeader = (TextView) findViewById(R.id.tvStorageHeader);
        sdRow = (LinearLayout) findViewById(R.id.sdRow);
        tvSdLabel = (TextView) findViewById(R.id.tvSdLabel);
        cbSdCard = (CheckBox) findViewById(R.id.cbSdCard);
        tvCustomPathLabel = (TextView) findViewById(R.id.tvCustomPathLabel);
        etCustomPath = (EditText) findViewById(R.id.etCustomPath);
        tvCurrentPath = (TextView) findViewById(R.id.tvCurrentPath);
        storageDivider = findViewById(R.id.storageDivider);

        tvExportHeader = (TextView) findViewById(R.id.tvExportHeader);
        btnExport = (Button) findViewById(R.id.btnExport);
        tvExportResult = (TextView) findViewById(R.id.tvExportResult);

        cbDarkMode.setChecked(storage.isDarkTheme());
        cbSdCard.setChecked(storage.isUseSd());
        etCustomPath.setText(storage.getCustomPath());
        updateCurrentPathDisplay();

        cbDarkMode.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                storage.setDarkTheme(isChecked);
                applyTheme();
            }
        });

        View.OnClickListener sizeClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int sz = 14;
                if (v == btnSize16) sz = 16;
                else if (v == btnSize18) sz = 18;
                else if (v == btnSize20) sz = 20;
                storage.setNoteTextSize(sz);
                applyTheme();
            }
        };
        btnSize14.setOnClickListener(sizeClickListener);
        btnSize16.setOnClickListener(sizeClickListener);
        btnSize18.setOnClickListener(sizeClickListener);
        btnSize20.setOnClickListener(sizeClickListener);

        cbSdCard.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                storage.setUseSd(isChecked);
                storage.migrateLegacyNotesIfNeeded();
                updateCurrentPathDisplay();
            }
        });

        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
                finish();
            }
        });

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
                Toast.makeText(SettingsActivity.this, "Settings saved", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        btnExport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportNotes();
            }
        });

        applyTheme();
    }

    private void applyTheme() {
        ThemeManager.Palette p = ThemeManager.get(storage);

        rootScrollView.setBackgroundColor(p.bg);
        rootView.setBackgroundColor(p.bg);
        headerBar.setBackgroundColor(p.headerBg);
        tvHeaderTitle.setTextColor(p.textPrimary);
        btnBack.setTextColor(p.textSecondary);
        btnSave.setTextColor(p.textPrimary);
        headerDivider.setBackgroundColor(p.divider);

        tvThemeHeader.setTextColor(p.textSecondary);
        themeRow.setBackgroundColor(p.bg);
        tvThemeLabel.setTextColor(p.textPrimary);
        tvNoteSizeLabel.setTextColor(p.textPrimary);
        tvNoteSizeSample.setBackgroundDrawable(ThemeManager.createBox(p.inputBg, p.divider, 6));
        tvNoteSizeSample.setTextColor(p.textPrimary);
        themeDivider.setBackgroundColor(p.divider);

        tvStorageHeader.setTextColor(p.textSecondary);
        sdRow.setBackgroundColor(p.bg);
        tvSdLabel.setTextColor(p.textPrimary);
        tvCustomPathLabel.setTextColor(p.textSecondary);

        etCustomPath.setBackgroundDrawable(ThemeManager.createBox(p.inputBg, p.divider, 6));
        etCustomPath.setTextColor(p.textPrimary);
        etCustomPath.setHintTextColor(p.textSecondary);

        tvCurrentPath.setTextColor(p.textSecondary);
        storageDivider.setBackgroundColor(p.divider);

        tvExportHeader.setTextColor(p.textSecondary);
        btnExport.setBackgroundDrawable(ThemeManager.createBox(p.btnBg, p.btnBorder, 6));
        btnExport.setTextColor(p.textPrimary);

        tvExportResult.setTextColor(p.textSecondary);

        FontHelper.apply(rootView, this);

        int noteSize = storage.getNoteTextSize();
        styleSizeButton(btnSize14, noteSize == 14, p);
        styleSizeButton(btnSize16, noteSize == 16, p);
        styleSizeButton(btnSize18, noteSize == 18, p);
        styleSizeButton(btnSize20, noteSize == 20, p);
        tvNoteSizeSample.setTextSize(TypedValue.COMPLEX_UNIT_SP, noteSize);
    }

    private void styleSizeButton(Button btn, boolean selected, ThemeManager.Palette p) {
        if (selected) {
            btn.setBackgroundDrawable(ThemeManager.createBox(p.textPrimary, p.textPrimary, 6));
            btn.setTextColor(p.bg);
        } else {
            btn.setBackgroundDrawable(ThemeManager.createBox(p.btnBg, p.btnBorder, 6));
            btn.setTextColor(p.textSecondary);
        }
    }

    private void updateCurrentPathDisplay() {
        tvCurrentPath.setText("active storage path:\n" + storage.storageDescription());
    }

    private void save() {
        storage.setDarkTheme(cbDarkMode.isChecked());
        storage.setUseSd(cbSdCard.isChecked());
        storage.setCustomPath(etCustomPath.getText().toString().trim());
        updateCurrentPathDisplay();
    }

    private void exportNotes() {
        save();
        try {
            File exportFile = new File(storage.notesDir(), "NoteVault_Export_" + System.currentTimeMillis() + ".txt");
            repo.exportAll(exportFile);
            tvExportResult.setText("[ exported successfully to ]\n" + exportFile.getAbsolutePath());
            Toast.makeText(this, "Exported successfully", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            tvExportResult.setText("[ export failed ] " + e.getMessage());
            Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        save();
    }
}
