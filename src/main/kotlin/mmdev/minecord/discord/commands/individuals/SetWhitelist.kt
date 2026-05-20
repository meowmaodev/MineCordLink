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
import mmdev.minecord.discord.commands.isBotAdmin

object SetWhitelist: DiscordCommand {
    override val name = "setwhitelist"
    override val description = "Configure which Discord role is the whitelist roll"

    override fun builder(): ChatInputCreateBuilder.() -> Unit = {
        role("role", "The role to grant Whitelist to") {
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

        val targetedRole = event.interaction.command.roles["role"]!!
        ConfigManager.current.whitelistRoleId = targetedRole.id.toString()
        ConfigManager.save()

        CoroutineScope(Dispatchers.Default).launch {
            response.respond { content = "Whitelist linked to: ${targetedRole.mention}" }
        }
    }
}