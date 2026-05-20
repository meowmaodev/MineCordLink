package mmdev.minecord.discord

import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.behavior.channel.createWebhook
import dev.kord.core.behavior.execute
import dev.kord.core.entity.User
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import dev.kord.core.event.message.MessageCreateEvent
import dev.kord.core.on
import dev.kord.gateway.Intent
import dev.kord.gateway.PrivilegedIntent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import mmdev.minecord.config.ConfigManager
import mmdev.minecord.config.WhitelistDatabase
import mmdev.minecord.discord.commands.registeredCommands
import mmdev.minecord.minecraft.MojangService
import net.minecraft.network.chat.Component.literal
import net.minecraft.server.MinecraftServer
import java.util.concurrent.CompletableFuture

object BotManager {
    private val botScope = CoroutineScope(Dispatchers.Default)
    private var kord: Kord? = null
    var server: MinecraftServer? = null

    fun startBot(token: String, gId: String) {
        botScope.launch {
            runCatching {
                val client = Kord(token)
                kord = client

                val guildId = Snowflake(gId)

                for (command in registeredCommands) {
                    client.createGuildChatInputCommand(
                        guildId,
                        command.name,
                        command.description,
                        command.builder()
                    )
                }

                client.on<ChatInputCommandInteractionCreateEvent> {
                    val rootName = interaction.command.rootName

                    val matched = registeredCommands.find { it.name == rootName }

                    matched?.execute(this)
                }

                registerDiscordChatListener()

                client.login {
                    @OptIn(PrivilegedIntent::class)
                    intents += Intent.MessageContent
                }
            }
        }
    }

    fun sendMinecraftSystemChatToDiscord(type: String, messageText: String) {
        val config = ConfigManager.current
        val channelIdStr = config.cId

        if (channelIdStr == "NOT_SET" || channelIdStr.isBlank()) {
            return
        }

        botScope.launch {
            runCatching {
                val client = kord ?: return@launch
                val targetChannelId = Snowflake(channelIdStr)

                val channel = client.getChannel(targetChannelId) as? TextChannel ?: return@launch

                val webhook = channel.webhooks.firstOrNull { it.name == "MineCordLink-Bridge" }
                    ?: channel.createWebhook("MineCordLink-Bridge") {
                        reason = "Automated webhook setup for player chat synchronization"
                    }

                webhook.execute(webhook.token!!) {
                    username = type
                    content = messageText
                }
            }.onFailure { e ->
                println("[MineCordLink] Failed to forward chat packet to Discord: ${e.message}")
            }
        }
    }

    fun sendMinecraftChatToDiscord(senderName: String, messageText: String) {
        val config = ConfigManager.current
        val channelIdStr = config.cId

        if (channelIdStr == "NOT_SET" || channelIdStr.isBlank()) {
            return
        }

        botScope.launch {
            runCatching {
                val client = kord ?: return@launch
                val targetChannelId = Snowflake(channelIdStr)

                val channel = client.getChannel(targetChannelId) as? TextChannel ?: return@launch

                val webhook = channel.webhooks.firstOrNull { it.name == "MineCordLink-Bridge" }
                    ?: channel.createWebhook("MineCordLink-Bridge") {
                        reason = "Automated webhook setup for player chat synchronization"
                    }

                val uname = getDiscordName(senderName)

                webhook.execute(webhook.token!!) {
                    username = uname
                    content = messageText
                }

            }.onFailure { e ->
                println("[MineCordLink] Failed to forward chat packet to Discord: ${e.message}")
            }
        }
    }

    fun sendMinecraftChatToDiscord(senderName: String, playerUuid: String, messageText: String) {
        val config = ConfigManager.current
        val channelIdStr = config.cId

        if (channelIdStr == "NOT_SET" || channelIdStr.isBlank()) {
            return
        }

        botScope.launch {
            runCatching {
                val client = kord ?: return@launch
                val targetChannelId = Snowflake(channelIdStr)

                val channel = client.getChannel(targetChannelId) as? TextChannel ?: return@launch

                val webhook = channel.webhooks.firstOrNull { it.name == "MineCordLink-Bridge" }
                    ?: channel.createWebhook("MineCordLink-Bridge") {
                        reason = "Automated webhook setup for player chat synchronization"
                    }

                val uname = getDiscordName(senderName, playerUuid)

                webhook.execute(webhook.token!!) {
                    username = uname
                    content = messageText
                }
            }.onFailure { e ->
                println("[MineCordLink] Failed to forward chat packet to Discord: ${e.message}")
            }
        }
    }

    fun sendMessageToServer(message: String) {
        val activeServer = server ?: return

        activeServer.execute {
            activeServer.playerList.broadcastSystemMessage(
                literal(message.replace("&", "§")),
                false
            )
        }
    }

    fun sendWhisperToPlayer(message: String, from: User, toIgn: String) : Boolean {
        val activeServer = server ?: return false
        val futureResult = CompletableFuture<Boolean>()
        val result = CompletableFuture<String>()

        botScope.launch {
            runCatching {
                result.complete(getMcName(from)) // in theory this should never fail!
            }.onFailure { _ ->
                result.complete(from.username)
            }
        }

        activeServer.execute {
            val player = activeServer.playerList.getPlayer(toIgn)
            if (player == null) {
                futureResult.complete(false)
            } else {
                player.sendSystemMessage(literal("§7[Discord Whisper] ${result.get()} -> $toIgn: $message"))
                futureResult.complete(true)
            }
        }
        return futureResult.get()
    }

    suspend fun getDiscordName(ign: String) : String {
        val client = kord ?: return ign // in theory i wrote this safe enough to where this wont trigger but you never know!
        var uname = WhitelistDatabase.getDiscordId(MojangService.getUuidFromIGN(ign)?:"")
        if (uname != null) {
            uname = client.getUser(Snowflake(uname))?.username
        }

        return if (uname == null) ign else "$ign (${uname})"
    }

    suspend fun getDiscordName(ign: String, uuid: String) : String {
        val client = kord ?: return ign // ditto
        var uname = WhitelistDatabase.getDiscordId(uuid)
        if (uname != null) {
            uname = client.getUser(Snowflake(uname))?.username
        }

        return if (uname == null) ign else "$ign (${uname})"
    }

    suspend fun getMcName(from: User) : String {
        val authorName = from.username
        val authId = from.id.toString()

        val uuid = WhitelistDatabase.getUuidFromDiscord(authId)
        val ign = if (uuid != null) MojangService.getIGNFromUUID(uuid) else null

        return if (ign == null) authorName else "$authorName (${ign})"
    }


    fun registerDiscordChatListener() {
        val client = kord ?: return

        client.on<MessageCreateEvent> {
            if (message.author?.isBot != false) return@on

            val config = ConfigManager.current
            val linkedChannelId = config.cId

            if (message.channelId.toString() != linkedChannelId) return@on

            val authorName = message.author?.username ?: "Unknown User"
            val rawContent = message.content

            val authorId = message.author?.id.toString()

            val uuid = WhitelistDatabase.getUuidFromDiscord(authorId)

            val ign = if (uuid != null) MojangService.getIGNFromUUID(uuid) else null

            val activeServer = server ?: return@on

            activeServer.execute {
                val formattedMessage = if (ign == null) "§9[Discord] §7<$authorName> §f$rawContent" else "§9[Discord] §7<$authorName> ($ign) §f$rawContent"

                activeServer.playerList.broadcastSystemMessage(
                    literal(formattedMessage),
                    false
                )
            }
        }
    }
}