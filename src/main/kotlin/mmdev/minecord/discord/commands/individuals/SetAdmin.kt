package mmdev.minecord.discord.commands.individuals

import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.interaction.ChatInputCreateBuilder
import dev.kord.rest.builder.interaction.role
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mmdev.minecord.config.ConfigManager
import mmdev.minecord.discord.commands.DiscordCommand
import mmdev.minecord.discord.commands.isServerAdmin

object SetAdmin: DiscordCommand {
    override val name = "setadmin"
    override val description = "Configure which Discord role can run bot management commands"

    override fun builder(): ChatInputCreateBuilder.() -> Unit = {
        role("role", "The role to grant Bot Admin access to") {
            required = true
        }
    }

    override suspend fun execute(event: ChatInputCommandInteractionCreateEvent) {
        val response = event.interaction.deferEphemeralResponse()

        if (!event.isServerAdmin()) {
            CoroutineScope(Dispatchers.Default).launch {
                response.respond { content = "no perms D:" }
            }
            return
        }

        val targetedRole = event.interaction.command.roles["role"]!!
        ConfigManager.current.botAdminRoleId = targetedRole.id.toString()
        ConfigManager.save()

        CoroutineScope(Dispatchers.Default).launch {
            response.respond { content = "Bot Administrator access linked to: ${targetedRole.mention}" }
        }
    }
}