package betterquesting.minosoft

import betterquesting.api.utils.BigItemStack
import betterquesting.client.gui2.GuiHome
import betterquesting.compat.gui.GuiSettings
import betterquesting.compat.gui.GuiScreen
import betterquesting.compat.gui.QuestClient
import betterquesting.compat.gui.QuestGui
import betterquesting.compat.gui.Resources
import betterquesting.compat.nbt.NBTTagCompound
import betterquesting.network.ClientEvents
import betterquesting.network.PacketSender
import betterquesting.network.PacketTypeRegistry
import bq_standard.client.gui.GuiLootChest
import de.bixilon.kutil.latch.AbstractLatch
import de.bixilon.minosoft.assets.AssetsManager
import de.bixilon.minosoft.assets.ExternalAssetProviders
import de.bixilon.minosoft.config.key.KeyCodes
import de.bixilon.minosoft.data.registries.identified.ResourceLocation
import de.bixilon.minosoft.gui.rendering.gui.GUIRenderer
import de.bixilon.minosoft.modding.api.input.ModKeys
import de.bixilon.minosoft.modding.api.ui.ModOverlays
import de.bixilon.minosoft.modding.api.ui.UiImages
import de.bixilon.minosoft.modding.api.ui.UiScreens
import de.bixilon.minosoft.modding.channels.DefaultPluginChannels
import de.bixilon.minosoft.modding.loader.mod.ModMain
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import de.bixilon.minosoft.protocol.network.session.play.PlaySessionStates
import de.bixilon.minosoft.protocol.network.session.play.channel.ClientPayloadChannels
import de.bixilon.minosoft.terminal.RunConfiguration
import betterquesting.compat.mc.ResourceLocation as QuestLocation

/** The quest book in Minosoft: takes the quests from the server and shows the original's screens. */
object QuestMod : ModMain() {
    private const val OWNER = "betterquesting"
    private val CHANNEL = ResourceLocation.of("betterquesting:main")
    private val OPEN = ResourceLocation.of("betterquesting:quests")
    private val SYNC = QuestLocation("betterquesting:main_sync")
    private val IMAGES = (listOf("new_gui", "null_texture", "simple_frames", "default_title", "quest_frames", "editor_icons").map { "betterquesting:textures/gui/$it.png" } +
        listOf("gui_elements", "gui_themes").map { "bq_standard:textures/gui/$it.png" }).map { ResourceLocation.of(it) }

    internal var icons = BookIcons.EMPTY
        private set
    private val state = QuestState()
    private val notices = Notices()
    private val settings by lazy { Settings(RunConfiguration.home.resolve("config").resolve("betterquesting.properties")) }
    private val registrations = ArrayDeque<AutoCloseable>()

    override fun init() {
        Resources.setSource { path -> path.removePrefix("/assets/").split("/", limit = 2).let { assets.getOrNull(ResourceLocation(it[0], it[1])) } }
        registrations += ExternalAssetProviders.register(OWNER) { SharedAssets(assets) }
        icons = System.getenv("BQ_ICON_ROOT")?.let { dir ->
            runCatching { BookIcons.read(java.nio.file.Path.of(dir)) }.getOrNull()
        } ?: BookIcons.EMPTY
        for (image in IMAGES + OwnItem.IMAGES + icons.images) registrations += UiImages.register(image)

        settings.theme?.let { GuiSettings.curTheme = it }
        PacketTypeRegistry.INSTANCE.initClient()
        PacketTypeRegistry.INSTANCE.setClientEvents(object : ClientEvents {
            override fun databaseChanged() = state.change()
            override fun notification(notice: NBTTagCompound) = notices.add(notice)
            override fun loot(title: String, rewards: List<BigItemStack>) = open { GuiLootChest(null, rewards, title) }
        })
        PacketSender.INSTANCE.setClientTransport { frame -> state.session?.channels?.play?.sendRaw(CHANNEL, frame) }

        registrations += ClientPayloadChannels.register(OWNER, DefaultPluginChannels.REGISTER) { if (offers(it.copyPayload())) join(it.session) }
        registrations += ClientPayloadChannels.register(OWNER, CHANNEL) { receive(it.session, it.copyPayload()) }
        registrations += ModKeys.register("Better Questing", OPEN, "Open the quest book", KeyCodes.KEY_GRAVE_ACCENT) { open { GuiHome(null) } }
        registrations += ModOverlays.register(OWNER, ResourceLocation.of("betterquesting:notices"), NoticeView.PLACEMENT) { NoticeView(it, state, notices) }
    }

    override fun unload() {
        icons = BookIcons.EMPTY
        while (registrations.isNotEmpty()) registrations.removeLast().close()
        PacketSender.INSTANCE.setClientTransport(null)
        PacketTypeRegistry.INSTANCE.setClientEvents(null)
        synchronized(state) { PacketTypeRegistry.INSTANCE.resetClient() }
    }

    /** The names of channels, each followed by a zero. */
    internal fun offers(channels: ByteArray) = CHANNEL.toString() in String(channels, Charsets.US_ASCII).split(0.toChar())

    /** The server sends nothing before it knows that the channel is there, so what it sent when the player joined is lost. */
    private fun join(session: PlaySession) {
        session.channels.play.sendRaw(DefaultPluginChannels.REGISTER, CHANNEL.toString().toByteArray(Charsets.US_ASCII))
        synchronized(state) { take(session) }
        PacketSender.INSTANCE.sendToServer(SYNC, NBTTagCompound())
    }

    private fun take(session: PlaySession) {
        if (!state.take(session)) return
        notices.clear()
        PacketTypeRegistry.INSTANCE.resetClient()
        PacketTypeRegistry.INSTANCE.setClientPlayer(session.player.uuid)
    }

    private fun receive(session: PlaySession, frame: ByteArray) = synchronized(state) {
        take(session)
        PacketTypeRegistry.INSTANCE.receiveFromServer(frame)
    }

    private fun open(first: () -> GuiScreen) {
        val session = state.session?.takeIf { it.state == PlaySessionStates.PLAYING } ?: return
        val gui = session.rendering?.context?.renderer?.get(GUIRenderer) ?: return
        val host = QuestScreenHost(state, first)
        host.backend = MinosoftBackend(session, gui, host, settings)
        synchronized(state) { QuestGui.install(host.backend, Player(session)) }
        UiScreens.open(session, OWNER, host)
    }

    private class Player(private val session: PlaySession) : QuestClient {
        override fun playerId() = session.player.uuid
        override fun playerName(): String = session.player.additional.name
        override fun onlinePlayers() = session.tabList.name.keys.toList()
    }

    /** Sessions unload their assets when they end, but those of a mod stay. */
    private class SharedAssets(private val assets: AssetsManager) : AssetsManager by assets {
        override fun load(latch: AbstractLatch?) = Unit
        override fun unload() = Unit
    }
}
