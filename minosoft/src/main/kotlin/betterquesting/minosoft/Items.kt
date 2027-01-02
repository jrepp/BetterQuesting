package betterquesting.minosoft

import betterquesting.network.ItemTable
import betterquesting.compat.gui.ItemNames
import betterquesting.compat.mc.ItemStack
import betterquesting.compat.nbt.NBTTagCompound
import de.bixilon.kutil.cast.CastUtil.unsafeCast
import de.bixilon.minosoft.data.container.ItemStackUtil
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import de.bixilon.minosoft.data.container.stack.ItemStack as MinosoftStack

/** The items of a book have the names they were saved with. The server says what they are today. */
internal class Items(private val session: PlaySession) {
    private val known = HashMap<NBTTagCompound, MinosoftStack?>()

    fun clear() = known.clear()

    fun variants(saved: ItemStack): List<ItemStack> = ItemTable.live(saved).map { live ->
        ItemStack(live.copy().apply { setByte("Count", 1); setShort("Damage", 0) })
    }

    operator fun get(saved: ItemStack): MinosoftStack? {
        val key = ItemTable.key(saved)
        return known.getOrPut(key) { create(ItemTable.live(saved).firstOrNull() ?: key) }
    }

    fun name(saved: ItemStack): String {
        val stack = this[saved] ?: return ItemNames.getId(saved)
        return stack.getDisplayName(session.language).message
    }

    private fun create(nbt: NBTTagCompound): MinosoftStack? {
        val item = session.registries.item[nbt.getString("id")] ?: return null
        val tag = if (nbt.hasKey("tag", COMPOUND)) Nbt.withOldNames(Nbt.toMap(nbt.getCompoundTag("tag"))) else HashMap()
        return ItemStackUtil.of(item, 1, session, tag.unsafeCast())
    }

    private companion object {
        const val COMPOUND = 10
    }
}
