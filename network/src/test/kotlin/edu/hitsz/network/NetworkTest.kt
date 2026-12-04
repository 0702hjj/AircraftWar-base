package edu.hitsz.network

import edu.hitsz.core.*
import org.junit.Assert.*
import org.junit.Test
import java.net.ServerSocket
import java.net.Socket
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class NetworkTest {
    @Test fun `成绩去重持久化难度与合作分榜删除`() {
        val file = Files.createTempDirectory("aircraft-record-test").resolve("scores.json").toFile()
        try {
            val dao = FileRecordDAO(file)
            val record = ScoreRecord(player = "飞行员", score = 100, difficulty = Difficulty.EASY)
            dao.save(record); dao.save(record)
            dao.save(ScoreRecord(player = "队友", score = 999, difficulty = Difficulty.EASY, mode = PlayMode.COOP))
            dao.save(ScoreRecord(player = "普通", score = 500, difficulty = Difficulty.NORMAL))
            assertEquals(listOf(record), FileRecordDAO(file).top(Difficulty.EASY, PlayMode.SOLO))
            dao.delete(record.id); assertTrue(dao.top(Difficulty.EASY, PlayMode.SOLO).isEmpty())
        } finally { file.parentFile.deleteRecursively() }
    }
    @Test fun `排行榜只取最高十分并拒绝非法成绩`() {
        val file = Files.createTempDirectory("aircraft-top-test").resolve("scores.json").toFile()
        try {
            val dao = FileRecordDAO(file)
            repeat(15) { dao.save(ScoreRecord(player = "玩家$it", score = it, difficulty = Difficulty.NORMAL)) }
            assertEquals((14 downTo 5).toList(), dao.top(Difficulty.NORMAL, PlayMode.SOLO).map { it.score })
            assertThrows(IllegalArgumentException::class.java) { dao.save(ScoreRecord(player = "", score = -1, difficulty = Difficulty.EASY)) }
        } finally { file.parentFile.deleteRecursively() }
    }
    @Test fun `TCP握手输入快照和断开真实往返`() {
        val port = ServerSocket(0).use { it.localPort }
        val connected = CountDownLatch(2); val inputReceived = CountDownLatch(1)
        val stateReceived = CountDownLatch(1); val disconnected = CountDownLatch(1)
        val listening = CountDownLatch(1)
        val failure = AtomicReference<String?>()
        val actualInput = AtomicReference<PlayerInput?>(); val actualState = AtomicReference<GameSnapshot?>()
        fun listener(host: Boolean) = object : LanSession.Listener {
            override fun onListening() { listening.countDown() }
            override fun onConnected() { connected.countDown() }
            override fun onInput(input: PlayerInput) { actualInput.set(input); inputReceived.countDown() }
            override fun onSnapshot(snapshot: GameSnapshot) { actualState.set(snapshot); stateReceived.countDown() }
            override fun onDisconnected(reason: String) { if (host) disconnected.countDown() else failure.set(reason) }
        }
        val host = LanSession(true, port = port, listener = listener(true))
        val client = LanSession(false, "127.0.0.1", port, listener(false))
        try {
            host.start()
            assertTrue(listening.await(5, TimeUnit.SECONDS))
            client.start()
            assertTrue(failure.get(), connected.await(5, TimeUnit.SECONDS))
            val input = PlayerInput(1, 120f, 600f); client.sendInput(input)
            assertTrue(inputReceived.await(5, TimeUnit.SECONDS)); assertEquals(input, actualInput.get())
            val engine = GameEngine(Difficulty.NORMAL, 2)
            engine.moveHero(1, actualInput.get()!!.x, actualInput.get()!!.y)
            repeat(25) { engine.step() }
            val state = engine.snapshot(); host.sendSnapshot(state)
            assertTrue(stateReceived.await(5, TimeUnit.SECONDS)); assertEquals(state, actualState.get())
            assertTrue(actualState.get()!!.objects.any { it.sprite == Sprite.HERO_BULLET })
            assertEquals(120f, actualState.get()!!.objects.first { it.player == 1 && it.sprite == Sprite.HERO }.x)
            client.close(); assertTrue(disconnected.await(5, TimeUnit.SECONDS))
        } finally { client.close(); host.close() }
    }
    @Test fun `输入拒绝NaN与画布外坐标`() {
        assertThrows(IllegalArgumentException::class.java) { PlayerInput(1, Float.NaN, 0f).validate() }
        assertThrows(IllegalArgumentException::class.java) { PlayerInput(1, 999f, 0f).validate() }
    }
    @Test fun `协议非法坐标会断开连接而不是进入模型`() {
        val listening = CountDownLatch(1); val disconnected = CountDownLatch(1)
        val port = ServerSocket(0).use { it.localPort }
        val host = LanSession(true, port = port, listener = object : LanSession.Listener {
            override fun onListening() { listening.countDown() }
            override fun onConnected() {}
            override fun onInput(input: PlayerInput) { fail("非法输入不应回调") }
            override fun onSnapshot(snapshot: GameSnapshot) {}
            override fun onDisconnected(reason: String) { disconnected.countDown() }
        })
        try {
            host.start(); assertTrue(listening.await(5, TimeUnit.SECONDS))
            Socket("127.0.0.1", port).use { socket ->
                socket.soTimeout = 5000
                val writer = socket.getOutputStream().bufferedWriter()
                writer.write("{\"type\":\"HELLO\",\"version\":1}\n"); writer.flush()
                socket.getInputStream().bufferedReader().readLine()
                writer.write("{\"type\":\"INPUT\",\"version\":1,\"input\":{\"sequence\":1,\"x\":9999,\"y\":0}}\n"); writer.flush()
                assertTrue(disconnected.await(5, TimeUnit.SECONDS))
            }
        } finally { host.close() }
    }
}
