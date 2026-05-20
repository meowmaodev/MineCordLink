package mmdev.minecord.discord.utils

import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord

suspend fun addRole(kord: Kord, guildId: Snowflake, userId: Snowflake, roleId: Snowflake) : Boolean {
    return runCatching {
        val member = kord.getGuild(guildId).getMemberOrNull(userId) ?: return false

        member.addRole(roleId, reason = "MineCordLink: Automated role assignment")
        true
    }.getOrDefault(false)
}