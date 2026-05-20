package mmdev.minecord.config

import com.google.gson.GsonBuilder
import net.fabricmc.loader.api.FabricLoader
import java.io.File

object ConfigManager {
    private val gson = GsonBuilder().setPrettyPrinting().create()

    private val configFile: File = FabricLoader.getInstance().configDir.resolve("minecordlink.json").toFile()

    lateinit var current: ModConfig
        private set

    fun load() {
        if (!configFile.exists()) {
            println("[MineCordLink] Config file does not exist! Creating new config file!")
            current = ModConfig()
            save()
            return
        }

        runCatching {
            configFile.bufferedReader().use { reader ->
                current = gson.fromJson(reader, ModConfig::class.java) ?: ModConfig()
            }
        }.onFailure { _ ->
            println("[MineCordLink] Failure loading config files.")
            current = ModConfig()
        }
    }

    fun save() {
        runCatching {
            configFile.parentFile?.mkdirs()
            configFile.bufferedWriter().use { writer ->
                gson.toJson(current, writer)
            }
        }.onFailure { _ ->
            println("[MineCordLink] Failure saving config files.")
        }
    }
}