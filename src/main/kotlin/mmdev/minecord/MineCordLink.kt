package mmdev.minecord


import mmdev.minecord.config.ConfigManager
import mmdev.minecord.discord.BotManager
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents
import net.minecraft.ChatFormatting

object MineCordLink : ModInitializer {
	override fun onInitialize() {
        println("startup")

        ConfigManager.load()

        ServerLifecycleEvents.SERVER_STARTING.register { server ->
            BotManager.server = server
        }

        ServerLifecycleEvents.SERVER_STOPPED.register { _ ->
            BotManager.server = null
        }

        val token = ConfigManager.current.token
        val gId = ConfigManager.current.gId

        if ((token != "NOT_SET" && !token.isEmpty()) && (gId != "NOT_SET" && !gId.isEmpty())) {
            BotManager.startBot(token, gId)
        } else {
            println("token or guild id not set or whatever idk")
        }

        ServerMessageEvents.CHAT_MESSAGE.register { message, sender, _ ->
            val senderName = sender.name.string
            val uuid = sender.stringUUID.replace("-", "")

            val rawMessageText = message.signedBody.content()

            BotManager.sendMinecraftChatToDiscord(senderName, uuid, rawMessageText)
        }

        ServerMessageEvents.GAME_MESSAGE.register { a, message, _ ->
            val rawMessageText = ChatFormatting.stripFormatting(message.string)

            if (rawMessageText.isNullOrBlank() || rawMessageText.startsWith("[Discord]")) return@register

            BotManager.sendMinecraftSystemChatToDiscord(a.name(), rawMessageText)
        }
	}
}