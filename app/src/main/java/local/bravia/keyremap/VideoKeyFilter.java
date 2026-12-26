package local.bravia.keyremap;

import java.util.HashMap;
import java.util.Map;

final class VideoKeyFilter {
    static final int VIDEO_KEY_CODE = 203;
    static final int VIDEO_SCAN_CODE = 595;
    static final long QUIET_INTERVAL_MS = 800;

    enum Decision { PASS, CONSUME, LAUNCH }

    private final Map<Integer, Boolean> heldKeys = new HashMap<>();
    private long lastConsumedEventTime = -QUIET_INTERVAL_MS;

    static boolean matches(int keyCode, int scanCode, boolean gamepad, boolean joystick) {
        return keyCode == VIDEO_KEY_CODE && scanCode == VIDEO_SCAN_CODE && !gamepad && !joystick;
    }

    void reset() {
        heldKeys.clear();
        lastConsumedEventTime = -QUIET_INTERVAL_MS;
    }

    Decision handle(int deviceId, int action, int repeatCount, boolean canceled,
                    boolean enabled, long now) {
        Boolean held = heldKeys.get(deviceId);
        boolean consume = held == null ? enabled : held;
        boolean quiet = now - lastConsumedEventTime >= QUIET_INTERVAL_MS;
        if (consume) lastConsumedEventTime = now;

        // KeyEvent ACTION_DOWN = 0, ACTION_UP = 1. Preserve the DOWN decision through UP.
        if (action == 1) heldKeys.remove(deviceId);
        if (action != 0 || held != null) return consume ? Decision.CONSUME : Decision.PASS;

        heldKeys.put(deviceId, consume);
        if (!consume) return Decision.PASS;
        if (repeatCount == 0 && !canceled && quiet) return Decision.LAUNCH;
        return Decision.CONSUME;
    }
}
