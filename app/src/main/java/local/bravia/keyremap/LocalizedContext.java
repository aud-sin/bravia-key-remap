package local.bravia.keyremap;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

final class LocalizedContext {
    static Context wrap(Context context) {
        Configuration configuration = new Configuration(context.getResources().getConfiguration());
        String language = MappingPolicy.displayLanguage(new MappingSettings(context).getLanguage(),
                configuration.getLocales().get(0).getLanguage());
        Locale locale = "zh".equals(language) ? Locale.SIMPLIFIED_CHINESE : Locale.ENGLISH;
        configuration.setLocale(locale);
        return context.createConfigurationContext(configuration);
    }
}
