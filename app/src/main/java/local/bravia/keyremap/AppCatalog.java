package local.bravia.keyremap;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;

import java.text.Collator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class AppCatalog {
    static final class App {
        final ComponentName component;
        final String label;
        final Drawable icon;
        final boolean available;

        App(ComponentName component, String label, Drawable icon, boolean available) {
            this.component = component;
            this.label = label;
            this.icon = icon;
            this.available = available;
        }
    }

    private final Context context;
    private final PackageManager manager;

    AppCatalog(Context context) {
        this.context = context;
        manager = context.getPackageManager();
    }

    App find(ComponentName component) {
        try {
            ActivityInfo activity = manager.getActivityInfo(component, PackageManager.MATCH_DISABLED_COMPONENTS);
            return new App(component, safeLabel(activity.loadLabel(manager), activity.packageName),
                    activity.loadIcon(manager), canLaunch(activity));
        } catch (PackageManager.NameNotFoundException | IllegalArgumentException | SecurityException exception) {
            return null;
        }
    }

    boolean available(ComponentName component) {
        try {
            return canLaunch(manager.getActivityInfo(component, 0));
        } catch (PackageManager.NameNotFoundException | IllegalArgumentException | SecurityException exception) {
            return false;
        }
    }

    List<App> list() {
        Map<String, App> byPackage = new LinkedHashMap<>();
        collect(Intent.CATEGORY_LEANBACK_LAUNCHER, byPackage);
        collect(Intent.CATEGORY_LAUNCHER, byPackage);
        List<App> apps = new ArrayList<>(byPackage.values());
        Collator collator = Collator.getInstance(context.getResources().getConfiguration().getLocales().get(0));
        apps.sort((left, right) -> {
            int result = collator.compare(left.label, right.label);
            return result != 0 ? result : left.component.getPackageName().compareTo(right.component.getPackageName());
        });
        return apps;
    }

    private void collect(String category, Map<String, App> byPackage) {
        Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(category);
        for (ResolveInfo result : manager.queryIntentActivities(intent, 0)) {
            ActivityInfo activity = result.activityInfo;
            if (activity == null || !eligiblePackage(activity.packageName, context.getPackageName(), byPackage)) continue;
            try {
                if (!canLaunch(activity)) continue;
                ComponentName component = new ComponentName(activity.packageName, activity.name);
                byPackage.put(activity.packageName, new App(component,
                        safeLabel(result.loadLabel(manager), activity.packageName), result.loadIcon(manager), true));
            } catch (IllegalArgumentException | SecurityException exception) {
                // The package may have changed since the query.
            }
        }
    }

    static boolean eligiblePackage(String packageName, String ownPackage, Map<String, ?> collected) {
        return !ownPackage.equals(packageName) && !collected.containsKey(packageName);
    }

    private boolean canLaunch(ActivityInfo activity) {
        if (!activity.exported || (activity.applicationInfo.flags & ApplicationInfo.FLAG_SUSPENDED) != 0
                || (activity.permission != null && context.checkSelfPermission(activity.permission)
                != PackageManager.PERMISSION_GRANTED)) return false;
        int appState = manager.getApplicationEnabledSetting(activity.packageName);
        int componentState = manager.getComponentEnabledSetting(new ComponentName(activity.packageName, activity.name));
        return enabled(appState, activity.applicationInfo.enabled) && enabled(componentState, activity.enabled);
    }

    static boolean enabled(int state, boolean manifestEnabled) {
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                || (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && manifestEnabled);
    }

    private String safeLabel(CharSequence label, String packageName) {
        return label == null || label.toString().trim().isEmpty() || packageName.contentEquals(label)
                ? context.getString(R.string.unknown_app) : label.toString();
    }
}
