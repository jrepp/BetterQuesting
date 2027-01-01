package betterquesting;

import betterquesting.api.utils.NBTConverter;
import betterquesting.compat.nbt.*;
import betterquesting.compat.mc.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static betterquesting.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class NbtTest
{
    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
        byte            | {'k:1': 1}
        short           | {'k:2': -3}
        int             | {'k:3': 70000}
        long            | {'k:4': 1700000000000}
        float           | {'k:5': 0.5}
        double          | {'k:6': 1.0}
        byte array      | {'k:7': [1, 2]}
        string          | {'k:8': 'a:b'}
        list            | {'k:9': {'0:10': {'a:3': 1}, '1:10': {}}}
        empty list      | {'k:9': {}}
        nested list     | {'k:9': {'0:9': {'0:8': 'x'}}}
        compound        | {'k:10': {'deep:10': {'x:1': 0}}}
        int array       | {'k:11': [1, 70000]}
        long array      | {'k:12': [5, 1700000000000]}
        empty long array| {'k:12': []}
        colon in key    | {'a:b:8': 'x'}
        """)
    void everyTagTypeRoundTrips(String name, String text)
    {
        assertEquals(List.of(), JsonDiff.diff(json(text), toJson(nbt(text))));
    }

    @Test
    void numbersConvertAsInMinecraft()
    {
        NBTTagCompound tag = nbt("{'f:5': -1.5, 'i:3': 300}");
        assertEquals(-2, tag.getInteger("f"));
        assertEquals((byte)44, tag.getByte("i"));
        assertTrue(tag.hasKey("i", 99));
        assertTrue(tag.hasKey("i", 3));
        assertFalse(tag.hasKey("i", 4));
        assertEquals("", tag.getString("i"));
    }

    @Test
    void listsAreTypeChecked()
    {
        NBTTagCompound tag = nbt("{'k:9': {'0:8': 'x'}}");
        assertEquals(0, tag.getTagList("k", 10).tagCount());
        assertEquals(1, tag.getTagList("k", 8).tagCount());

        NBTTagList list = tag.getTagList("k", 8);
        betterquesting.core.BetterQuesting.logger.setSink((level, message, error) -> {});
        list.appendTag(new NBTTagInt(1));
        assertEquals(1, list.tagCount());
    }

    @Test
    void mergeIsDeepAndCopies()
    {
        NBTTagCompound a = nbt("{'d:10': {'x:3': 1}}");
        NBTTagCompound b = nbt("{'d:10': {'y:3': 2}}");
        a.merge(b);
        assertEquals(nbt("{'d:10': {'x:3': 1, 'y:3': 2}}"), a);
        assertEquals(new long[0].length, NBTConverter.readLongArray(new NBTTagLongArray(new long[0])).length);
    }

    @Test
    void resourceLocationsAreNormalised()
    {
        assertEquals("minecraft:stone", new ResourceLocation("Stone").toString());
        assertEquals("a:b", new ResourceLocation("A:B").toString());
    }
}
