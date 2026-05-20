package mmdev.minecord.config

import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import net.fabricmc.loader.api.FabricLoader
import java.io.File
import java.nio.file.Files

object WhitelistDatabase {
    private val file: File = FabricLoader.getInstance().configDir.resolve("minecord_whitelists.json").toFile()
    private val gson = GsonBuilder().setPrettyPrinting().create()

    private var linkMap: MutableMap<String, String> = mutableMapOf()

    init {
        load()
    }

    @Synchronized
    fun linkUser(uuid: String, discordId: String) {
        linkMap[uuid] = discordId
        save()
    }

    @Synchronized
    fun unlinkUser(uuid: String) : String? {
        val rem = linkMap.remove(uuid)
        save()
        return rem
    }

    fun getDiscordId(mojangUuid: String): String? {
        return linkMap[mojangUuid]
    }

    fun getUuidFromDiscord(discordId: String): String? {
        return linkMap.entries.firstOrNull { it.value == discordId }?.key
    }

    private fun load() {
        runCatching {
            if (file.exists()) {
                val reader = Files.newBufferedReader(file.toPath())
                val type = object : TypeToken<MutableMap<String, String>>() {}.type
                linkMap = gson.fromJson(reader, type) ?: mutableMapOf()
                reader.close()
            }
        }.onFailure {
            println("[MineCordLink] Failure loading Whitelist Database!")
            linkMap = mutableMapOf()
        }
    }

    private fun save() {
        runCatching {
            if (!file.exists()) {
                file.parentFile.mkdirs()
            }
            val writer = Files.newBufferedWriter(file.toPath())
            gson.toJson(linkMap, writer)
            writer.close()
        }.onFailure { _ ->
            println("[MineCordLink] Failure saving Whitelist Database!")
        }
    }
}