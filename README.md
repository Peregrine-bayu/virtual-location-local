# Virtual Location Local 3.4

面向 Android 的无 Root 虚拟定位与跨系统胶囊测试工具。工程按用户给定的包名和版本号构建，不依赖 Gradle、Google Play Services、广告、计费或第三方定位 SDK。

- 包名：`com.hopefactory2021.fakegpslocation`
- versionCode：`20261240`
- versionName：`Local 3.4`
- minSdk：23
- targetSdk：37
- 产物：[outputs/VirtualLocationLocal-3.4-refined.apk](outputs/VirtualLocationLocal-3.4-refined.apk)
- GitHub：<https://github.com/Peregrine-bayu/virtual-location-local>

## 功能

- 全幅道路/卫星地图，国内 GCJ-02 与 WGS-84 自动转换
- Google Maps 优先的自适应多源瓦片：Google → 高德 → 腾讯 → Esri → OSM；
  连续失败自动指数退避冷却，Google 2.8s 未响应即回退，网络恢复或设置页可重试
- 地图选点、地点搜索、坐标输入、反向地理编码
- 收藏、最近位置、路线保存和本地 JSON 导出
- 固定位置、直线/道路路线、循环路线、速度控制
- 持续前台服务、provider 注入校验、进程被杀后的粘性恢复
- 定位守护：强力模式每 0.5s、标准模式每 1s 重注入；每次写入前巡检 mock 标记与坐标漂移，
  监听系统定位开关/Provider 变化并重建，Diagnostics 展示守护模式与纠偏次数
- 定位引擎使用 generation 隔离的 Handler 任务、并发安全 Provider 列表和 Provider 锁；
  停止/重启/销毁时不会因 handler 置空或旧 tick 回写而崩溃或污染状态
- 打开应用不再自动启动定位；被系统中断时显示 Paused，必须由用户点击开始
- Android 7.0+ Quick Settings 磁贴：Android 13+ 设置页一键请求添加，旧版在快捷设置
  编辑页手动添加；磁贴直接使用上次选定位置，点按启动、再点停止，正常退出任务或划掉
  最近任务后仍可直达
- Android 14+ 磁贴直接以 `specialUse` 前台服务启动/停止，无 Activity 过渡和闪屏；
  Android 11–13 保留无界面透明桥接 Activity 获得短暂 TOP 状态
- 米制悬浮摇杆，支持拖动、关闭和步行/跑步/驾车速度档位
- 权限、模拟位置应用、定位开关、电池限制、悬浮窗和引擎状态诊断
- 默认跟随系统语言，可切换 System / 中文 / English
- 公里/英里、道路/卫星图层、深色模式、系统字号与安全区适配
- 自有渐变蓝环形定位 Logo，覆盖自适应/圆形/单色图标、全密度 PNG、通知、Splash、
  `android:logo`、应用顶栏和设置 About；自适应图标拆分为全幅渐变背景和 46% 画布的
  前景定位标，视觉占比与 Google Maps 2025 图标一致，不再顶满蓝色框
- 开屏按本机 Google Maps 26.50 的 2025/2026 Splash 结构重做：浅色纯白、深色 `#131314`，
  独立蓝色渐变定位标为 72dp 画布、约 66dp 可视高度，不再使用整屏品牌蓝或方形图标底；
  Android 12+ 与旧系统同源，并衔接深色 WebView 首帧
- 独立圆形地图工具、透明胶囊搜索/路线栏、高模糊 Sheet 与可拖拽关闭回弹
- 底部 Liquid Glass 胶囊可拖动，使用速度拉伸、连续图标邻近、方向高光和惯性弹簧
- 全界面 Liquid Glass 4.0：地图状态胶囊、搜索、路线工具、悬浮底部卡片、圆形地图按钮、
  底部透镜导航、Sheet、设置、搜索列表和诊断卡统一使用半透明折射模糊、渐变内高光与
  镜面边缘；亮色/暗色、桌面与 320px 小屏全部适配
- Liquid Glass 4.1 交互精修：按钮/工具支持跟随指针的玻璃高光，运行状态点带呼吸透镜动画，
  路线状态胶囊改为不截断的短标签，Toast 移到顶部不再压底部卡片，320px 顶栏重排无重叠
- 统一 Island Provider：Android 16+ 标准 Live Updates →顶部悬浮胶囊→常驻通知自动降级
- 跨机型顶部悬浮胶囊支持展开、半透明玻璃材质、固定位置/路线进度和停止自动清理；
  不再申请跨窗口系统模糊，避免荣耀等机型把整张桌面背景一起虚化
