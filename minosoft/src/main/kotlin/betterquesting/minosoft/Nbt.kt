package betterquesting.minosoft

import betterquesting.compat.nbt.NBTBase
import betterquesting.compat.nbt.NBTTagByte
import betterquesting.compat.nbt.NBTTagByteArray
import betterquesting.compat.nbt.NBTTagCompound
import betterquesting.compat.nbt.NBTTagDouble
import betterquesting.compat.nbt.NBTTagFloat
import betterquesting.compat.nbt.NBTTagInt
import betterquesting.compat.nbt.NBTTagIntArray
import betterquesting.compat.nbt.NBTTagList
import betterquesting.compat.nbt.NBTTagLong
import betterquesting.compat.nbt.NBTTagShort
import betterquesting.compat.nbt.NBTTagString

/** From the tags of the quest book to what Minosoft uses for them. */
internal object Nbt {
    fun toMap(tag: NBTTagCompound): MutableMap<String, Any> {
        val map = LinkedHashMap<String, Any>()
        for (key in tag.keySet) toValue(tag.getTag(key))?.let { map[key] = it }
        return map
    }

    /**
     * Minosoft builds stacks from the tag that items had until 1.20.4. A server since 1.20.5 sends components under their
     * names, next to the data of mods. Those that change how an item looks or is called get their old form.
     */
    fun withOldNames(tag: Map<String, Any>): MutableMap<String, Any> {
        val result = LinkedHashMap(tag.filterKeys { ':' !in it })

        val display = LinkedHashMap<String, Any>()
        tag["minecraft:custom_name"]?.let { display["Name"] = it }
        tag["minecraft:lore"]?.let { display["Lore"] = it }
        tag["minecraft:dyed_color"]?.let { color -> ((color as? Map<*, *>)?.get("rgb") ?: color as? Number)?.let { display["color"] = it } }
        if (display.isNotEmpty()) result["display"] = display

        val enchantments = enchantments(tag["minecraft:enchantments"])
        // One empty entry is the glint alone
        if (enchantments.isNotEmpty()) result["Enchantments"] = enchantments else if (tag["minecraft:enchantment_glint_override"] == 1.toByte()) result["Enchantments"] = listOf(emptyMap<String, Any>())
        enchantments(tag["minecraft:stored_enchantments"]).takeIf { it.isNotEmpty() }?.let { result["StoredEnchantments"] = it }

        when (val potion = tag["minecraft:potion_contents"]) {
            is String -> result["Potion"] = potion
            is Map<*, *> -> {
                potion["potion"]?.let { result["Potion"] = it }
                potion["custom_color"]?.let { result["CustomPotionColor"] = it }
                potion["custom_effects"]?.let { result["custom_potion_effects"] = it }
            }
        }
        tag["minecraft:custom_model_data"]?.let { result["CustomModelData"] = it }
        return result
    }

    /** Either a map of levels, or one within `levels` next to whether it is shown. */
    private fun enchantments(component: Any?): List<Map<String, Any>> {
        val map = component as? Map<*, *> ?: return emptyList()
        return (map["levels"] as? Map<*, *> ?: map).entries.mapNotNull { (id, level) -> if (id is String && level is Number) mapOf("id" to id, "lvl" to level.toShort()) else null }
    }

    private fun toValue(tag: NBTBase): Any? = when (tag) {
        is NBTTagCompound -> toMap(tag)
        is NBTTagList -> (0 until tag.tagCount()).mapNotNull { toValue(tag.get(it)) }
        is NBTTagString -> tag.string
        is NBTTagByte -> tag.byte
        is NBTTagShort -> tag.short
        is NBTTagInt -> tag.int
        is NBTTagLong -> tag.long
        is NBTTagFloat -> tag.float
        is NBTTagDouble -> tag.double
        is NBTTagByteArray -> tag.byteArray
        is NBTTagIntArray -> tag.intArray
        else -> null
    }
}
