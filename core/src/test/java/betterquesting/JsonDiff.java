package betterquesting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Strict comparison of parsed JSON. Numbers must have the same text, so 1 and 1.0 differ. Differences name only the
 * path and the kind, never a value, so that they can be printed for private data.
 */
final class JsonDiff
{
    static List<String> diff(JsonElement expected, JsonElement actual)
    {
        List<String> out = new ArrayList<>();
        walk("$", expected, actual, out);
        return out;
    }

    private static void walk(String path, JsonElement a, JsonElement b, List<String> out)
    {
        if(a.isJsonObject() && b.isJsonObject())
        {
            JsonObject x = a.getAsJsonObject();
            JsonObject y = b.getAsJsonObject();
            TreeSet<String> keys = new TreeSet<>(x.keySet());
            keys.addAll(y.keySet());

            for(String key : keys)
            {
                String next = path + "/" + mask(key);
                if(!y.has(key)) out.add(next + ": missing " + type(x.get(key)));
                else if(!x.has(key)) out.add(next + ": added " + type(y.get(key)));
                else walk(next, x.get(key), y.get(key), out);
            }
        } else if(a.isJsonArray() && b.isJsonArray())
        {
            JsonArray x = a.getAsJsonArray();
            JsonArray y = b.getAsJsonArray();
            if(x.size() != y.size()) out.add(path + ": array length differs");

            for(int i = 0; i < Math.min(x.size(), y.size()); i++)
            {
                walk(path + "/[" + i + "]", x.get(i), y.get(i), out);
            }
        } else if(!type(a).equals(type(b)))
        {
            out.add(path + ": type " + type(a) + " became " + type(b));
        } else if(a.isJsonPrimitive() && !a.getAsString().equals(b.getAsString()))
        {
            out.add(path + ": " + type(a) + " value differs");
        }
    }

    private static String mask(String key)
    {
        return key.replaceAll("[0-9a-fA-F]{8}-[0-9a-fA-F-]{27}", "<uuid>");
    }

    private static String type(JsonElement e)
    {
        if(e.isJsonNull()) return "null";
        if(e.isJsonObject()) return "object";
        if(e.isJsonArray()) return "array";
        JsonPrimitive p = e.getAsJsonPrimitive();
        return p.isNumber() ? "number" : p.isBoolean() ? "boolean" : "string";
    }
}
