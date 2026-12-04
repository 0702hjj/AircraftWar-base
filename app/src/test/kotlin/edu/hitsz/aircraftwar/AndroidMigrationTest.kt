package edu.hitsz.aircraftwar

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import edu.hitsz.core.Difficulty
import edu.hitsz.core.GameEngine
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 使用 Android 8 与 15 的 JVM 模拟环境，覆盖资源与系统 API 兼容性。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 35])
@LooperMode(LooperMode.Mode.PAUSED)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AndroidMigrationTest {
    private fun children(view: View): List<View> = buildList {
        add(view)
        if (view is ViewGroup) repeat(view.childCount) { addAll(children(view.getChildAt(it))) }
    }
    @Test fun `菜单启动游戏绘制触摸与暂停恢复`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val activity = controller.get()
            val menu = children(activity.window.decorView)
            val start = menu.filterIsInstance<Button>().first { it.text == "开始单人游戏" }
            start.performClick()
            val game = children(activity.window.decorView).filterIsInstance<GameView>().single()
            game.measure(View.MeasureSpec.makeMeasureSpec(512, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(768, View.MeasureSpec.EXACTLY))
            game.layout(0, 0, 512, 768)
            val bitmap = Bitmap.createBitmap(512, 768, Bitmap.Config.ARGB_8888)
            game.draw(Canvas(bitmap)); assertNotEquals(0, bitmap.getPixel(256, 400))
            val preview = File("build/ui-preview/game-api${android.os.Build.VERSION.SDK_INT}.png")
            preview.parentFile?.mkdirs()
            preview.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            for ((action, x) in listOf(MotionEvent.ACTION_DOWN to 250f, MotionEvent.ACTION_MOVE to 300f, MotionEvent.ACTION_UP to 300f)) {
                val event = MotionEvent.obtain(0, 10, action, x, 650f, 0)
                assertTrue(game.onTouchEvent(event)); event.recycle()
            }
            assertTrue(game.togglePause()); assertTrue(game.paused)
            assertTrue(game.togglePause()); assertFalse(game.paused)
            controller.pause().stop().start().resume()
            // 显式推进显示帧，避免 JVM 模拟器中的无限帧回调影响测试时钟。
            game.doFrame(1_000_000_000)
            game.doFrame(1_040_000_000)
            game.draw(Canvas(bitmap))
        } finally { controller.pause().stop().destroy() }
    }
    @Test fun `结算只回调一次且资源可重复释放`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            var count = 0
            val engine = GameEngine(Difficulty.EASY)
            val view = GameView(controller.get(), null, Difficulty.EASY, null, 0, false) { count++ }
            val result = engine.snapshot().copy(gameOver = true)
            view.receiveSnapshot(result); view.receiveSnapshot(result)
            assertEquals(1, count)
            view.dispose(); view.dispose(); view.resume()
        } finally { controller.pause().stop().destroy() }
    }
}