- 可选 Shizuku 13.1.5 API 客户端（兼容手机上的 Shizuku 13.6.0，UID 2000）一键配置
  模拟位置、权限、悬浮窗、Promoted Live Updates 与电池白名单；Android 11+ 声明 Shizuku /
  Dhizuku 包可见性并支持启动 Shizuku 管理器
- 全权限层级内置：普通授权、Shizuku/ADB、Device Owner/Profile Owner/Dhizuku、
  Root（Magisk / KernelSU / APatch）固定白名单配置
- 全量本地诊断快照：设备/系统、SoC/ABI、显示/字号、内存/存储、电池、网络、
  Provider 库存、权限与签名信息；不采集个人内容或设备唯一标识，不上传云端
- 周期状态轮询复用 12 秒诊断快照，显式刷新强制采集；不再轮询废弃的
  `ActivityManager.getRunningServices()`，降低 WebView 桥与系统服务开销
- 定位注入稳定性：OEM Provider 自动发现、瞬时失败重注册、最多 5 次退避重试和恢复记录
- 诊断页展示当前胶囊策略、承载 Provider、配置通道、Shizuku 状态与选择原因
- 内置 GitHub 更新键：读取最新 Release 的 `update.json`，下载 APK 并强制校验 SHA-256
- 更新直连 `releases/latest/download/update.json` 并禁用缓存，API 仅作备用；所有结束路径
  都会释放 busy 状态；诊断卡与设置页均有独立刷新键，打开设置或进入诊断页时自动刷新过期/失败状态
- 真机全链路回归：快捷磁贴启动/停止与状态同步、IME 顶起搜索和 Sheet、清除按钮去重、
  诊断 Provider 完整换行、通知模式及停止操作、浮窗无全屏误模糊
- Android 17 / API 37 构建：`compileSdk 37`、`targetSdk 37`、`build-tools 37.0.0`；
  接入 `OnBackInvokedCallback` 预测返回，同时保留旧系统 `onBackPressed` 回退
- 前端竞态修复：公里/英里切换不再破坏路线 canonical speed；延迟返回的反向地理编码
  不会覆盖更新的搜索选择；缩放按钮使用正确本地化无障碍名称
- 定位稳定性与普通权限边界调研见
  [outputs/定位稳定性与平台边界调研.md](outputs/定位稳定性与平台边界调研.md)

## 构建

需要 Android SDK 的 `android-37.0` 平台和 `build-tools/37.0.0`。默认从
`/home/spectre/.android-sdk-dshlink` 读取，也可通过 `ANDROID_SDK_ROOT` 覆盖：

```bash
./tools/build.sh
```

产物写入 `outputs/`。模拟器运行时测试版可构建为 debuggable APK，仅写入
`work/build/`，不会覆盖交付包：

```bash
DEBUGGABLE=1 ./tools/build.sh
```

签名脚本首次运行时在本机 `.signing/local-release.p12` 生成独立本地发布密钥。
该密钥与原 Google Play 版本不同，因此不能直接覆盖升级已安装的同名商店版。

## 自动更新与发布

版本、标签和 APK 名统一维护在 `app/version.env`。执行一次更新发行：

```bash
# 1. 修改 app/version.env 中的 VERSION_CODE、VERSION_NAME、APK_NAME、RELEASE_TAG
# 2. 在本地验证构建
./tools/build.sh

# 3. 提交版本并推送匹配的 Tag
git tag v3.4.20261240
git push origin main
git push origin v3.4.20261240
```

`.github/workflows/release.yml` 会安装 Android 37 SDK、运行纯 Java 回归、使用仓库
Secrets 恢复更新签名密钥、构建 APK/`update.json`/SHA-256，并创建或更新 GitHub Release。
应用内“检查更新”会读取最新公开 Release；下载完成并校验 SHA-256 后才允许打开系统安装器。

仓库需配置以下 Actions Secrets：

- `ANDROID_KEYSTORE_BASE64`：发布 keystore 的 Base64
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_PASSWORD`

## 测试

```bash
# 地理与路线算法
mkdir -p work/test-classes
javac --release 8 -Xlint:-options \
  -cp /home/spectre/.android-sdk-dshlink/platforms/android-37.0/android.jar \
  -d work/test-classes \
  app/src/main/java/com/hopefactory2021/fakegpslocation/GeoMath.java \
  tests/GeoMathHarness.java
java -cp work/test-classes:/home/spectre/.android-sdk-dshlink/platforms/android-37.0/android.jar \
  com.hopefactory2021.fakegpslocation.GeoMathHarness

