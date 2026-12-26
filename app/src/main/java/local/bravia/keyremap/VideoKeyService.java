package local.bravia.keyremap;

import android.accessibilityservice.AccessibilityService;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

public final class VideoKeyService extends AccessibilityService {
    private static final String TAG = "BraviaVideoKey";
    private static boolean connected;
    private static Runnable connectionListener;
    private static Runnable launchFailureListener;

    private final VideoKeyFilter filter = new VideoKeyFilter();
    private MappingSettings settings;
    private AppCatalog catalog;

    static boolean isConnected() {
        return connected;
    }

    static void setConnectionListener(Runnable listener) {
        connectionListener = listener;
    }

    static void setLaunchFailureListener(Runnable listener) {
        launchFailureListener = listener;
    }

    private static void updateConnection(boolean value) {
        connected = value;
        if (connectionListener != null) connectionListener.run();
    }

    @Override
    protected void onServiceConnected() {
        settings = new MappingSettings(this);
        catalog = new AppCatalog(this);
        filter.reset();
        updateConnection(true);
    }

    @Override
    public boolean onUnbind(Intent intent) {
        updateConnection(false);
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        updateConnection(false);
        super.onDestroy();
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        if (settings == null || !VideoKeyFilter.matches(event.getKeyCode(), event.getScanCode(),
                event.isFromSource(InputDevice.SOURCE_GAMEPAD),
                event.isFromSource(InputDevice.SOURCE_JOYSTICK))) return false;

        VideoKeyFilter.Decision decision = filter.handle(event.getDeviceId(), event.getAction(),
                event.getRepeatCount(), event.isCanceled(), settings.isEnabled(), SystemClock.uptimeMillis());
        if (decision == VideoKeyFilter.Decision.LAUNCH) launchTarget();
        return decision != VideoKeyFilter.Decision.PASS;
    }

    private void launchTarget() {
        ComponentName target = settings.getTarget();
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .setComponent(target)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            if (!catalog.available(target)) throw new ActivityNotFoundException();
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException exception) {
            Log.w(TAG, "Target unavailable");
            if (launchFailureListener != null) {
                launchFailureListener.run();
            } else {
                Toast.makeText(LocalizedContext.wrap(this), R.string.cannot_launch, Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }
}
