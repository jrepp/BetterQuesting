package betterquesting.minosoft

import betterquesting.compat.nbt.NBTTagCompound
import betterquesting.compat.nbt.NBTTagList
import betterquesting.compat.nbt.NBTTagString
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class DrawingTest {
    @Test
    fun `pack icons require an exact untagged zero-damage item and an existing texture`(@TempDir root: Path) {
        val stack = betterquesting.compat.mc.ItemStack(NBTTagCompound().apply {
            setString("id", "demo:part")
            setByte("Count", 1)
        })
        val image = root.resolve("assets/betterquesting/textures/quest_icons/demo/part.png")
        java.nio.file.Files.createDirectories(image.parent)
        java.nio.file.Files.createFile(image)
        java.nio.file.Files.write(root.resolve("icons.txt"), listOf("demo:part", "demo:absent", "demo:../escape"))
        val icons = BookIcons.read(root)
        assertEquals(1, icons.images.size)
        assertEquals("betterquesting:textures/quest_icons/demo/part.png", icons[stack]?.image.toString())
        stack.itemDamage = 1
        assertNull(icons[stack])
        stack.itemDamage = 0
        stack.setTagCompound(NBTTagCompound().apply { setString("type", "other") })
        assertNull(icons[stack])
    }

    @Test
    fun `moving after scaling moves in scaled units`() {
        val space = Space().translate(10.0, 20.0).scale(2.0, 2.0).translate(3.0, 4.0)
        assertEquals(Area(16.0f, 28.0f, 26.0f, 30.0f), space.area(0.0, 0.0, 5.0, 1.0))
    }

    @Test
    fun `areas that were mirrored are still areas`() {
        assertEquals(Area(-5.0f, 0.0f, 0.0f, 5.0f), Space().scale(-1.0, 1.0).area(0.0, 0.0, 5.0, 5.0))
    }

    @Test
    fun `nothing is left of areas apart from each other`() {
        assertTrue(Area(0.0f, 0.0f, 5.0f, 5.0f).cut(Area(5.0f, 0.0f, 9.0f, 5.0f)).empty)
        assertFalse(Area(0.0f, 0.0f, 5.0f, 5.0f).cut(Area(4.0f, 4.0f, 9.0f, 9.0f)).empty)
    }

    @Test
    fun `solid line is one part`() = assertEquals(listOf(0.0f..7.0f), Stipple.parts(7.0f, 0.5f, 1, 0xFFFF.toShort()))

    @Test
    fun `half of the pattern is a gap`() {
        // 8 of 16 pixels, twice as long each, half a unit per pixel
        assertEquals(listOf(0.0f..8.0f, 16.0f..20.0f), Stipple.parts(20.0f, 0.5f, 2, 0x00FF))
    }

    @Test
    fun `row of a diamond`() {
        val diamond = listOf(5.0f to 0.0f, 10.0f to 5.0f, 5.0f to 10.0f, 0.0f to 5.0f)
        assertEquals(2.5f to 7.5f, Polygon.row(diamond, 2.5f))
        assertNull(Polygon.row(diamond, 11.0f))
    }

    @Test
    fun `colors keep their channels`() {
        val color = 0x80123456.toInt().color()
        assertArrayEquals(intArrayOf(0x12, 0x34, 0x56, 0x80), intArrayOf(color.red, color.green, color.blue, color.alpha))
        assertEquals(0x40103030, mix(0x00002040, 0x80204020.toInt(), 0.5f))
    }

    @Test
    fun `tags become maps`() {
        val tag = NBTTagCompound().apply {
            setInteger("level", 3)
            setTag("lore", NBTTagList().apply { appendTag(NBTTagString("a")) })
        }
        assertEquals(mapOf("level" to 3, "lore" to listOf("a")), Nbt.toMap(tag))
    }

    @Test
    fun `text of a quest is not a key`() {
        assertTrue(isKey("gui.back"))
        for (text in listOf("Hint: bring wood.", "one. two", "", "stone")) assertFalse(isKey(text))
    }

    @Test
    fun `theme is kept`(@TempDir home: Path) {
        val file = home.resolve("config/quests.properties")
        assertNull(Settings(file).theme)
        Settings(file).theme = "betterquesting:dark"
        assertEquals("betterquesting:dark", Settings(file).theme)
    }

    @Test
    fun `channel list of the server`() {
        assertTrue(QuestMod.offers("other:a\u0000betterquesting:main\u0000".toByteArray()))
        assertFalse(QuestMod.offers("betterquesting:mainly\u0000".toByteArray()))
    }

    @Test
    fun `notices come one after another`() {
        var now = 0L
        val notices = Notices { now }
        for (title in listOf("first", "second")) notices.add(NBTTagCompound().apply { setString("mainText", title) })
        assertEquals("first", notices.next()?.title)
        now = 3000
        assertNull(notices.next())
        assertEquals(1.0f, notices.opacity)
        now = Notices.DURATION
        assertEquals("second", notices.next()?.title)
    }
}
