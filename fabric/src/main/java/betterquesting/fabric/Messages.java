package betterquesting.fabric;

import net.minecraft.network.chat.Component;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Messages go out as translation keys with the English text as the fallback, so that they read well without the client
 * side of the mod. The English text is the original's language files.
 */
final class Messages
{
    private static final Map<String, String> ENGLISH = new HashMap<>();

    static
    {
        for(String file : new String[]{"betterquesting.lang", "bq_standard.lang", "server.lang"})
        {
            try(InputStream in = Messages.class.getResourceAsStream("/betterquesting/lang/" + file))
            {
                if(in == null) continue;
                new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().forEach((line) -> {
                    int i = line.indexOf('=');
                    if(i > 0 && !line.startsWith("#")) ENGLISH.put(line.substring(0, i), line.substring(i + 1));
                });
            } catch(IOException e)
            {
                throw new UncheckedIOException(e);
            }
        }
    }

    /** The original English text of a key, or the key itself. */
    static String english(String key)
    {
        return ENGLISH.getOrDefault(key, key);
    }

    static Component of(String key, Object... args)
    {
        Object[] plain = new Object[args.length];
        for(int i = 0; i < args.length; i++) plain[i] = args[i] instanceof Number ? args[i].toString() : args[i];

        String english = ENGLISH.get(key);
        if(english == null) return Component.translatableWithFallback(key, key, plain);
        return Component.translatableWithFallback(key, english.replaceAll("%(\\d+\\$)?d", "%$1s"), plain);
    }
}
