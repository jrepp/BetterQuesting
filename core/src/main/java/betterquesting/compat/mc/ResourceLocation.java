package betterquesting.compat.mc;

import java.util.Locale;

/** As in Minecraft 1.12: "namespace:path", lower cased, with "minecraft" as the default namespace. */
public class ResourceLocation
{
    private final String namespace;
    private final String path;

    public ResourceLocation(String name)
    {
        int i = name.indexOf(':');
        String ns = i > 0 ? name.substring(0, i) : "minecraft";
        this.namespace = ns.toLowerCase(Locale.ROOT);
        this.path = name.substring(i >= 0 ? i + 1 : 0).toLowerCase(Locale.ROOT);
    }

    public ResourceLocation(String namespace, String path)
    {
        this(namespace + ":" + path);
    }

    public String getNamespace() { return namespace; }
    public String getPath() { return path; }
    @Override public String toString() { return namespace + ':' + path; }

    @Override
    public boolean equals(Object obj)
    {
        if(this == obj) return true;
        if(!(obj instanceof ResourceLocation)) return false;
        ResourceLocation other = (ResourceLocation)obj;
        return namespace.equals(other.namespace) && path.equals(other.path);
    }

    @Override public int hashCode() { return 31 * namespace.hashCode() + path.hashCode(); }
}
