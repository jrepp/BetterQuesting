package betterquesting.minosoft

import betterquesting.compat.gui.ItemNames
import betterquesting.compat.mc.ItemStack
import de.bixilon.minosoft.data.registries.identified.ResourceLocation
import de.bixilon.minosoft.modding.api.ui.UiSprite
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path

/** Optional resource-pack sprites. Never participate in live item resolution. */
internal class BookIcons private constructor(private val icons: Map<String, UiSprite>) {
    val images = icons.values.map { it.image }

    operator fun get(stack: ItemStack): UiSprite? {
        if (stack.itemDamage != 0 || stack.tagCompound?.isEmpty == false) return null
        return icons[ItemNames.getId(stack)]
    }

    companion object {
        private val id = Regex("([a-z0-9_][a-z0-9_.-]{0,63}):([a-z0-9_][a-z0-9_.-]{0,127})")
        val EMPTY = BookIcons(emptyMap())

        fun read(root: Path): BookIcons {
            val index = root.resolve("icons.txt")
            if (!Files.isRegularFile(index, NOFOLLOW_LINKS) || Files.size(index) > 256 * 1024) return EMPTY
            val icons = mutableMapOf<String, UiSprite>()
            for (key in Files.readAllLines(index).take(1024)) {
                val (namespace, name) = id.matchEntire(key)?.destructured ?: continue
                val path = "textures/quest_icons/$namespace/$name.png"
                if (!Files.isRegularFile(root.resolve("assets/betterquesting/$path"), NOFOLLOW_LINKS)) continue
                icons[key] = UiSprite(ResourceLocation.of("betterquesting:$path"), 0f, 0f, 256f, 256f)
            }
            return BookIcons(icons)
        }
    }
}
