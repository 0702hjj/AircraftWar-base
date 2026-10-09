package edu.hitsz.aircraft;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.shoot.DirectShoot;
import edu.hitsz.shoot.ScatterShoot;
import org.junit.jupiter.api.*;

import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HeroAircraft 单元测试（JUnit 5）
 * 测试核心功能：单例、定时策略、reset 行为
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class HeroAircraftTest {

    private static final int LOC_X = 200;
    private static final int LOC_Y = 500;
    private static final int SPEED_X = 0;
    private static final int SPEED_Y = 0;
    private static final int HP = 100;

    // 辅助方法：重置单例状态（用于测试隔离）
    private static void resetSingleton() throws Exception {
        Field instanceField = HeroAircraft.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        instanceField.set(null, null);
    }

    @BeforeEach
    void setUp() throws Exception {
        // 每次测试前确保单例为 null，以便 getInstance 重新创建
        resetSingleton();
    }

    @AfterAll
    static void cleanUp() throws Exception {
        // 测试结束后清理单例，避免影响其他测试
        resetSingleton();
    }

    // ==================== 功能1：单例正确性 ====================
    @Test
    @DisplayName("单例测试：多次获取对象为同一实例")
    void testSingleton() {
        HeroAircraft hero1 = HeroAircraft.getInstance(LOC_X, LOC_Y, SPEED_X, SPEED_Y, HP);
        HeroAircraft hero2 = HeroAircraft.getInstance(100, 100, 1, 1, 50);
        // 两次获取应该是同一个对象，且第二次的参数不会改变已有实例的初始属性
        assertSame(hero1, hero2);
        // 验证位置、血量并未被第二次调用影响（可通过 reset 测试，这里简单证明是同一引用）
        assertEquals(LOC_X, hero1.getLocationX());
        assertEquals(LOC_Y, hero1.getLocationY());
    }

    // ==================== 功能2：定时射击策略切换 ====================
    @Test
    @DisplayName("定时策略：设置散射策略后，持续期间生效，到期后恢复直射策略")
    void testTimedShootStrategy() throws Exception {
        HeroAircraft hero = HeroAircraft.getInstance(LOC_X, LOC_Y, SPEED_X, SPEED_Y, HP);

        // 初始策略为 DirectShoot，子弹数量应为 getShootNum() = 1
        List<BaseBullet> bullets = hero.shoot();
        assertEquals(1, bullets.size(), "初始默认直射策略应产生1发子弹");

        // 设置定时散射策略，持续 1 秒
        hero.setTimedShootStrategy(new ScatterShoot(), 1);

        // 立即射击，此时应为散射策略，子弹数量 >=3（ScatterShoot 至少 5 发）
        bullets = hero.shoot();
        assertTrue(bullets.size() >= 3, "散射策略应产生多枚子弹（>=3）");

        // 等待 1.2 秒，确保定时任务完成并恢复为 DirectShoot
        Thread.sleep(1200);

        // 再次射击，应恢复为原始 DirectShoot，子弹数量为 1
        bullets = hero.shoot();
        assertEquals(1, bullets.size(), "定时结束后应恢复为直射策略（1发子弹）");
    }

    // ==================== 功能3：reset 方法行为验证 ====================
    @Test
    @DisplayName("reset测试：重置位置、血量，并取消定时策略任务，恢复为默认直射策略")
    void testReset() throws Exception {
        HeroAircraft hero = HeroAircraft.getInstance(LOC_X, LOC_Y, SPEED_X, SPEED_Y, HP);

        // 先设置定时策略（例如散射，持续 5 秒），然后立即 reset
        hero.setTimedShootStrategy(new ScatterShoot(), 5);
        int newX = 300;
        int newY = 400;
        hero.reset(newX, newY);

        // 检查位置重置
        assertEquals(newX, hero.getLocationX());
        assertEquals(newY, hero.getLocationY());

        // 检查血量恢复为满血（maxHp 未变，hp 应等于 maxHp）
        assertEquals(hero.getMaxHp(), hero.getHp(), "血量应恢复为最大值");

        // 检查策略是否重置为 DirectShoot（子弹数量为1）
        List<BaseBullet> bullets = hero.shoot();
        assertEquals(1, bullets.size(), "reset后应使用默认直射策略");

        // 进一步验证：等待 1 秒后策略依然为 DirectShoot (定时任务应已被取消)
        Thread.sleep(1000);
        bullets = hero.shoot();
        assertEquals(1, bullets.size(), "reset取消定时任务后，1秒后策略仍为直射");
    }
}