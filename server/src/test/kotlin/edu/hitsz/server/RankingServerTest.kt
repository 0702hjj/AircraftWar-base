package edu.hitsz.server

import edu.hitsz.core.Difficulty
import edu.hitsz.network.*
import org.junit.Assert.*
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files

class RankingServerTest {
    @Test fun `HTTP上传查询去重与服务重启持久化`() {
        val file = Files.createTempDirectory("aircraft-http-test").resolve("scores.json").toFile()
        val record = ScoreRecord(player = "中文名字", score = 260, difficulty = Difficulty.HARD)
        try {
            RankingServer(0, file).use { server ->
                server.start()
                val client = LeaderboardClient("http://127.0.0.1:${server.port}")
                client.submit(record); client.submit(record)
                assertEquals(listOf(record), client.top(Difficulty.HARD, PlayMode.SOLO))
                assertTrue(client.top(Difficulty.HARD, PlayMode.COOP).isEmpty())
                val connection = URI("http://127.0.0.1:${server.port}/scores").toURL().openConnection() as HttpURLConnection
                connection.requestMethod = "POST"; connection.doOutput = true
                connection.outputStream.use { it.write("{}".toByteArray()) }
                assertEquals(400, connection.responseCode); connection.disconnect()
            }
            RankingServer(0, file).use { server ->
                server.start()
                assertEquals(listOf(record), LeaderboardClient("http://127.0.0.1:${server.port}").top(Difficulty.HARD, PlayMode.SOLO))
            }
        } finally { file.parentFile.deleteRecursively() }
    }
    @Test fun `HTTP不支持的方法与非法难度返回明确错误`() {
        val file = Files.createTempDirectory("aircraft-http-errors").resolve("scores.json").toFile()
        try {
            RankingServer(0, file).use { server ->
                server.start()
                for ((method, path, status) in listOf(Triple("DELETE", "/scores", 405), Triple("GET", "/scores?difficulty=BOGUS", 400))) {
                    val connection = URI("http://127.0.0.1:${server.port}$path").toURL().openConnection() as HttpURLConnection
                    connection.requestMethod = method
                    assertEquals(status, connection.responseCode); connection.disconnect()
                }
            }
        } finally { file.parentFile.deleteRecursively() }
    }
}
