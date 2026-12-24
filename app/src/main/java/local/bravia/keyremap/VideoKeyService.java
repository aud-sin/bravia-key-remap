package local.bravia.keyremap;

import android.accessibilityservice.AccessibilityService;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.SystemClock;
import android.util.Log;
import android.util.SparseBooleanArray;
import android.util.SparseIntArray;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

public final class VideoKeyService extends AccessibilityService {
    private static final String TAG = "BraviaVideoKey";
    private static final int VIDEO_KEY_CODE = 203;
    private static final int VIDEO_SCAN_CODE = 595;
    // Sony BRAVIA VH2 physical Display key: KEY_INFO (Linux 358), Android 165.
    private static final int DISPLAY_KEY_CODE = 165;
    private static final int DISPLAY_SCAN_CODE = 358;
    private static final String OVERLAY_PERMISSION = "com.atvdiagnostics.r03.permission.CONTROL_OVERLAY";
    private static final String OVERLAY_ACTION = "com.atvdiagnostics.r03.action.TOGGLE_OVERLAY";
    private static final String PREPARE_ACTION = "com.atvdiagnostics.r03.action.PREPARE_OVERLAY";
    private static final ComponentName OVERLAY_SERVICE = new ComponentName(
            "com.atvdiagnostics.r03", "com.atvdiagnostics.OverlayService");
    private static final long QUIET_INTERVAL_MS = 800;

    // Remember the decision for each held key so its DOWN and UP are handled together.
    private final SparseBooleanArray heldKeys = new SparseBooleanArray();
    // 0: pass through, 1: short-press candidate, 2: consumed long/repeated press.
    private final SparseIntArray heldDisplayKeys = new SparseIntArray();
    private MappingSettings settings;
    private String activePackage;
    private long lastConsumedEventTime = -QUIET_INTERVAL_MS;

    @Override
    protected void onServiceConnected() {
        settings = new MappingSettings(this);
        heldKeys.clear();
        heldDisplayKeys.clear();
        activePackage = null;
        lastConsumedEventTime = -QUIET_INTERVAL_MS;
        Log.i(TAG, "Key filter connected");
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == DISPLAY_KEY_CODE) {
            return handleDisplayKey(event);
        }
        if (event.getKeyCode() != VIDEO_KEY_CODE) {
            return false;
        }
        boolean remoteVideoKey = event.getScanCode() == VIDEO_SCAN_CODE
                && !event.isFromSource(InputDevice.SOURCE_GAMEPAD)
                && !event.isFromSource(InputDevice.SOURCE_JOYSTICK);
        Log.d(TAG, "Video key action=" + event.getAction()
                + " scan=" + event.getScanCode()
                + " source=0x" + Integer.toHexString(event.getSource())
                + " device=" + event.getDeviceId()
                + " repeat=" + event.getRepeatCount()
                + " remote=" + remoteVideoKey);
        if (!remoteVideoKey || settings == null) {
            return false;
        }

        int deviceId = event.getDeviceId();
        int heldIndex = heldKeys.indexOfKey(deviceId);
        boolean consume = heldIndex < 0 ? settings.isEnabled() : heldKeys.valueAt(heldIndex);
        long now = SystemClock.uptimeMillis();
        boolean quiet = now - lastConsumedEventTime >= QUIET_INTERVAL_MS;
        if (consume) {
            lastConsumedEventTime = now;
        }

        if (event.getAction() == KeyEvent.ACTION_UP) {
            heldKeys.delete(deviceId);
            return consume;
        }
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return consume;
        }

        if (heldIndex >= 0) {
            return consume;
        }
        heldKeys.put(deviceId, consume);
        if (consume && event.getRepeatCount() == 0 && !event.isCanceled()) {
            if (quiet) {
                launchTarget();
            } else {
                Log.d(TAG, "Rapid Video key press suppressed");
            }
        }
        return consume;
    }

    private boolean handleDisplayKey(KeyEvent event) {
        Log.d(TAG, "Display key code=" + event.getKeyCode() + " scan=" + event.getScanCode()
                + " action=" + event.getAction() + " repeat=" + event.getRepeatCount());
        if (event.getScanCode() != DISPLAY_SCAN_CODE || settings == null
                || event.isFromSource(InputDevice.SOURCE_GAMEPAD)
                || event.isFromSource(InputDevice.SOURCE_JOYSTICK)) return false;

        int device = event.getDeviceId();
        int held = heldDisplayKeys.get(device);
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (event.getRepeatCount() == 0 && heldDisplayKeys.indexOfKey(device) < 0) {
                held = settings.isEnabled() && diagnosticsAvailable() && appleTvIsActive() ? 1 : 0;
                heldDisplayKeys.put(device, held);
            } else if (event.getRepeatCount() > 0 && held == 1) {
                held = 2;
                heldDisplayKeys.put(device, held);
            }
            return held != 0;
        }
        if (event.getAction() == KeyEvent.ACTION_UP) {
            heldDisplayKeys.delete(device);
            if (held == 1 && !event.isCanceled()
                    && event.getEventTime() - event.getDownTime() < ViewConfiguration.getLongPressTimeout()
                    && appleTvIsActive()) {
                try {
                    startForegroundService(new Intent(OVERLAY_ACTION).setComponent(OVERLAY_SERVICE));
                    Log.i(TAG, "Toggled ATV Diagnostics HUD");
                } catch (IllegalStateException | SecurityException exception) {
                    Log.w(TAG, "Cannot toggle ATV Diagnostics HUD", exception);
                }
            }
        }
        return held != 0;
    }

    private boolean diagnosticsAvailable() {
        return checkSelfPermission(OVERLAY_PERMISSION) == PackageManager.PERMISSION_GRANTED
                && getPackageManager().resolveService(new Intent(OVERLAY_ACTION).setComponent(OVERLAY_SERVICE), 0) != null;
    }

    private boolean appleTvIsActive() {
        return MappingSettings.DEFAULT_TARGET.getPackageName().equals(activePackage);
    }

    private void launchTarget() {
        ComponentName target = settings.getTarget();
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .setComponent(target)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            startActivity(intent);
            Log.i(TAG, "Launched " + target.flattenToShortString());
        } catch (ActivityNotFoundException | SecurityException exception) {
            Log.w(TAG, "Target unavailable: " + target.flattenToShortString());
            Toast.makeText(this, R.string.cannot_launch, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                || event.getPackageName() == null || event.getClassName() == null) return;
        String next = event.getPackageName().toString();
        if (next.equals(activePackage)) return;
        // Non-focusable HUDs, volume panels and other transient windows also emit
        // WINDOW_STATE_CHANGED. Only a full-screen window or an Activity switches apps.
        if (!event.isFullScreen()) {
            try {
                getPackageManager().getActivityInfo(new ComponentName(next, event.getClassName().toString()), 0);
            } catch (PackageManager.NameNotFoundException exception) {
                return;
            }
        }
        activePackage = next;
        Log.d(TAG, "Active window package=" + activePackage + " class=" + event.getClassName());
        if (settings != null && settings.isEnabled() && appleTvIsActive() && diagnosticsAvailable()) {
            try {
                startForegroundService(new Intent(PREPARE_ACTION).setComponent(OVERLAY_SERVICE));
            } catch (IllegalStateException | SecurityException exception) {
                Log.w(TAG, "Cannot prepare ATV Diagnostics collection", exception);
            }
        }
    }

    @Override
    public void onInterrupt() {
    }
}
