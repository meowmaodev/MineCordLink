package mmdev.minecord.discord.commands.individuals

import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.response.respond
import mmdev.minecord.discord.BotManager
import mmdev.minecord.discord.commands.DiscordCommand

import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.interaction.ChatInputCreateBuilder
import dev.kord.rest.builder.interaction.string
import dev.kord.rest.builder.interaction.user
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mmdev.minecord.config.ConfigManager
import mmdev.minecord.config.WhitelistDatabase
import mmdev.minecord.discord.commands.isBotAdmin
import mmdev.minecord.discord.utils.addRole
import mmdev.minecord.discord.utils.delRole
import mmdev.minecord.minecraft.MojangService

// I lowkey used gemini to do the response formatting cuz i cba to do allat...
object Whitelist : DiscordCommand {
    override val name = "whitelist"
    override val description = "Whitelist a player on the Minecraft server"

    override fun builder(): ChatInputCreateBuilder.() -> Unit = {
        string("action", "Choose whether to add or remove the player") {
            required = true
            choice("Add Player", "add")
            choice("Remove Player", "remove")
        }
        string("username", "The exact Minecraft username to whitelist") {
            required = true
        }
        user("discord_user", "The Discord user to link") {
            required = false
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
        val minecraftName = event.interaction.command.strings["username"]!!
        val action = event.interaction.command.strings["action"]!!
        val explicitDiscordUser = event.interaction.command.users["discord_user"]
        val currentServer = BotManager.server

        if (currentServer == null) {
            response.respond { content = "Server is unavailable" }
            return
        }

        val kordInstance = event.kord
        val config = ConfigManager.current
        val guildIdStr = config.gId
        val whitelistRoleIdStr = config.whitelistRoleId

        val mojangUuid = MojangService.getUuidFromIGN(minecraftName)
        if (mojangUuid == null) {
            response.respond { content = "❌ Error: Could not find a valid Mojang account matching `$minecraftName`." }
            return
        }

        currentServer.execute {
            when (action) {
                "add" -> {
                    try {
                        currentServer.commands.performPrefixedCommand(
                            currentServer.createCommandSourceStack(),
                            "whitelist add $minecraftName"
                        )

                        CoroutineScope(Dispatchers.Default).launch {
                            if (explicitDiscordUser != null) {
                                val userId = explicitDiscordUser.id

                                WhitelistDatabase.linkUser(mojangUuid, userId.toString())

                                if (guildIdStr == "NOT_SET" || guildIdStr.isBlank() || whitelistRoleIdStr == "NOT_SET" || whitelistRoleIdStr.isBlank()) {
                                    response.respond { content = "✅ `$minecraftName` whitelisted and database entry linked, but role configs are missing." }
                                    return@launch
                                }

                                val targetGuildId = Snowflake(guildIdStr)
                                val targetRoleSnapshot = Snowflake(whitelistRoleIdStr)
                                val added = addRole(kord = kordInstance, guildId = targetGuildId, userId = userId, roleId = targetRoleSnapshot)

                                if (added) {
                                    response.respond { content = "✅ Successfully whitelisted `$minecraftName`, linked account, and assigned Discord role." }
                                } else {
                                    response.respond { content = "⚠️ Whitelisted and database updated, but failed to assign Discord role." }
                                }
                            } else {
                                response.respond { content = "✅ Operation Successful: `$minecraftName` has been whitelisted without an attached Discord link." }
                            }
                        }
                    } catch (e: Exception) {
                        CoroutineScope(Dispatchers.Default).launch {
                            response.respond { content = "Failed to complete operation: ${e.message}" }
                        }
                    }
                }
                "remove" -> {
                    try {
                        currentServer.commands.performPrefixedCommand(
                            currentServer.createCommandSourceStack(),
                            "whitelist remove $minecraftName"
                        )

                        CoroutineScope(Dispatchers.Default).launch {
                            val resolvedDiscordIdStr = explicitDiscordUser?.id?.toString()
                                ?: WhitelistDatabase.getDiscordId(mojangUuid)

                            WhitelistDatabase.unlinkUser(mojangUuid)

                            if (resolvedDiscordIdStr != null) {
                                val userId = Snowflake(resolvedDiscordIdStr)

                                if (guildIdStr == "NOT_SET" || guildIdStr.isBlank() || whitelistRoleIdStr == "NOT_SET" || whitelistRoleIdStr.isBlank()) {
                                    response.respond { content = "🗑️ Removed `$minecraftName` from whitelist and cleared link tracking, but skipped role actions." }
                                    return@launch
                                }

                                val targetGuildId = Snowflake(guildIdStr)
                                val targetRoleSnapshot = Snowflake(whitelistRoleIdStr)
                                val removed = delRole(kord = kordInstance, guildId = targetGuildId, userId = userId, roleId = targetRoleSnapshot)

                                if (removed) {
                                    response.respond { content = "🗑️ Successfully un-whitelisted `$minecraftName` and stripped their Discord role." }
                                } else {
                                    response.respond { content = "⚠️ Un-whitelisted and link uncoupled, but failed to remove Discord roles." }
                                }
                            } else {
                                response.respond { content = "🗑️ Operation Successful: `$minecraftName` has been removed from the server whitelist." }
                            }
                        }
                    } catch (e: Exception) {
                        CoroutineScope(Dispatchers.Default).launch {
                            response.respond { content = "Failed to complete operation: ${e.message}" }
                        }
                    }
                }
            }
        }
    }
}