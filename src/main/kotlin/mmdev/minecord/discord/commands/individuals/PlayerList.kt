package mmdev.minecord.discord.commands.individuals

import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import dev.kord.rest.builder.interaction.ChatInputCreateBuilder
import dev.kord.rest.builder.interaction.string
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mmdev.minecord.discord.BotManager
import mmdev.minecord.discord.commands.DiscordCommand

// this will be a real stats/info command when i get to it!
object PlayerList : DiscordCommand {
    override val name = "playerlist"
    override val description = "list da playa"

    override fun builder(): ChatInputCreateBuilder.() -> Unit = {
        string("verbose", "show player count?") {
            required = true
            choice("True", "yes")
            choice("False", "no")
        }
    }

    override suspend fun execute(event: ChatInputCommandInteractionCreateEvent) {
        val response = event.interaction.deferPublicResponse()
        val verbose = event.interaction.command.strings["verbose"]!!
        val currentServer = BotManager.server

        if (currentServer == null) {
            response.respond { content = "Server is unavailable" }
            return
        }

        currentServer.execute {
            val playerList = currentServer.playerList
            var reseponse = "${playerList.players.size} players online:"
            when (verbose) {
                "yes" -> {
                    for (player in playerList.players) {
                        reseponse += "${player.name.string},"
                    }
                    CoroutineScope(Dispatchers.Default).launch {

                        response.respond { content = reseponse }
                    }
                }
                else -> {

                    CoroutineScope(Dispatchers.Default).launch {
                        response.respond { content = reseponse }
                    }
                }
            }
        }
    }
}