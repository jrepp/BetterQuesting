package betterquesting.minosoft

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NbtTest {

    private fun old(vararg tag: Pair<String, Any>) = Nbt.withOldNames(mapOf(*tag))

    @Test
    fun `a tag without components stays`() {
        val tag = mapOf("display" to mapOf("Name" to "{}"), "Enchantments" to listOf(mapOf("id" to "minecraft:mending")), "mod" to 1)
        assertEquals(tag, Nbt.withOldNames(tag))
    }

    @Test
    fun `name, lore and color`() {
        assertEquals(mapOf("mod" to 1, "display" to mapOf("Name" to "a", "Lore" to listOf("b"), "color" to 7)),
            old("mod" to 1, "minecraft:custom_name" to "a", "minecraft:lore" to listOf("b"), "minecraft:dyed_color" to mapOf("rgb" to 7)))
    }

    @Test
    fun `enchantments in both forms`() {
        val expected = listOf(mapOf("id" to "minecraft:sharpness", "lvl" to 2.toShort()))
        assertEquals(mapOf("Enchantments" to expected), old("minecraft:enchantments" to mapOf("levels" to mapOf("minecraft:sharpness" to 2))))
        assertEquals(mapOf("StoredEnchantments" to expected), old("minecraft:stored_enchantments" to mapOf("minecraft:sharpness" to 2)))
    }

    @Test
    fun `only the glint`() = assertEquals(mapOf("Enchantments" to listOf(emptyMap<String, Any>())), old("minecraft:enchantment_glint_override" to 1.toByte()))

    @Test
    fun `potions in both forms`() {
        assertEquals(mapOf("Potion" to "minecraft:healing"), old("minecraft:potion_contents" to "minecraft:healing"))
        assertEquals(mapOf("Potion" to "minecraft:healing", "CustomPotionColor" to 3), old("minecraft:potion_contents" to mapOf("potion" to "minecraft:healing", "custom_color" to 3)))
    }

    @Test
    fun `unknown components are left out`() = assertEquals(emptyMap<String, Any>(), old("othermod:energy" to 5))
}
