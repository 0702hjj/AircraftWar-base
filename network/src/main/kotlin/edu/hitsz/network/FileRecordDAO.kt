package edu.hitsz.network

import com.google.gson.Gson
import edu.hitsz.core.Difficulty
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Android 私有目录和 JVM 服务端共用；临时文件+原子替换，重试按 id 去重。 */
class FileRecordDAO(private val file: File) : RecordDAO {
    private val gson = Gson()
    private fun load(): MutableList<ScoreRecord> {
        if (!file.exists()) return mutableListOf()
        return gson.fromJson(file.readText(), Array<ScoreRecord>::class.java).toMutableList().onEach { it.validate() }
    }
    private fun persist(records: List<ScoreRecord>) {
        file.absoluteFile.parentFile.mkdirs()
        val temporary = File(file.absolutePath + ".tmp")
        temporary.writeText(gson.toJson(records))
        Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }
    @Synchronized override fun save(record: ScoreRecord) {
        record.validate()
        val records = load()
        if (records.none { it.id == record.id }) { records += record; persist(records) }
    }
    @Synchronized override fun top(difficulty: Difficulty, mode: PlayMode) = load()
        .filter { it.difficulty == difficulty && it.mode == mode }
        .sortedWith(compareByDescending<ScoreRecord> { it.score }.thenBy { it.timestamp }).take(10)
    @Synchronized override fun delete(id: String) { persist(load().filter { it.id != id }) }
}
