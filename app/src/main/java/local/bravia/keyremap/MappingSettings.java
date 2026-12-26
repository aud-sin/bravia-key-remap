package local.bravia.keyremap;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;

final class MappingSettings {
    static final ComponentName DEFAULT_TARGET = new ComponentName(
            "com.apple.atve.androidtv.appletv",
            "com.apple.atve.androidtv.appletv.MainActivity");

    private final SharedPreferences preferences;

    MappingSettings(Context context) {
        preferences = context.getSharedPreferences("mapping", Context.MODE_PRIVATE);
    }

    boolean isEnabled() {
        return preferences.getBoolean("enabled", true);
    }

    void setEnabled(boolean enabled) {
        preferences.edit().putBoolean("enabled", enabled).apply();
    }

    ComponentName getTarget() {
        ComponentName target = ComponentName.unflattenFromString(
                preferences.getString("target", DEFAULT_TARGET.flattenToString()));
        return target == null ? DEFAULT_TARGET : target;
    }

    void setTarget(ComponentName target) {
        setTarget(target, null);
    }

    void setTarget(ComponentName target, String label) {
        preferences.edit().putString("target", target.flattenToString())
                .putString("target_label", label).apply();
    }

    String getTargetLabel() {
        return preferences.getString("target_label", null);
    }

    void rememberTargetLabel(String label) {
        if (!label.equals(getTargetLabel())) {
            preferences.edit().putString("target_label", label).apply();
        }
    }

    String getLanguage() {
        return MappingPolicy.language(preferences.getString("language", "system"));
    }

    void setLanguage(String language) {
        preferences.edit().putString("language", MappingPolicy.language(language)).apply();
    }
}