# 跨系统 Island Provider 决策
mkdir -p work/test-capability-classes
javac --release 8 -Xlint:-options \
  -cp /home/spectre/.android-sdk-dshlink/platforms/android-37.0/android.jar:tests/libs/json-20240303.jar \
  -d work/test-capability-classes \
  app/src/main/java/com/hopefactory2021/fakegpslocation/CapabilityManager.java \
  app/src/main/java/com/hopefactory2021/fakegpslocation/AppRepository.java \
  app/src/main/java/com/hopefactory2021/fakegpslocation/GeoMath.java \
  tests/CapabilityHarness.java
java -cp work/test-capability-classes:tests/libs/json-20240303.jar:/home/spectre/.android-sdk-dshlink/platforms/android-37.0/android.jar \
  com.hopefactory2021.fakegpslocation.CapabilityHarness

# 启动边界、快捷磁贴与 Manifest 回归
mkdir -p work/test-source-classes
javac --release 8 -Xlint:-options \
  -d work/test-source-classes \
  tests/SourceRegressionHarness.java
java -cp work/test-source-classes SourceRegressionHarness

# 无头 Chromium UI 回归（需先在 work/ui-test 安装 playwright-core）
node --check app/src/main/assets/map/app.js
node work/ui-test/ui-smoke.mjs
```

## 目录

- `app/src/main/java/.../SimulationService.java`：统一模拟引擎
- `app/src/main/java/.../VirtualLocationTileService.java`：Quick Settings 磁贴与状态同步
- `app/src/main/java/.../TileLaunchActivity.java`：Android 11+ FGS 合规的无界面 TOP 桥
- `app/src/main/java/.../QuickTileState.java`：磁贴添加结果与本地状态
- `app/src/main/java/.../JoystickOverlay.java`：悬浮摇杆
- `app/src/main/java/.../IslandOverlay.java`：跨机型顶部悬浮胶囊
- `app/src/main/java/.../CapabilityManager.java`：统一 Island Provider 解析
- `app/src/main/java/.../ShizukuController.java` / `ShizukuApi24.java`：Shizuku 权限探测与一键配置
- `app/src/main/java/.../RootSetup.java`：Magisk/KernelSU/APatch 探测与 Root 白名单配置
- `app/src/main/java/.../DeviceDiagnostics.java`：隐私安全的完整设备诊断快照
- `app/src/main/java/.../UpdateManager.java`：GitHub Release 检查、下载与 SHA-256 校验
- `app/src/main/java/.../UpdateFileProvider.java`：向系统安装器只读提供已校验 APK
- `app/src/main/java/.../MainActivity.java`：安全 WebView 宿主与原生桥接
- `app/src/main/java/.../AppRepository.java`：本地数据与状态存储
- `app/src/main/java/.../GeoMath.java`：坐标解析、测地线与路线插值
- `app/src/main/assets/map/`：本地前端、地图、图标与许可证
- `branding/logo-master.png`：用户确认的品牌 Logo 母版
- `tools/generate_icons.py`：从母版生成全部 Android/Web 图标与单色通知遮罩
- `app/libs/shizuku/`：本地化的 Shizuku 13.1.5 官方 API/Provider 与 MIT 许可
- `tools/build.sh`：无 Gradle 的可重复构建脚本
- `work/ui-test/ui-smoke.mjs`：89 项 UI 交互回归（含 Quick Settings 添加链、缺失条件
  自动弹出配置 Sheet、独立更新刷新键、设备快照、Shizuku/Root 双通道、Provider 库存、
  单位切换、延迟反查竞态、地图源回退/Google 优先、定位守护、Liquid Glass 4.0/4.1、
  品牌位、胶囊弹簧和 320 px 顶栏/设置小屏）
- `tests/SourceRegressionHarness.java`：40 项 Android 17 / Shizuku / 引擎生命周期 /
  Google 地图源 / 定位守护 / Liquid Glass / 前端缺陷源码回归
- `.github/workflows/release.yml`：Tag 驱动的签名构建与 GitHub Release 发布

详细手机基线、旧版缺陷、翻新方案与 Android 运行时验收见
[outputs/排查与翻新报告.md](outputs/排查与翻新报告.md)，设计依据见
[outputs/设计对标与UI规范.md](outputs/设计对标与UI规范.md)。

手机恢复连接后，可运行 `outputs/install-fixed-apk.sh` 覆盖补装当前修复版；
脚本不会清除数据，也不会主动启动应用 Activity。若荣耀在覆盖更新后短暂把本应用
任务顶到前台，脚本会恢复安装前正在使用的已有应用任务。
