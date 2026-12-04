package edu.hitsz.network

import com.google.gson.Gson
import edu.hitsz.core.Difficulty
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.util.UUID

enum class PlayMode { SOLO, COOP }
data class ScoreRecord(
    val id: String = UUID.randomUUID().toString(), val player: String,
    val score: Int, val difficulty: Difficulty, val mode: PlayMode = PlayMode.SOLO,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun validate() {
        // Gson 反序列化不执行 Kotlin 主构造器，缺失字段仍需显式校验。
        requireNotNull(id); requireNotNull(player)
        require(id.length in 1..64 && player.isNotBlank() && player.length <= 24)
        require(score in 0..10_000_000 && timestamp > 0)
        requireNotNull(difficulty); requireNotNull(mode)
    }
}

interface RecordDAO {
    fun save(record: ScoreRecord)
    fun top(difficulty: Difficulty, mode: PlayMode): List<ScoreRecord>
    fun delete(id: String)
}

/** 同步接口只能在后台线程调用；所有连接都有超时，失败抛出异常由 UI 展示。 */
class LeaderboardClient(baseUrl: String) {
    private val base = baseUrl.trim().trimEnd('/').also {
        val uri = URI(it)
        require(uri.scheme in listOf("http", "https") && !uri.host.isNullOrBlank()) { "请输入 http(s) 服务地址" }
    }
    private val gson = Gson()
    fun submit(record: ScoreRecord) {
        record.validate()
        request("POST", "/scores", gson.toJson(record))
    }
    fun top(difficulty: Difficulty, mode: PlayMode): List<ScoreRecord> {
        val query = "?difficulty=${URLEncoder.encode(difficulty.name, "UTF-8")}&mode=${mode.name}"
        return gson.fromJson(request("GET", "/scores$query"), Array<ScoreRecord>::class.java).toList().onEach { it.validate() }
    }
    private fun request(method: String, path: String, body: String? = null): String {
        val connection = URI(base + path).toURL().openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 5_000; connection.readTimeout = 5_000
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            check(status in 200..299) { "排行榜服务返回 HTTP $status" }
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val result = StringBuilder()
                val buffer = CharArray(2048)
                while (true) {
                    val size = reader.read(buffer)
                    if (size < 0) break
                    check(result.length + size <= 64_000) { "排行榜响应过大" }
                    result.append(buffer, 0, size)
                }
                result.toString()
            }
        } finally { connection.disconnect() }
    }
}
