package local.bravia.keyremap;

import android.content.pm.PackageManager;

import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AppCatalogTest {
    @Test
    public void launcherDiscoveryKeepsTheFirstEntryAndExcludesOwnPackage() {
        Map<String, String> collected = new LinkedHashMap<>();
        assertTrue(AppCatalog.eligiblePackage("tv.app", "own.app", collected));
        collected.put("tv.app", "LeanbackActivity");
        assertFalse(AppCatalog.eligiblePackage("tv.app", "own.app", collected));
        assertTrue(AppCatalog.eligiblePackage("phone.app", "own.app", collected));
        assertFalse(AppCatalog.eligiblePackage("own.app", "own.app", collected));
    }

    @Test
    public void explicitEnabledStateOverridesManifestDefault() {
        assertTrue(AppCatalog.enabled(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, true));
        assertFalse(AppCatalog.enabled(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, false));
        assertTrue(AppCatalog.enabled(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, false));
        assertFalse(AppCatalog.enabled(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, true));
        assertFalse(AppCatalog.enabled(PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER, true));
        assertFalse(AppCatalog.enabled(PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED, true));
    }
}
