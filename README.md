# Reitsil Client 3.1.2

Minecraft Java 1.7.10 的客户端扩展，使用 Java 8、LaunchWrapper 1.12、ITweaker、ASM、LWJGL 2.9.1 和 OpenGL 2.1。无 Forge 运行时依赖。保留旧的 dev.qiyu 包名及资源路径，兼容 JNI 导出和字节码钩子。

## 安装和操作

见 [安装说明](installer/安装说明.txt)。选择 .minecraft 根目录，安装器会补齐原版和资源，按需下载 OptiFine E7 与独立的 Temurin 8，创建或更新 Reitsil 版本。手动安装可把 Reitsil-PCL2.zip 中的 versions 和 libraries 合并到已经安装原版 1.7.10 的 .minecraft 下。手动安装前请备份同名文件。安装器会处理备份与冲突，建议优先使用。

- 主界面、暂停菜单和右 Shift 共用同一个 Panel。支持卡片排序、搜索、分配置保存和独立的 HUD 编辑器。双键绑定在 Keybinds 中设置，模块自己的 Hotkey 可按 Delete 清除。默认左 Alt 控制 Freelook，H 控制 Chat。
- FPS、CPS、Keystrokes、Scoreboard、Potion Effects、Saturation、Combo Counter、Reach Display 等均可单独调节。Potion Counter 仅计原版喷溅型治疗 II，Soup Counter 统计蘑菇煲。Pearl Timer 可选消退条、等级或填充条，精度取决于服务器实际更新的经验值。经验条用于普通升级时请关闭计时。连击和距离由客户端估计。
- Multiplayer 有搜索、收藏、分组、最近使用和服务器配置关联，优先查询可见条目。Crosshair 的 Open pixel editor 提供画笔、擦除、镜像、撤销与预设。Customization 的皮肤与披风为本机预览和渲染，1.7.10 使用皮肤上半部的旧版布局。只有明确确认上传正版皮肤才会向账号提交修改。
- Performance 中距离和限流值为 0 时沿用原版。区块重建额度太低会延迟地形显示。卸载世界时清理渲染队列、世界引用和模糊缓存。Motion Blur 使用 FBO 与片段着色器。实际性能受硬件影响，未做长期堆测试或 Windows 帧率对比。
- Access Token 在主界面左上角。只使用自己的令牌。单令牌模式通过 HTTPS 读取 [Minecraft Profile](https://minecraft.wiki/w/Mojang_API#Query_player_profile)，Manual 只校验本地格式，Offline 可用于单人游戏。会话保留在内存，不将令牌写入配置。外部启动器日志和剪贴板历史由用户环境管理。

## 3.1.2 变化

- Toggle Sprint 的 “Resume after inventory” 沿用原开关配置。背包打开时遵守原版移动限制。关背包回到游戏时，若仍按着主前进键或备用前进键，则恢复前进并在原版条件允许时疾跑。松开前进键就不会恢复。

## 3.1.1 变化

- 资源包列表按文件索引复用未变化的条目，保留原版文件筛选及排序。大封面只在列表中使用缩略图，不修改资源包文件。
- 修复 OptiFine E7 下其他玩家手持物品的附魔光效绕过 Glint 设置的问题。

## 3.1 变化

- 修复游戏内面板和开关在开启背面剔除时消失的问题，绘制完成后恢复 OpenGL 状态。
- 四列功能卡片和配置页共用 ON / OFF 开关状态。点击卡片主体进入设置，点击开关单独启停。
- 配置页使用原版按钮和滑块，文字带阴影。搜索框有独立边框，输入时边框高亮，清空按钮单独显示。
- 暂停菜单的 Client Settings 放在 Achievements 和 Options 之间，与 Back to Game 同宽。

## 3.0 变化

- 使用统一图标与细线银紫界面，设置页每行四张卡片，支持滚动。Customization 支持按玩家名获取皮肤和三列披风库，可批量添加本地 PNG、预览、应用、收藏、改名和删除。未附带官方披风。
- Potion Effects 整合背包效果与保持背包居中。Chat 整合透明背景与隐藏模式。快速 F11 常开。
- 新增 Full Bright、Time Changer、Weather Changer、Particles、Glint、Fire Overlay。相关效果只在客户端生效。
- Nick Hider 绘制和宽度测量使用同一替换名。Freelook 修正名牌方向。Crosshair 默认使用原版反色。连续调整界面尺寸时合并设置保存及部分渲染资源重建。

## 构建

JDK 8、curl 和 Gradle 7.6.4，仓库附 Gradle Wrapper。设置 JAVA_HOME 和 PATH 后执行 package.bat 或 ./package.sh。首次需联网，缓存齐全后可传 --offline。详见 [项目结构](项目结构.md)。

1. prepareVanilla 通过 tools/dependencies.lock 和原版清单验证依赖及 1.7.10 客户端。原版 SHA-1 为 e80d9b3bf5085002218d4be59e668bac718abbc6。
2. deobf 使用 tools/Remap.java、joined.srg 和 MCP stable 12 生成 build/vanilla-dev.jar。Forge Maven 仅提供构建时映射数据。
3. reobf 解析继承关系，把游戏类引用、字段、方法及覆写方法映射回 Notch 名，生成 build/libs/Reitsil-3.1.2.jar。不要分发开发 JAR。
4. pcl 在 verifyClient 通过后使用 pcl/Reitsil.json 生成 build/distributions/Reitsil-PCL2.zip 和引用 OptiFine E7 的 Reitsil-PCL2-OptiFine.zip。继承 1.7.10，入口为 net.minecraft.launchwrapper.Launch，参数含 --tweakClass dev.qiyu.launch.Tweaker。
5. Windows x64 DLL 已附带，可用 MinGW-w64 在打包前执行 bash src/main/native/build.sh 重建。安装器在 Linux 上使用 mono-devel、ImageMagick、unzip、sha256sum 及 Python 3。构建限定使用 .NET Framework 4.5 参考程序集，可用 FRAMEWORK45_REFS 指定 4.5-api 目录。依次运行 installer/build.sh、installer/test.sh、python3 tools/release.py，最终结果在 build/distributions。

## 验证

- ./gradlew verifyClient 在 Java 8 上以 -Xverify:all 检查生产引用和 34 个变换后的类。覆盖材质包增删与替换、配置、按键、点击时间、昵称遮盖、PNG 和会话处理。
- Linux 上运行 tools/smoke.sh --natives-only 后执行 MESA_GL_VERSION_OVERRIDE=2.1 xvfb-run -a ./gradlew glCheck。本次通过混合、窗口缩放及 200 轮状态检查。
- 在 Linux 图形桌面运行 tools/smoke.sh 可使用独立模拟会话启动游戏。通过 OPTIFINE_JAR 指定 E7 文件可检查 OptiFine 兼容性。
- installer/test.sh 检查中文及空格路径、重复安装、备份、回滚和校验。首次需联网，REITSIL_FIXTURE 可指向已有的完整 1.7.10 目录，OPTIFINE_JAR 可指定已下载的 E7 文件。
- 安装器在 Mono 下测试文件操作。Windows、PCL2 实际启动、显卡驱动、联网账号与真实服务器需要在目标设备验证。
