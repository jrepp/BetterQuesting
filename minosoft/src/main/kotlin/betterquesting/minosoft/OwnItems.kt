package betterquesting.minosoft

import betterquesting.compat.gui.ItemNames
import betterquesting.compat.mc.ItemStack
import de.bixilon.minosoft.data.registries.identified.ResourceLocation
import de.bixilon.minosoft.modding.api.ui.UiSprite

/** The items of the quest mod itself, which Minosoft does not know. They have the picture and name of the original. */
internal class OwnItem(image: String, val key: String) {
    val image: ResourceLocation = ResourceLocation.of(image)
    val sprite = UiSprite(this.image, 0.0f, 0.0f, 256.0f, 256.0f)

    companion object {
        private val HEARTS = listOf("full", "half", "quarter").map { OwnItem("betterquesting:textures/items/heart_$it.png", "item.betterquesting.extra_life.$it.name") }
        private val LOOT = OwnItem("bq_standard:textures/items/loot_chest.png", "item.bq_standard.loot_chest.name")
        private val PLACEHOLDER = OwnItem("betterquesting:textures/items/placeholder.png", "item.betterquesting.placeholder.name")
        private val GUIDE = OwnItem("minecraft:textures/item/written_book.png", "item.betterquesting.guide.name")

        val IMAGES = (HEARTS + LOOT + PLACEHOLDER + GUIDE).map { it.image }

        operator fun get(stack: ItemStack) = when (ItemNames.getId(stack)) {
            "betterquesting:extra_life" -> HEARTS[stack.itemDamage % HEARTS.size]
            "betterquesting:placeholder" -> PLACEHOLDER
            "betterquesting:guide_book" -> GUIDE
            "bq_standard:loot_chest" -> LOOT
            else -> null
        }
    }
}
