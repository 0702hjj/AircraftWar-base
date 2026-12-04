# 飞机大战 · Kotlin / Android

在原 Java Swing 工程旁新增 Kotlin Android 实现。原来的 `src/`、`test/` 和课程类图保留，便于对照阅读。

| 模块 | 职责 |
| --- | --- |
| `core` | 纯 Kotlin 游戏逻辑：战机、子弹、碰撞、三档难度、五种道具、射击策略 |
| `app` | Android Canvas 绘图、触摸移动、生命周期、音乐音效和菜单结算 |
| `network` | HTTP 排行榜客户端、文件 DAO、TCP 局域网合作协议 |
| `server` | Kotlin JVM 排行榜服务端，JSON 文件持久化 |

使用 Android Studio 打开仓库根目录，选择 `app` 运行。环境要求：JDK 17 或 21、Android SDK 35、Gradle 8.9（已提供 Wrapper），支持 Android 8.0（API 26）及以上。

```bash
./gradlew :core:test :network:test :server:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease
```

如果终端默认 Java 为 11，可指定 Android Studio 自带的 JDK：

```bash
export JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'
./gradlew :app:assembleDebug
```

APK 输出到 `app/build/outputs/apk/debug/` 与 `app/build/outputs/apk/release/`。Release 使用本机 **debug 密钥演示签名**，适合练习安装；正式分发应配置自己的 release 密钥。

启动排行榜服务：

```bash
./gradlew :server:run --args='8080'
```

App 中默认服务地址为 `http://10.0.2.2:8080`，用于模拟器访问电脑。真机填 `http://电脑局域网IP:8080`。可自行将服务部署到服务器后填写对应地址；当前工程没有预置线上服务。服务默认数据目录是 `server/server-data/`（Gradle run 工作目录为 server），也可用第二个参数指定数据文件的绝对路径。

局域网合作：两台手机加入同一 Wi-Fi，主机创建房间，客机输入主机手机的 Wi-Fi IP，TCP 端口为 8989。主机决定难度，双方共享分数，任一战机死亡即结算；合作排行榜与单人排行榜分开。路由器需要允许设备互访。进入后台或离开游戏会关闭房间。

类图与联机时序图见 `uml/kotlin_core.puml`、`uml/kotlin_android_network.puml`、`uml/kotlin_lan_sequence.puml`，附有 PNG 和 SVG。详细中文学习指南和本次验证记录保存在本机 `docs/local/`；需求文件与本地学习材料通过 `.gitignore` 排除。

HTTP 接口：`GET /scores?difficulty=EASY|NORMAL|HARD&mode=SOLO|COOP` 返回 Top10；`POST /scores` 上传 `ScoreRecord` JSON，按 `id` 去重。该服务用于学习，暂未加入账号认证、防作弊与生产级数据库。
