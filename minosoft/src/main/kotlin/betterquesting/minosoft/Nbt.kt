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
