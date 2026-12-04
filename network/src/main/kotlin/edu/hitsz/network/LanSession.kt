package edu.hitsz.network

import com.google.gson.Gson
import edu.hitsz.core.GameSnapshot
import edu.hitsz.core.Sprite
import edu.hitsz.core.World
import java.io.BufferedReader
import java.io.Closeable
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

data class PlayerInput(val sequence: Long, val x: Float, val y: Float) {
    fun validate() { require(sequence >= 0 && x.isFinite() && y.isFinite()); require(x in 0f..World.WIDTH && y in 0f..World.HEIGHT) }
}
private data class Packet(val type: String, val version: Int = 1, val input: PlayerInput? = null, val snapshot: GameSnapshot? = null)

/** 主机唯一计算世界；客机只发送坐标，不能通过协议改血量或加分。 */
class LanSession(
    val isHost: Boolean, private val address: String = "", private val port: Int = DEFAULT_PORT,
    private val listener: Listener
) : Closeable {
    interface Listener {
        fun onListening() {} // 主机 bind 成功；默认空实现，UI 无需处理。
        fun onConnected()
        fun onInput(input: PlayerInput)
        fun onSnapshot(snapshot: GameSnapshot)
        fun onDisconnected(reason: String)
    }
    companion object { const val DEFAULT_PORT = 8989 }
    private val gson = Gson()
    private val closed = AtomicBoolean(false)
    private val started = AtomicBoolean(false)
    private val latest = AtomicReference<Packet?>(null)
    private val executor = Executors.newFixedThreadPool(2)
    @Volatile private var server: ServerSocket? = null
    @Volatile private var socket: Socket? = null
    fun start() {
        check(started.compareAndSet(false, true))
        executor.execute {
            try {
                val connected = if (isHost) {
                    val listening = ServerSocket()
                    server = listening
                    if (closed.get()) { listening.close(); return@execute }
                    listening.reuseAddress = true; listening.bind(InetSocketAddress(port)); listening.soTimeout = 60_000
                    listener.onListening()
                    listening.accept().also { listening.close() }
                } else {
                    Socket().also { socket = it; it.connect(InetSocketAddress(address, port), 5_000) }
                }
                socket = connected
                if (closed.get()) { connected.close(); return@execute }
                connected.tcpNoDelay = true; connected.soTimeout = 15_000
                val writer = connected.getOutputStream().bufferedWriter(Charsets.UTF_8)
                val reader = connected.getInputStream().bufferedReader(Charsets.UTF_8)
                writer.write(gson.toJson(Packet("HELLO"))); writer.newLine(); writer.flush()
                val hello = gson.fromJson(readLine(reader), Packet::class.java)
                require(hello.type == "HELLO" && hello.version == 1) { "联机协议版本不一致" }
                listener.onConnected()
                executor.execute {
                    try {
                        while (!closed.get()) {
                            writer.write(gson.toJson(latest.get() ?: Packet("HEARTBEAT")))
                            writer.newLine(); writer.flush()
                            Thread.sleep(100)
                        }
                    } catch (error: Exception) { fail(error) }
                }
                var lastSequence = -1L
                var lastFrame = -1L
                while (!closed.get()) {
                    val packet = gson.fromJson(readLine(reader), Packet::class.java)
                    require(packet.version == 1)
                    when (packet.type) {
                        "HEARTBEAT" -> Unit
                        "INPUT" -> {
                            require(isHost)
                            val input = requireNotNull(packet.input).also { it.validate() }
                            if (input.sequence > lastSequence) { lastSequence = input.sequence; listener.onInput(input) }
                        }
                        "STATE" -> {
                            require(!isHost)
                            val state = requireNotNull(packet.snapshot)
                            require(state.frame >= 0 && state.score >= 0 && state.objects.size <= 1000)
                            requireNotNull(state.difficulty)
                            require(state.objects.count { it.sprite == Sprite.HERO } == 2)
                            state.objects.forEach {
                                requireNotNull(it.sprite); require(it.x.isFinite() && it.y.isFinite())
                                require(it.hp >= 0)
                            }
                            if (state.frame >= lastFrame) { lastFrame = state.frame; listener.onSnapshot(state) }
                        }
                        else -> error("未知联机消息")
                    }
                }
            } catch (error: Exception) { fail(error) }
        }
    }
    fun sendInput(input: PlayerInput) { check(!isHost); input.validate(); latest.set(Packet("INPUT", input = input)) }
    fun sendSnapshot(snapshot: GameSnapshot) { check(isHost); latest.set(Packet("STATE", snapshot = snapshot)) }
    private fun fail(error: Exception) {
        if (closed.compareAndSet(false, true)) {
            release()
            listener.onDisconnected(error.message ?: "联机连接已断开")
        }
    }
    private fun release() {
        runCatching { socket?.close() }; runCatching { server?.close() }; executor.shutdownNow()
    }
    override fun close() { closed.set(true); release() }
    private fun readLine(reader: BufferedReader): String {
        val result = StringBuilder()
        while (true) {
            val char = reader.read()
            check(char != -1) { "对方已离开房间" }
            if (char == '\n'.code) return result.toString()
            require(result.length < 64_000) { "联机消息过大" }
            result.append(char.toChar())
        }
    }
}
