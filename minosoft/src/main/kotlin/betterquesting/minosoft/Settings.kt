package betterquesting.minosoft

import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties
import kotlin.io.path.exists
import kotlin.io.path.inputStream
import kotlin.io.path.outputStream

/** What the player chose in the quest book itself. */
internal class Settings(private val file: Path) {
    private val values = Properties()

    init {
        if (file.exists()) file.inputStream().use { values.load(it) }
    }

    var theme: String?
        get() = values.getProperty(THEME)
        set(value) {
            if (value == null) values.remove(THEME) else values.setProperty(THEME, value)
            Files.createDirectories(file.parent)
            file.outputStream().use { values.store(it, null) }
        }

    private companion object {
        const val THEME = "theme"
    }
}
