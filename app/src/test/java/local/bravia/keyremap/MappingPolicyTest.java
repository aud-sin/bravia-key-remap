package local.bravia.keyremap;

import org.junit.Test;

import static local.bravia.keyremap.MappingPolicy.Status.*;
import static org.junit.Assert.assertEquals;

public class MappingPolicyTest {
    @Test
    public void mappingIsActiveOnlyWithAllRequirementsMet() {
        for (boolean enabled : new boolean[]{false, true}) {
            for (boolean authorized : new boolean[]{false, true}) {
                for (boolean connected : new boolean[]{false, true}) {
                    for (boolean available : new boolean[]{false, true}) {
                        MappingPolicy.Status state = MappingPolicy.status(enabled, authorized, connected, available);
                        assertEquals(enabled && authorized && connected && available, state == ACTIVE);
                    }
                }
            }
        }
    }

    @Test
    public void statusesDescribeTheReasonMappingIsInactive() {
        assertEquals(PAUSED, MappingPolicy.status(false, false, false, false));
        assertEquals(AWAITING_AUTHORIZATION, MappingPolicy.status(true, false, false, true));
        assertEquals(CONNECTING, MappingPolicy.status(true, true, false, true));
        assertEquals(TARGET_UNAVAILABLE, MappingPolicy.status(true, true, true, false));
    }

    @Test
    public void languageUsesSupportedPersistedValuesAndDefaultsToSystem() {
        assertEquals("zh", MappingPolicy.language("zh"));
        assertEquals("en", MappingPolicy.language("en"));
        assertEquals("system", MappingPolicy.language("system"));
        assertEquals("system", MappingPolicy.language(null));
        assertEquals("system", MappingPolicy.language("invalid"));
    }

    @Test
    public void systemLanguageUsesChineseOrEnglishAndExplicitChoiceTakesPriority() {
        assertEquals("zh", MappingPolicy.displayLanguage("system", "zh"));
        assertEquals("en", MappingPolicy.displayLanguage("system", "en"));
        assertEquals("en", MappingPolicy.displayLanguage("system", "fr"));
        assertEquals("zh", MappingPolicy.displayLanguage("zh", "en"));
        assertEquals("en", MappingPolicy.displayLanguage("en", "zh"));
    }
}
