package betterquesting.minosoft

import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import java.lang.ref.WeakReference

/**
 * Whose quests are in the databases, of which there is one set only. Messages come from the network while the screens
 * read, so both lock this.
 */
internal class QuestState {
    private var owner = WeakReference<PlaySession>(null)
    private var changed = false

    /** The session whose quests are loaded. */
    val session: PlaySession? get() = owner.get()

    /** Returns true if the quests were of another session and have to go. */
    fun take(session: PlaySession): Boolean {
        if (owner.get() === session) return false
        owner = WeakReference(session)
        changed = true
        return true
    }

    fun change() {
        changed = true
    }

    fun takeChange(): Boolean {
        val changed = changed
        this.changed = false
        return changed
    }
}
