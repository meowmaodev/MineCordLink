package mmdev.minecord.discord.commands.individuals

import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.interaction.ChatInputCreateBuilder
import dev.kord.rest.builder.interaction.string
import mmdev.minecord.discord.BotManager
import mmdev.minecord.discord.commands.DiscordCommand
import mmdev.minecord.discord.commands.isBotAdmin

object Announce : DiscordCommand {
    override val name = "announce"
    override val description = "Sends a message to the server"

    override fun builder(): ChatInputCreateBuilder.() -> Unit = {
        string("message", "Message to send to the server") {
            required = true
        }
    }

    override suspend fun execute(event: ChatInputCommandInteractionCreateEvent) {
        if (!event.isBotAdmin()) {
            event.interaction.deferEphemeralResponse().respond {
                content = "no perms D:"
            }
            return
        }

        val response = event.interaction.deferPublicResponse()
        val message = event.interaction.command.strings["message"]!!

        BotManager.sendMessageToServer(message)
        response.respond {
            content = "Message sent to server!"
        }
    }
}