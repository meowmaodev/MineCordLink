package mmdev.minecord.discord.commands

import dev.kord.common.entity.Permission
import dev.kord.common.entity.Snowflake
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.interaction.ChatInputCreateBuilder
import mmdev.minecord.config.ConfigManager
import mmdev.minecord.discord.commands.individuals.*

interface DiscordCommand {
    val name: String
    val description: String
    fun builder(): ChatInputCreateBuilder.() -> Unit
    suspend fun execute(event: ChatInputCommandInteractionCreateEvent)
}

suspend fun ChatInputCommandInteractionCreateEvent.isServerAdmin(): Boolean {
    val guildId = interaction.data.guildId.value ?: return false
    val userId = interaction.data.user.value?.id ?: return false

    val member = kord.getGuild(guildId).getMemberOrNull(userId) ?: return false

    val permissions = member.getPermissions()
    return permissions.contains(Permission.Administrator)
}

suspend fun ChatInputCommandInteractionCreateEvent.isBotAdmin(): Boolean {
    val guildId = interaction.data.guildId.value ?: return false
    val userId = interaction.data.user.value?.id ?: return false

    val member = kord.getGuild(guildId).getMemberOrNull(userId) ?: return false

    val permissions = member.getPermissions()
    if (permissions.contains(Permission.Administrator)) return true

    val savedAdminRoleId = ConfigManager.current.botAdminRoleId
    if (savedAdminRoleId != "NOT_SET" && !savedAdminRoleId.isEmpty()) {
        val adminRoleSnowflake = Snowflake(savedAdminRoleId)
        if (member.roleIds.contains(adminRoleSnowflake)) {
            return true
        }
    }

    return false
}

val registeredCommands = listOf<DiscordCommand>(
    Whitelist,
    SetAdmin,
    SetWhitelist,
    SetChannel,
    PlayerList,
    Announce,
    Whisper
)