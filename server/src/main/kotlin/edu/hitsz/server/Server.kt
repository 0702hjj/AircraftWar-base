package edu.hitsz.server

import com.google.gson.Gson
import com.sun.net.httpserver.HttpServer
import edu.hitsz.core.Difficulty
import edu.hitsz.network.FileRecordDAO
import edu.hitsz.network.PlayMode
import edu.hitsz.network.ScoreRecord
import java.io.File
import java.net.InetSocketAddress
import java.util.concurrent.Executors

/** 可部署的练习服务，文件持久化；端口 0 供集成测试分配空闲端口。 */
class RankingServer(port: Int = 8080, file: File = File("server-data/scores.json")) : AutoCloseable {
    private val gson = Gson()
    private val dao = FileRecordDAO(file)
    private val executor = Executors.newFixedThreadPool(4)
    private val server = HttpServer.create(InetSocketAddress(port), 0)
    val port get() = server.address.port
    init {
        server.executor = executor
        server.createContext("/scores") { exchange ->
            var status = 200
            val response = try {
                require(exchange.requestURI.path == "/scores") { "未知路径" }
                when (exchange.requestMethod) {
                    "GET" -> {
                        val query = exchange.requestURI.rawQuery.orEmpty().split('&')
                            .mapNotNull { it.split('=', limit = 2).takeIf { p -> p.size == 2 }?.let { p -> p[0] to p[1] } }.toMap()
                        gson.toJson(dao.top(Difficulty.valueOf(query["difficulty"] ?: "NORMAL"), PlayMode.valueOf(query["mode"] ?: "SOLO")))
                    }
                    "POST" -> {
                        val bytes = exchange.requestBody.use { it.readNBytes(4097) }
                        require(bytes.size <= 4096) { "成绩消息过大" }
                        val record = requireNotNull(gson.fromJson(String(bytes, Charsets.UTF_8), ScoreRecord::class.java))
                        record.validate(); dao.save(record)
                        status = 201
                        "{\"saved\":true}"
                    }
                    else -> { status = 405; "{\"error\":\"method not allowed\"}" }
                }
            } catch (error: IllegalArgumentException) {
                status = 400; gson.toJson(mapOf("error" to "无效参数"))
            } catch (error: com.google.gson.JsonParseException) {
                status = 400; gson.toJson(mapOf("error" to "无效 JSON"))
            } catch (error: Exception) {
                status = 500; gson.toJson(mapOf("error" to "存储或请求处理失败"))
            }
            val bytes = response.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.set("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }; exchange.close()
        }
    }
    fun start() { server.start() }
    override fun close() { server.stop(0); executor.shutdownNow() }
}

fun main(args: Array<String>) {
    val server = RankingServer(args.getOrNull(0)?.toInt() ?: 8080,
        File(args.getOrNull(1) ?: "server-data/scores.json"))
    Runtime.getRuntime().addShutdownHook(Thread { server.close() })
    server.start()
    println("排行榜服务已启动：0.0.0.0:${server.port}/scores")
}
