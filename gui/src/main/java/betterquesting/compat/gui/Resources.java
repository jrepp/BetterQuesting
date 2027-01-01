package betterquesting.compat.gui;

import java.io.InputStream;
import java.util.function.Function;

/** Opens files of this mod, such as "/assets/betterquesting/bq_themes.json". Hosts may keep them elsewhere than classes. */
public final class Resources
{
    private static volatile Function<String, InputStream> source = Resources.class::getResourceAsStream;

    public static void setSource(Function<String, InputStream> newSource)
    {
        source = newSource;
    }

    /** Null if there is no such file. */
    public static InputStream open(String path)
    {
        return source.apply(path);
    }
}
