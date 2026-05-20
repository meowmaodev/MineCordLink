package mmdev.minecord.discord.commands.individuals

import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.interaction.ChatInputCreateBuilder
import dev.kord.rest.builder.interaction.channel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mmdev.minecord.config.ConfigManager
import mmdev.minecord.discord.commands.DiscordCommand
import mmdev.minecord.discord.commands.isBotAdmin

object SetChannel: DiscordCommand {
    override val name = "setchannel"
    override val description = "Configure which channel is the chat link"

    override fun builder(): ChatInputCreateBuilder.() -> Unit = {
        channel("channel", "The channel to set as chat link") {
            required = true
        }
    }

    override suspend fun execute(event: ChatInputCommandInteractionCreateEvent) {
        val response = event.interaction.deferEphemeralResponse()

        if (!event.isBotAdmin()) {
            CoroutineScope(Dispatchers.Default).launch {
                response.respond { content = "no perms D:" }
            }
            return
        }

        val targetedChannel = event.interaction.command.channels["channel"]!!
        ConfigManager.current.cId = targetedChannel.id.toString()
        ConfigManager.save()

        CoroutineScope(Dispatchers.Default).launch {
            response.respond { content = "Chat Link linked to: ${targetedChannel.mention}" }
        }
    }
}