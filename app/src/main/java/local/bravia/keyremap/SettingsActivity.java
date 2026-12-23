package local.bravia.keyremap;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.ArrayAdapter;
import android.widget.CheckedTextView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SettingsActivity extends Activity {
    private static final int TEXT_PRIMARY = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFFB9C7D1;
    private static final int ACCENT = 0xFF80D4FF;
    private static final int BUTTON_FILL = 0xFF263743;

    private MappingSettings settings;
    private TextView serviceStatus;
    private TextView mappingStatus;
    private TextView targetName;
    private Button toggleButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        settings = new MappingSettings(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(64), dp(28), dp(64), dp(28));
        scroll.addView(page, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        TextView heading = addText(page, R.string.app_name, 30, TEXT_PRIMARY, 0);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        addText(page, R.string.subtitle, 16, TEXT_SECONDARY, 4);
        serviceStatus = addText(page, R.string.service_disabled, 18, TEXT_SECONDARY, 20);
        mappingStatus = addText(page, R.string.mapping_enabled, 18, TEXT_SECONDARY, 4);
        addText(page, R.string.current_target, 16, TEXT_SECONDARY, 20);
        targetName = addText(page, R.string.app_name, 25, TEXT_PRIMARY, 3);
        targetName.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        Button serviceButton = addButton(page, R.string.service_settings, 20);
        serviceButton.setOnClickListener(view -> openAccessibilitySettings());
        toggleButton = addButton(page, R.string.pause_mapping, 8);
        toggleButton.setOnClickListener(view -> {
            settings.setEnabled(!settings.isEnabled());
            refresh();
        });
        Button chooseButton = addButton(page, R.string.choose_target, 8);
        chooseButton.setOnClickListener(view -> showAppPicker());
        Button resetButton = addButton(page, R.string.reset_target, 8);
        resetButton.setOnClickListener(view -> {
            settings.setTarget(MappingSettings.DEFAULT_TARGET);
            refresh();
        });

        serviceButton.requestFocus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        boolean authorized = isServiceEnabled();
        serviceStatus.setText(authorized ? R.string.service_enabled : R.string.service_disabled);
        serviceStatus.setTextColor(authorized ? ACCENT : TEXT_SECONDARY);
        boolean enabled = settings.isEnabled();
        mappingStatus.setText(enabled ? R.string.mapping_enabled : R.string.mapping_paused);
        toggleButton.setText(enabled ? R.string.pause_mapping : R.string.resume_mapping);
        ComponentName target = settings.getTarget();
        targetName.setText(targetLabel(target));
    }

    private boolean isServiceEnabled() {
        AccessibilityManager manager = getSystemService(AccessibilityManager.class);
        ComponentName ownService = new ComponentName(this, VideoKeyService.class);
        for (AccessibilityServiceInfo info : manager.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            ComponentName enabledService = ComponentName.unflattenFromString(info.getId());
            if (ownService.equals(enabledService)) {
                return true;
            }
        }
        return false;
    }

    private String targetLabel(ComponentName target) {
        try {
            ActivityInfo info = getPackageManager().getActivityInfo(target, 0);
            return info.loadLabel(getPackageManager()).toString();
        } catch (PackageManager.NameNotFoundException exception) {
            String name = MappingSettings.DEFAULT_TARGET.equals(target) ? "Apple TV" : target.getPackageName();
            return getString(R.string.unavailable_target, name);
        }
    }

    private void openAccessibilitySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (ActivityNotFoundException exception) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (ActivityNotFoundException unavailable) {
                Toast.makeText(this, R.string.cannot_open_settings, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showAppPicker() {
        Map<String, ResolveInfo> byPackage = new LinkedHashMap<>();
        collectApps(Intent.CATEGORY_LEANBACK_LAUNCHER, byPackage);
        collectApps(Intent.CATEGORY_LAUNCHER, byPackage);
        List<ResolveInfo> apps = new ArrayList<>(byPackage.values());
        PackageManager manager = getPackageManager();
        Collator collator = Collator.getInstance();
        apps.sort((left, right) -> {
            int result = collator.compare(left.loadLabel(manager).toString(), right.loadLabel(manager).toString());
            return result != 0 ? result : left.activityInfo.packageName.compareTo(right.activityInfo.packageName);
        });

        if (apps.isEmpty()) {
            new AlertDialog.Builder(this).setMessage(R.string.no_apps)
                    .setPositiveButton(android.R.string.ok, null).show();
            return;
        }

        CharSequence[] labels = new CharSequence[apps.size()];
        int selected = -1;
        for (int i = 0; i < apps.size(); i++) {
            ResolveInfo app = apps.get(i);
            labels[i] = app.loadLabel(manager) + "\n" + app.activityInfo.packageName;
            if (app.activityInfo.packageName.equals(settings.getTarget().getPackageName())) {
                selected = i;
            }
        }
        ArrayAdapter<CharSequence> adapter = new ArrayAdapter<CharSequence>(
                this, android.R.layout.simple_list_item_single_choice, labels) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                CheckedTextView row = (CheckedTextView) super.getView(position, convertView, parent);
                row.setSingleLine(false);
                row.setMaxLines(2);
                row.setEllipsize(TextUtils.TruncateAt.END);
                return row;
            }
        };
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.choose_target)
                .setSingleChoiceItems(adapter, selected, (window, position) -> {
                    ActivityInfo activity = apps.get(position).activityInfo;
                    settings.setTarget(new ComponentName(activity.packageName, activity.name));
                    window.dismiss();
                    refresh();
                })
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getListView().requestFocus();
        if (selected >= 0) {
            dialog.getListView().setSelection(selected);
        }
    }

    private void collectApps(String category, Map<String, ResolveInfo> byPackage) {
        Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(category);
        for (ResolveInfo result : getPackageManager().queryIntentActivities(intent, 0)) {
            ActivityInfo activity = result.activityInfo;
            if (activity.exported && activity.enabled && !getPackageName().equals(activity.packageName)) {
                byPackage.putIfAbsent(activity.packageName, result);
            }
        }
    }

    private TextView addText(LinearLayout page, int text, float size, int color, int topMargin) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        view.setTextColor(color);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(topMargin);
        page.addView(view, params);
        return view;
    }

    private Button addButton(LinearLayout page, int text, int topMargin) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        button.setPadding(dp(20), dp(10), dp(20), dp(10));
        button.setFocusable(true);
        button.setMinHeight(dp(48));
        button.setBackgroundTintList(null);
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_focused}, buttonShape(ACCENT));
        background.addState(new int[]{android.R.attr.state_pressed}, buttonShape(ACCENT));
        background.addState(new int[]{}, buttonShape(BUTTON_FILL));
        button.setBackground(background);
        button.setTextColor(new ColorStateList(
                new int[][]{{android.R.attr.state_focused}, {android.R.attr.state_pressed}, {}},
                new int[]{Color.BLACK, Color.BLACK, TEXT_PRIMARY}));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(480), ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(topMargin);
        page.addView(button, params);
        return button;
    }

    private GradientDrawable buttonShape(int fill) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(8));
        return drawable;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
