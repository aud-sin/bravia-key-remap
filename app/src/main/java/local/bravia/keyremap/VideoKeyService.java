package local.bravia.keyremap;

import android.accessibilityservice.AccessibilityService;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;
import android.util.SparseBooleanArray;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

public final class VideoKeyService extends AccessibilityService {
    private static final String TAG = "BraviaVideoKey";
    private static final int VIDEO_KEY_CODE = 203;
    private static final int VIDEO_SCAN_CODE = 595;
    private static final long QUIET_INTERVAL_MS = 800;

    // Remember the decision for each held key so its DOWN and UP are handled together.
    private final SparseBooleanArray heldKeys = new SparseBooleanArray();
    private MappingSettings settings;
    private long lastConsumedEventTime = -QUIET_INTERVAL_MS;

    @Override
    protected void onServiceConnected() {
        settings = new MappingSettings(this);
        heldKeys.clear();
        lastConsumedEventTime = -QUIET_INTERVAL_MS;
        Log.i(TAG, "Key filter connected");
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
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
        // No accessibility events are requested.
    }

    @Override
    public void onInterrupt() {
    }
}
