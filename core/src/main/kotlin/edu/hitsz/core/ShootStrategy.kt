package edu.hitsz.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun interface ShootStrategy { fun shoot(aircraft: Aircraft): List<Bullet> }

private fun Aircraft.bullet(x: Float, y: Float, vx: Float, vy: Float) =
    Bullet(x, y, vx, vy, power, (this as? HeroAircraft)?.player ?: -1)

/** 无状态策略用 object；Java 的 new DirectShoot() 变成直接使用 DirectShoot。 */
object DirectShoot : ShootStrategy {
    override fun shoot(aircraft: Aircraft) = with(aircraft) {
        List(shootNum) { i -> bullet(x + (i * 2 - shootNum + 1) * 10, y + direction * 2,
            0f, speedY + direction * 5) }
    }
}
object ScatterShoot : ShootStrategy {
    override fun shoot(aircraft: Aircraft) = with(aircraft) {
        val count = if (shootNum < 3) 5 else shootNum
        List(count) { i ->
            val offset = i * 2 - count + 1
            bullet(x + offset * 10, y + direction * 2, offset.toFloat(), speedY + direction * 5)
        }
    }
}
object LoopShoot : ShootStrategy {
    override fun shoot(aircraft: Aircraft) = with(aircraft) {
        val count = if (shootNum < 20) 12 else shootNum
        List(count) { i ->
            val angle = i * 2 * PI / count
            bullet(x + (20 * cos(angle)).toFloat(), y + (20 * sin(angle)).toFloat(),
                (5 * cos(angle - PI / 4)).toFloat(), (5 * sin(angle - PI / 4)).toFloat())
        }
    }
}
