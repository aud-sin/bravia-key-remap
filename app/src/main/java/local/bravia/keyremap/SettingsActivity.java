package local.bravia.keyremap;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

import static local.bravia.keyremap.GlassUi.AMBER;
import static local.bravia.keyremap.GlassUi.FAINT;
import static local.bravia.keyremap.GlassUi.INK;
import static local.bravia.keyremap.GlassUi.MINT;
import static local.bravia.keyremap.GlassUi.MUTED;

public final class SettingsActivity extends Activity {
    private static final int PAGE_SIZE = 10;
    private static final int START = Gravity.START | Gravity.CENTER_VERTICAL;
    private static final int CENTER = Gravity.CENTER;

    private MappingSettings settings;
    private AppCatalog catalog;
    private FrameLayout root;
    private FrameLayout screen;
    private GlassUi ui;
    private Dialog dialog;
    private FrameLayout toast;
    private Button chooseButton;
    private Button resetButton;
    private FrameLayout languageButton;
    private FrameLayout mappingButton;
    private TextView serviceDot;
    private TextView serviceStatus;
    private TextView serviceNote;
    private TextView mappingStatus;
    private TextView mappingHint;
    private GlassUi.SwitchMark switchMark;
    private TextView bindingStatus;
    private TextView targetName;
    private TextView targetDetail;
    private ImageView targetIcon;
    private boolean picker;
    private int page;
    private boolean languageChanged;
    private boolean observing;
    private List<AppCatalog.App> apps = new ArrayList<>();

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateVisibleState();
        }
    };

    private final ContentObserver serviceObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override
        public void onChange(boolean selfChange) {
            refreshIfHome();
        }
    };

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocalizedContext.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        settings = new MappingSettings(this);
        catalog = new AppCatalog(this);
        if (savedInstanceState != null) {
            picker = savedInstanceState.getBoolean("picker");
            page = savedInstanceState.getInt("page");
            languageChanged = savedInstanceState.getBoolean("languageChanged");
        }
        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF08090B);
        root.setClipChildren(false);
        root.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            int height = bottom - top;
            if (width <= 0 || height <= 0 || (screen != null
                    && width == oldRight - oldLeft && height == oldBottom - oldTop)) return;
            rebuild(width, height);
        });
        setContentView(root);
        hideSystemBars();
    }

    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @Override
    protected void onResume() {
        super.onResume();
        VideoKeyService.setConnectionListener(this::refreshIfHome);
        VideoKeyService.setLaunchFailureListener(this::showLaunchFailure);
        getContentResolver().registerContentObserver(
                Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
                false, serviceObserver);
        getContentResolver().registerContentObserver(
                Settings.Secure.getUriFor(Settings.Secure.ACCESSIBILITY_ENABLED),
                false, serviceObserver);
        IntentFilter packages = new IntentFilter();
        packages.addAction(Intent.ACTION_PACKAGE_ADDED);
        packages.addAction(Intent.ACTION_PACKAGE_REMOVED);
        packages.addAction(Intent.ACTION_PACKAGE_CHANGED);
        packages.addAction(Intent.ACTION_PACKAGE_REPLACED);
        packages.addDataScheme("package");
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(packageReceiver, packages, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(packageReceiver, packages);
        }
        observing = true;
        updateVisibleState();
    }

    @Override
    protected void onPause() {
        if (observing) {
            VideoKeyService.setConnectionListener(null);
            VideoKeyService.setLaunchFailureListener(null);
            getContentResolver().unregisterContentObserver(serviceObserver);
            unregisterReceiver(packageReceiver);
            observing = false;
        }
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("picker", picker);
        state.putInt("page", page);
        state.putBoolean("languageChanged", languageChanged);
    }

    private void rebuild(int width, int height) {
        ui = new GlassUi(this, Math.min(width / 1920f, height / 1080f));
        root.removeAllViews();
        screen = ui.frame();
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(ui.px(1920), ui.px(1080), Gravity.CENTER);
        root.addView(screen, params);
        if (picker) {
            apps = catalog.list();
            renderPicker(null);
            if (languageChanged) languageButton.requestFocus();
        } else {
            showHome(languageChanged);
        }
        if (languageChanged) {
            languageChanged = false;
            notifyUser(getString(R.string.language_changed), false);
        }
    }

    private void baseScreen() {
        screen.removeAllViews();
        toast = null;
        ui.place(screen, new GlassUi.Backdrop(this), 0, 0, 1920, 1080);
        ui.glyph(screen, GlassUi.Glyph.REMOTE, 94, 66, 64, true);
        ui.label(screen, getString(R.string.app_name), 36, INK, true,
                START, 1, 180, 64, 1050, 68);

        languageButton = ui.frame();
        languageButton.setTag("language");
        ui.focusable(languageButton, 32, false, false, this::showLanguage);
        ui.glyph(languageButton, GlassUi.Glyph.GLOBE, 10, 0, 64, false);
        ui.label(languageButton, getString(languageLabel()), 24, INK, false,
                CENTER, 1, 66, 0, 208, 64);
        ui.label(languageButton, "⌄", 29, INK, false, CENTER, 1, 274, 0, 44, 55);
        languageButton.setContentDescription(getString(R.string.language_title) + ", " + getString(languageLabel()));
        ui.place(screen, languageButton, 1498, 66, 328, 64);
    }

    private int languageLabel() {
        switch (settings.getLanguage()) {
            case "zh": return R.string.language_zh;
            case "en": return R.string.language_en;
            default: return R.string.language_system;
        }
    }

    private void showHome(boolean focusLanguage) {
        picker = false;
        baseScreen();
        ui.label(screen, getString(R.string.page_title), 46, INK, true, START, 1, 94, 178, 1732, 64);

        FrameLayout service = ui.panel(screen, 94, 268, 784, 334);
        cardHeading(service, GlassUi.Glyph.ACCESS, R.string.access_title, R.string.access_desc);
        serviceDot = ui.label(service, "●", 22, MINT, false, CENTER, 1, 40, 152, 24, 46);
        serviceStatus = ui.label(service, "", 26, MUTED, true, START, 1, 76, 152, 350, 46);
        serviceNote = ui.label(service, "", 22, AMBER, false, Gravity.END | Gravity.CENTER_VERTICAL,
                2, 422, 150, 322, 50);
        Button serviceButton = ui.button(service, getString(R.string.service_settings) + "   ›", false,
                40, 219, 704, 78, this::openAccessibilitySettings);

        FrameLayout mapping = ui.panel(screen, 94, 628, 784, 334);
        cardHeading(mapping, GlassUi.Glyph.REMOTE, R.string.mapping_title, R.string.mapping_desc);
        mappingButton = ui.frame();
        ui.focusable(mappingButton, 23, false, false, this::toggleMapping);
        ui.label(mappingButton, getString(R.string.mapping_toggle), 29, INK, true, START, 1,
                20, 12, 548, 39);
        mappingStatus = ui.label(mappingButton, "", 21, MUTED, false, START, 1, 20, 52, 548, 30);
        switchMark = new GlassUi.SwitchMark(this);
        ui.place(mappingButton, switchMark, 606, 25, 78, 44);
        mappingButton.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName("android.widget.Switch");
                info.setCheckable(true);
                info.setChecked(settings.isEnabled());
            }
        });
        ui.place(mapping, mappingButton, 40, 140, 704, 96);
        mappingHint = ui.label(mapping, "", 22, MUTED, false, START, 2, 40, 252, 704, 60);

        FrameLayout binding = ui.panel(screen, 906, 268, 920, 694);
        ui.label(binding, getString(R.string.bound_title), 29, INK, true, START, 1, 44, 31, 360, 50);
        bindingStatus = ui.label(binding, "", 24, MUTED, false, Gravity.END | Gravity.CENTER_VERTICAL,
                1, 450, 31, 426, 50);

        targetIcon = appIcon(binding, 380, 144, 160);
        targetName = ui.label(binding, "", 49, INK, true, CENTER, 2, 44, 324, 832, 99);
        targetDetail = ui.label(binding, "", 23, AMBER, false, CENTER, 2, 44, 421, 832, 56);
        chooseButton = ui.button(binding, getString(R.string.choose_target) + "   ›", true,
                44, 484, 832, 78, () -> openPicker());
        resetButton = ui.button(binding, getString(R.string.reset_target), false,
                44, 578, 832, 78, this::showReset);

        ui.label(screen, "●", 15, FAINT, false, CENTER, 1, 94, 988, 20, 34);
        ui.label(screen, getString(R.string.privacy), 21, FAINT, false, START, 1, 122, 988, 900, 34);
        ui.label(screen, getString(R.string.compatibility), 21, FAINT, false,
                Gravity.END | Gravity.CENTER_VERTICAL, 1, 1022, 988, 804, 34);

        refreshHome();
        if (focusLanguage) languageButton.requestFocus();
        else if (!isAuthorized()) serviceButton.requestFocus();
        else chooseButton.requestFocus();
    }

    private void cardHeading(FrameLayout card, GlassUi.Glyph glyph, int title, int description) {
        ui.glyph(card, glyph, 40, 35, 68, true);
        ui.label(card, getString(title), 34, INK, true, START, 1, 130, 29, 614, 49);
        ui.label(card, getString(description), 23, MUTED, false, START, 2, 130, 78, 614, 47);
    }

    private ImageView appIcon(FrameLayout parent, int x, int y, int size) {
        ImageView icon = new ImageView(this);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setBackground(ui.shape(size == 160 ? 35 : 23, 0xFF444851, 0xFF272A31, 0x28FFFFFF, 1));
        icon.setClipToOutline(true);
        int padding = ui.px(size == 160 ? 12 : 7);
        icon.setPadding(padding, padding, padding, padding);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        ui.place(parent, icon, x, y, size, size);
        return icon;
    }

    private void setAppIcon(ImageView image, AppCatalog.App app) {
        image.setImageDrawable(app == null || app.icon == null
                ? getPackageManager().getDefaultActivityIcon() : app.icon);
        image.setAlpha(app == null ? .5f : 1f);
    }

    private boolean isAuthorized() {
        AccessibilityManager manager = getSystemService(AccessibilityManager.class);
        if (manager == null || !manager.isEnabled()) return false;
        ComponentName own = new ComponentName(this, VideoKeyService.class);
        for (AccessibilityServiceInfo info : manager.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (own.equals(ComponentName.unflattenFromString(info.getId()))) return true;
        }
        return false;
    }

    private MappingPolicy.Status refreshHome() {
        boolean authorized = isAuthorized();
        boolean connected = VideoKeyService.isConnected();
        boolean enabled = settings.isEnabled();
        ComponentName target = settings.getTarget();
        AppCatalog.App app = catalog.find(target);
        boolean available = app != null && app.available;
        boolean defaultTarget = MappingSettings.DEFAULT_TARGET.equals(target);

        serviceDot.setTextColor(authorized ? MINT : AMBER);
        serviceStatus.setTextColor(authorized ? 0xFFC9E9D5 : AMBER);
        serviceStatus.setText(authorized ? R.string.service_enabled : R.string.service_disabled);
        serviceNote.setText(authorized ? (connected ? "" : getString(R.string.service_connecting))
                : getString(R.string.service_needed));

        MappingPolicy.Status status = MappingPolicy.status(enabled, authorized, connected, available);
        switch (status) {
            case PAUSED:
                setMappingStatus(R.string.mapping_paused, R.string.paused_hint, MUTED);
                break;
            case AWAITING_AUTHORIZATION:
                setMappingStatus(R.string.mapping_pending, R.string.pending_hint, AMBER);
                break;
            case CONNECTING:
                setMappingStatus(R.string.service_connecting, R.string.connecting_hint, AMBER);
                break;
            case TARGET_UNAVAILABLE:
                setMappingStatus(R.string.target_unavailable, R.string.target_missing_hint, AMBER);
                break;
            case ACTIVE:
                setMappingStatus(R.string.mapping_active, R.string.active_hint, MINT);
                break;
        }
        switchMark.setChecked(enabled);
        mappingButton.setContentDescription(getString(R.string.mapping_toggle) + ", " + mappingStatus.getText());

        bindingStatus.setTextColor(available ? MUTED : AMBER);
        int bindingLabel = available ? (defaultTarget ? R.string.default_binding : R.string.custom_binding)
                : R.string.binding_unavailable;
        bindingStatus.setText(markedLabel("●", getString(bindingLabel), available ? FAINT : AMBER));
        boolean known = app != null && !app.label.equals(getString(R.string.unknown_app));
        if (known) {
            settings.rememberTargetLabel(app.label);
        }
        String remembered = settings.getTargetLabel();
        targetName.setText(known ? app.label : defaultTarget ? getString(R.string.apple_tv)
                : remembered != null ? remembered : getString(R.string.unknown_app));
        targetDetail.setText(available ? "" : getString(R.string.unavailable_target));
        setAppIcon(targetIcon, app);
        targetIcon.setAlpha(available ? 1f : .5f);
        if (resetButton.hasFocus() && defaultTarget) chooseButton.requestFocus();
        resetButton.setEnabled(!defaultTarget);
        resetButton.setAlpha(defaultTarget ? .38f : 1f);
        return status;
    }

    private void setMappingStatus(int status, int hint, int color) {
        mappingStatus.setText(status);
        mappingStatus.setTextColor(color);
        mappingHint.setText(hint);
    }

    private void updateVisibleState() {
        if (screen == null) return;
        if (picker) {
            View focused = screen.findFocus();
            Object tag = focused == null ? null : focused.getTag();
            ComponentName component = tag instanceof ComponentName ? (ComponentName) tag : null;
            apps = catalog.list();
            if (component != null) locatePage(component);
            renderPicker(component);
            if (tag instanceof String) {
                View replacement = screen.findViewWithTag(tag);
                if (replacement != null && replacement.isEnabled()) replacement.requestFocus();
            }
        } else {
            refreshHome();
        }
    }

    private void refreshIfHome() {
        if (screen != null && !picker) refreshHome();
    }

    private void showLaunchFailure() {
        if (screen == null || (dialog != null && dialog.isShowing())) {
            Toast.makeText(this, R.string.cannot_launch, Toast.LENGTH_SHORT).show();
            return;
        }
        refreshIfHome();
        notifyUser(getString(R.string.cannot_launch), true);
    }

    private void openAccessibilitySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (ActivityNotFoundException | SecurityException exception) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (ActivityNotFoundException | SecurityException unavailable) {
                showMessage(R.string.settings_error_title, R.string.settings_error_desc);
            }
        }
    }

    private void toggleMapping() {
        settings.setEnabled(!settings.isEnabled());
        MappingPolicy.Status status = refreshHome();
        int message;
        switch (status) {
            case PAUSED: message = R.string.mapping_off; break;
            case AWAITING_AUTHORIZATION: message = R.string.mapping_saved_pending; break;
            case CONNECTING: message = R.string.mapping_saved_connecting; break;
            case TARGET_UNAVAILABLE: message = R.string.mapping_saved_unavailable; break;
            default: message = R.string.mapping_on; break;
        }
        notifyUser(getString(message), status != MappingPolicy.Status.ACTIVE && status != MappingPolicy.Status.PAUSED);
    }

    private void openPicker() {
        apps = catalog.list();
        picker = true;
        page = 0;
        ComponentName target = settings.getTarget();
        locatePage(target);
        renderPicker(target);
    }

    private void locatePage(ComponentName target) {
        for (int index = 0; index < apps.size(); index++) {
            if (samePackage(apps.get(index).component, target)) {
                page = index / PAGE_SIZE;
                return;
            }
        }
    }

    private static boolean samePackage(ComponentName left, ComponentName right) {
        return left.getPackageName().equals(right.getPackageName());
    }

    private void returnFromPicker() {
        showHome(false);
        chooseButton.requestFocus();
    }

    private void renderPicker(ComponentName preferredFocus) {
        baseScreen();
        Button back = ui.button(screen, "‹", false, 94, 180, 65, 65, this::returnFromPicker);
        back.setTag("picker-back");
        back.setContentDescription(getString(R.string.back));
        ui.label(screen, getString(R.string.picker_title), 46, INK, true, START, 1, 181, 180, 1450, 65);
        ui.label(screen, getString(R.string.picker_desc), 24, MUTED, false, START, 1, 181, 265, 1645, 45);

        if (apps.isEmpty()) {
            ui.glyph(screen, GlassUi.Glyph.REMOTE, 910, 401, 100, true);
            ui.label(screen, getString(R.string.no_apps), 38, INK, true, CENTER, 1, 360, 517, 1200, 60);
            ui.label(screen, getString(R.string.no_apps_desc), 26, MUTED, false, CENTER, 2, 360, 585, 1200, 75);
            ui.button(screen, getString(R.string.back), false, 825, 683, 270, 78, this::returnFromPicker)
                    .requestFocus();
            return;
        }

        int pages = (apps.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        page = Math.max(0, Math.min(page, pages - 1));
        int end = Math.min(apps.size(), (page + 1) * PAGE_SIZE);
        View first = null;
        View preferred = null;
        ComponentName target = settings.getTarget();
        for (int index = page * PAGE_SIZE; index < end; index++) {
            AppCatalog.App app = apps.get(index);
            int slot = index % PAGE_SIZE;
            FrameLayout tile = ui.frame();
            boolean selected = samePackage(app.component, target);
            ui.focusable(tile, 29, false, true, () -> bind(app));
            tile.setTag(app.component);
            tile.setContentDescription(app.label + (selected ? ", " + getString(R.string.current_binding) : ""));
            ImageView icon = appIcon(tile, 114, 43, 98);
            setAppIcon(icon, app);
            ui.label(tile, app.label, 26, INK, true, CENTER, 2, 14, 155, 298, 70);
            if (selected) {
                TextView check = ui.label(tile, "✓", 21, 0xFFBCE7CB, true, CENTER, 1, 278, 17, 31, 31);
                check.setBackground(ui.shape(18, 0xFF2B4939, 0xFF2B4939, 0x8083D8A8, 1));
                check.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            }
            ui.place(screen, tile, 94 + (slot % 5) * 351, 334 + (slot / 5) * 283, 326, 260);
            if (first == null) first = tile;
            if (preferredFocus != null && samePackage(app.component, preferredFocus)) preferred = tile;
        }
        ui.label(screen, getResources().getQuantityString(R.plurals.app_count, apps.size(), apps.size()),
                22, MUTED, false, START, 1, 94, 925, 520, 62);
        Button previous = ui.button(screen, "‹", false, 792, 925, 72, 59, () -> changePage(-1));
        previous.setTag("previous-page");
        previous.setContentDescription(getString(R.string.previous_page));
        previous.setEnabled(page > 0);
        previous.setAlpha(page > 0 ? 1f : .38f);
        ui.label(screen, (page + 1) + " / " + pages, 24, MUTED, false, CENTER, 1, 886, 925, 148, 59);
        Button next = ui.button(screen, "›", false, 1056, 925, 72, 59, () -> changePage(1));
        next.setTag("next-page");
        next.setContentDescription(getString(R.string.next_page));
        next.setEnabled(page + 1 < pages);
        next.setAlpha(page + 1 < pages ? 1f : .38f);
        ui.label(screen, markedLabel("✓", getString(R.string.current_binding), MINT), 22, MUTED, false,
                Gravity.END | Gravity.CENTER_VERTICAL, 1, 1350, 925, 476, 59);

        if (preferred != null) preferred.requestFocus();
        else if (first != null) first.requestFocus();
    }

    private void changePage(int delta) {
        page += delta;
        renderPicker(null);
    }

    private void bind(AppCatalog.App app) {
        if (!catalog.available(app.component)) {
            apps = catalog.list();
            renderPicker(null);
            notifyUser(getString(R.string.cannot_launch), true);
            return;
        }
        settings.setTarget(app.component, app.label);
        returnFromPicker();
        notifyUser(getString(R.string.binding_saved, app.label), false);
    }

    @Override
    public void onBackPressed() {
        if (picker) returnFromPicker();
        else super.onBackPressed();
    }

    private FrameLayout openDialog(int title, int description, boolean glyph, int height) {
        View previous = screen.findFocus();
        Dialog window = new Dialog(this) {
            @Override
            public boolean dispatchKeyEvent(KeyEvent event) {
                return navigate(this.getWindow().getDecorView(), event) || super.dispatchKeyEvent(event);
            }
        };
        dialog = window;
        window.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout content = ui.frame();
        content.setBackground(ui.shape(39, 0xFF3D3E45, 0xFF1E1F25, 0x3DF2F2F9, 1));
        int y = 43;
        if (glyph) {
            ui.glyph(content, GlassUi.Glyph.REMOTE, 43, y, 68, true);
            y += 91;
        }
        ui.label(content, getString(title), 38, INK, true, START, 2, 43, y, 704, 60);
        ui.label(content, getString(description), 26, MUTED, false, START, 3, 43, y + 69, 704, glyph ? 119 : 55);
        window.setContentView(content);
        window.setCanceledOnTouchOutside(true);
        window.setOnDismissListener(dismissed -> {
            dialog = null;
            if (previous != null && previous.isAttachedToWindow() && previous.isEnabled()) previous.requestFocus();
        });
        window.show();
        Window dialogWindow = window.getWindow();
        if (dialogWindow != null) {
            dialogWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            dialogWindow.setDimAmount(.68f);
            dialogWindow.setLayout(ui.px(790), ui.px(height));
            dialogWindow.getDecorView().setSystemUiVisibility(getWindow().getDecorView().getSystemUiVisibility());
        }
        return content;
    }

    private void showMessage(int title, int description) {
        FrameLayout content = openDialog(title, description, true, 450);
        ui.button(content, getString(R.string.ok), true, 43, 334, 704, 78, () -> dialog.dismiss()).requestFocus();
    }

    private void showReset() {
        boolean available = catalog.available(MappingSettings.DEFAULT_TARGET);
        FrameLayout content = openDialog(R.string.reset_title,
                available ? R.string.reset_desc : R.string.reset_missing_desc, true, 450);
        ui.button(content, getString(R.string.cancel), false, 43, 334, 344, 78, () -> dialog.dismiss())
                .requestFocus();
        ui.button(content, getString(R.string.restore), true, 403, 334, 344, 78, () -> {
            settings.setTarget(MappingSettings.DEFAULT_TARGET);
            dialog.dismiss();
            chooseButton.requestFocus();
            refreshHome();
            boolean present = catalog.available(MappingSettings.DEFAULT_TARGET);
            notifyUser(getString(present ? R.string.reset_done : R.string.reset_done_unavailable), !present);
        });
    }

    private void showLanguage() {
        FrameLayout content = openDialog(R.string.language_title, R.string.language_desc, false, 514);
        String[] choices = {"system", "zh", "en"};
        int[] labels = {R.string.language_system, R.string.language_zh, R.string.language_en};
        for (int index = 0; index < choices.length; index++) {
            String choice = choices[index];
            boolean selected = choice.equals(settings.getLanguage());
            FrameLayout option = ui.frame();
            ui.focusable(option, 20, false, false, () -> {
                dialog.dismiss();
                settings.setLanguage(choice);
                languageChanged = true;
                recreate();
            });
            ui.label(option, getString(labels[index]), 27, INK, false, START, 1, 22, 0, 600, 70);
            if (selected) {
                ui.label(option, "✓", 27, MINT, true, CENTER, 1, 646, 0, 40, 70);
                option.setContentDescription(getString(labels[index]) + ", ✓");
            }
            ui.place(content, option, 43, 179 + index * 78, 704, 70);
            if (selected) option.requestFocus();
        }
        ui.button(content, getString(R.string.cancel), false, 43, 398, 704, 78, () -> dialog.dismiss());
    }

    private void notifyUser(String message, boolean warning) {
        if (toast != null) screen.removeView(toast);
        FrameLayout notice = ui.frame();
        notice.setBackground(ui.shape(24, 0xFF28292F, 0xFF28292F, 0x36F2F2F9, 1));
        notice.setElevation(ui.px(24));
        notice.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        notice.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        ui.label(notice, warning ? "!" : "✓", 27, warning ? AMBER : MINT,
                true, CENTER, 1, 21, 0, 56, 76);
        TextView messageView = ui.text(message, 25, INK, false, CENTER, 2);
        int noticeWidth = Math.max(370, Math.min(1180,
                (int) Math.ceil(messageView.getPaint().measureText(message) / ui.scale) + 125));
        ui.place(notice, messageView, 84, 5, noticeWidth - 108, 66);
        ui.place(screen, notice, (1920 - noticeWidth) / 2, 969, noticeWidth, 76);
        notice.setAlpha(0);
        notice.setTranslationY(ui.px(12));
        notice.animate().alpha(1).translationY(0).setDuration(180).start();
        toast = notice;
        notice.postDelayed(() -> {
            if (toast == notice) {
                notice.animate().alpha(0).translationY(ui.px(12)).setDuration(180)
                        .withEndAction(() -> {
                            screen.removeView(notice);
                            if (toast == notice) toast = null;
                        }).start();
            }
        }, 3000);
    }

    private static CharSequence markedLabel(String mark, String label, int color) {
        SpannableString text = new SpannableString(mark + "  " + label);
        text.setSpan(new ForegroundColorSpan(color), 0, mark.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        return screen != null && navigate(screen, event) || super.dispatchKeyEvent(event);
    }

    private static boolean navigate(View container, KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
        int horizontal = 0;
        int vertical = 0;
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_LEFT: horizontal = -1; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: horizontal = 1; break;
            case KeyEvent.KEYCODE_DPAD_UP: vertical = -1; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: vertical = 1; break;
            default: return false;
        }
        List<View> candidates = container.getFocusables(View.FOCUS_FORWARD);
        View focused = container.findFocus();
        float[] origin = focused == null ? null : center(focused);
        View best = null;
        float bestScore = Float.MAX_VALUE;
        for (View candidate : candidates) {
            if (candidate == focused || !candidate.isShown() || !candidate.isEnabled() || !candidate.isClickable()) continue;
            if (origin == null) {
                best = candidate;
                break;
            }
            float[] point = center(candidate);
            float dx = point[0] - origin[0];
            float dy = point[1] - origin[1];
            float main = dx * horizontal + dy * vertical;
            if (main < 5) continue;
            float cross = Math.abs(dx * vertical - dy * horizontal);
            float score = main + cross * 3.5f + cross * cross / main * .25f;
            if (score < bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        if (best != null) best.requestFocus();
        return true;
    }

    private static float[] center(View view) {
        int[] position = new int[2];
        view.getLocationOnScreen(position);
        return new float[]{position[0] + view.getWidth() / 2f, position[1] + view.getHeight() / 2f};
    }
}
