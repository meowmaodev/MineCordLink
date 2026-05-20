package mmdev.minecord.minecraft

import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse


object MojangService {
    private val httpClient = HttpClient.newHttpClient()

    suspend fun getUuidFromIGN(username: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://api.mojang.com/users/profiles/minecraft/$username"
            val request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build()

            val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())

            if (response.statusCode() == 200) {
                val json = JsonParser.parseString(response.body())
                val obj = json.asJsonObject

                obj.get("id").asString
            } else {
                null
            }
        }.getOrNull()
    }

    suspend fun getIGNFromUUID(Uuid: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://sessionserver.mojang.com/session/minecraft/profile/$Uuid"
            val request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build()

            val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())

            if (response.statusCode() == 200) {
                val json = JsonParser.parseString(response.body())
                val obj = json.asJsonObject

                obj.get("name").asString
            } else {
                null
            }
        }.getOrNull()
    }
}