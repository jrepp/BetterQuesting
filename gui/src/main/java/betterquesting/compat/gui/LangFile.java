package betterquesting.compat.gui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.IllegalFormatException;
import java.util.Map;

/** Minecraft 1.12 .lang files, for hosts that have no language manager of their own. */
public final class LangFile
{
    private final Map<String, String> entries = new HashMap<>();

    /** The files of Better Questing and Standard Expansion for a language such as "en_US". */
    public static LangFile bundled(String language)
    {
        LangFile lang = new LangFile();
        for(String domain : new String[]{"betterquesting", "bq_standard"})
        {
            try(InputStream in = Resources.open("/assets/" + domain + "/lang/" + language + ".lang"))
            {
                if(in != null) lang.load(in);
            } catch(IOException e)
            {
                throw new UncheckedIOException(e);
            }
        }
        return lang;
    }

    public void load(InputStream in) throws IOException
    {
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        for(String line = reader.readLine(); line != null; line = reader.readLine())
        {
            int split = line.indexOf('=');
            if(line.startsWith("#") || split < 0) continue;
            entries.put(line.substring(0, split), line.substring(split + 1));
        }
    }

    public void put(String key, String value)
    {
        entries.put(key, value);
    }

    /** As {@link GuiBackend#translate}. */
    public String translate(String key, Object... args)
    {
        String value = entries.get(key);
        if(value == null || args.length == 0) return value;
        try
        {
            return String.format(value, args);
        } catch(IllegalFormatException e)
        {
            return "Format error: " + value;
        }
    }
}
