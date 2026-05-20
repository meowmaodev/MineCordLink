package mmdev.minecord.discord.commands.individuals

import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.interaction.ChatInputCreateBuilder
import dev.kord.rest.builder.interaction.string
import mmdev.minecord.discord.BotManager
import mmdev.minecord.discord.commands.DiscordCommand
import mmdev.minecord.minecraft.MojangService

object Whisper : DiscordCommand {
    override val name = "whisper"
    override val description = "Sends a message to a specified player"

    override fun builder(): ChatInputCreateBuilder.() -> Unit = {
        string("message", "Message to send to the server") {
            required = true
        }
        string("player", "player username") {
            required = true
        }
    }

    override suspend fun execute(event: ChatInputCommandInteractionCreateEvent) {
        val response = event.interaction.deferPublicResponse()

        val user = event.interaction.user

        val minecraftName = event.interaction.command.strings["player"]!!
        val message = event.interaction.command.strings["message"]!!

        val mojangUuid = MojangService.getUuidFromIGN(minecraftName)
        if (mojangUuid == null) {
            response.respond { content = "Could not find a valid Mojang account matching `$minecraftName`." }
            return
        }

        if (BotManager.sendWhisperToPlayer(message, user, minecraftName)) {
            response.respond { content = "Sent message to `$minecraftName`!" }
        } else {
            response.respond { content = "Could not send message to `$minecraftName`!" }
        }
    }
}