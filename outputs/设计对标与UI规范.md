# 综合设计对标与 UI 规范

## 1. 对标结论

本项目不是机械临摹某一个平台，而是按“地图工具”的任务特征综合采用成熟产品规范。

### Apple Human Interface Guidelines

已查阅官方页面：

- Maps: <https://developer.apple.com/design/human-interface-guidelines/maps>
- Tab bars: <https://developer.apple.com/design/human-interface-guidelines/tab-bars>
- Materials: <https://developer.apple.com/design/human-interface-guidelines/materials>
- Buttons: <https://developer.apple.com/design/human-interface-guidelines/buttons>
- Layout: <https://developer.apple.com/design/human-interface-guidelines/layout>

采用的原则：

- 地图保持全幅、可拖动、可缩放，不为控件建立不透明的大面积背景。
- 功能控件使用克制的半透明材质浮在地图上，内容卡片使用标准实体表面。
- 选中位置以底部 Place Card / Sheet 呈现，并保留地图上的位置上下文。
- Tab Bar 只负责地图、路线、诊断三个顶层入口，始终显示图标和简短标签。
- 主操作每屏最多一个；破坏性操作使用系统红；按钮可点击区域不小于 44 × 44 pt。
- 使用安全区、分组列表、细分割线、渐进展开，并支持深色模式、减少动态效果和高对比度。
- 反对滥用玻璃：毛玻璃只用于地图之上的导航、搜索、工具栏、Tab Bar 和 Sheet，不铺在内容层。

### Uber Base

参考 <https://github.com/uber/baseweb> 和 Base 的运营型组件目录。

采用的原则：

- 状态先于装饰：未运行、运行中、路线进度、失败原因始终一行可读。
- 地图工具以任务为单位，不做宣传式首页、营销卡片或多余引导。
- 主按钮语义单一；可见状态、可预测动作、紧凑间距优先。

### Airbnb 移动体验 / Native Navigation

参考 <https://github.com/airbnb/native-navigation>。

采用的原则：

- 把技术状态翻译成低压力反馈：当前位置名称、地址、收藏心形和明确的 Start / Stop。
- 页面切换保留各 Tab 状态，不因进入路线或诊断丢失地图选点。
- 底部卡片优先承载最常用动作，详情按需进入 Sheet。

### Shopify Polaris / Stripe 型控制台

参考 Polaris 的组件目录、设计 Token 和分组信息实践：
<https://github.com/Shopify/polaris>

采用的原则：

- 诊断页采用“大标题 + 分组列表 + 每行一个状态/动作”的结构。
- 系统条件、模拟引擎、设备信息分开表达，避免把所有技术字段塞进主地图。
- 状态色只表达语义，不用于装饰；错误信息保留真实底层 code，同时提供可操作设置入口。

### Organic Maps

参考其开源地图截图与产品说明 <https://github.com/organicmaps/organicmaps>：

- 地图选点卡保留关键地名、坐标、距离和单一 Start CTA。
- 路线底部面板同时呈现距离、时长、速度与运行进度。
- 不把广告、订阅墙或说明性长文放入主工作流。

### HONOR / MagicOS 真机交互样本

结合用户提供的 HONOR App Market 真机录屏校准本地系统观感：

- 深色页面以纯黑为底，内容卡使用 `#1C1C1E` 与 24–26 px 连续圆角。
- 搜索、工具栏和底栏采用低底色占比的透明胶囊 + 高模糊 + 细高光描边，
  让内容从玻璃后透出，而不是做成不透明色块。
- 内容流从底部导航后方经过并自然虚化；主操作使用稳定的药丸形按钮。
- 模态层变暗背景、强化前景分组，不使用文字与控件互透的“假透明”。
- 系统动效应来自速度、惯性和空间关系；导航外壳保持稳定，避免整条底栏机械抖动。

## 2. 最终视觉系统

### 信息层级

1. **地图**：全幅底图、选中点标注、模拟位置标注、路线折线。
2. **导航层**：状态胶囊、居中标题、设置、搜索、圆形地图工具。
3. **操作层**：底部 Place Card 或 Route Sheet；一个主操作、一个次级操作。
4. **导航栏**：Map / Route / Diagnostics 三个 Tab，仅用于顶层切换。
5. **模态层**：搜索、设置、运行条件 Sheet；背景变暗且不覆盖 Tab 语义。

### 色彩

| Token | 浅色 | 深色 | 用途 |
| --- | --- | --- | --- |
| System Blue | `#007AFF` | `#0A84FF` | 主操作、选中态、链接 |
| System Green | `#34C759` | `#30D158` | 运行、校验成功、开关开启 |
| System Orange | `#FF9F0A` | `#FF9F0A` | 警告、模拟位置标记 |
| System Red | `#FF3B30` | `#FF453A` | 停止、失败、破坏性动作 |
| Grouped Background | `#F2F2F7` | `#000000` | 诊断和 Sheet 背景 |
| Surface | `#FFFFFF` | `#1C1C1E` | 分组列表、引擎、设备卡 |
| Label | `#1C1C1E` | `#FFFFFF` | 主文字 |
| Secondary Label | `#6C6C70` | `#98989D` | 地址、说明 |
| Separator | `rgba(60,60,67,.18)` | `rgba(84,84,88,.65)` | 半像素分割线 |

### 字体

- 西文与数字使用本地 `InterVariable.woff2`，作为 SF Pro 的开源近似字体；中文回退系统字体。
- 大标题：34 / 750–800。
- 导航标题：17 / 700。
- 页面标题：23–27 / 700。
- 正文与按钮：15–16 / 500–600。
- 次要信息：12–13 / 400–500。
- 触控标签：10–11 / 500。
- WebView 的 `textZoom` 跟随 Android 系统 `fontScale`，限制在 85%–150%，不再强制 100%。

### 形状与间距

- 基础间距：4 / 8 / 12 / 16 / 20 / 24。
- 圆形按钮：44 × 44。
- 主按钮：50 高、全胶囊圆角；诊断紧凑按钮为 36 高、18 圆角。
- 底部面板：26 顶部圆角；Sheet：24 顶部圆角。
- 搜索/路线胶囊：25–26 圆角，低不透明度玻璃底 + 30 px 模糊 + 1 px 高光边。
- 分组列表：14 圆角，0.5 px 分割线。
- 地图控件：独立 44 pt 毛玻璃圆形按钮，避免与内容混淆。
- 底部 Tab Bar：悬浮 62 高、31 圆角 Liquid Glass 胶囊，距离安全区底部 8；
  三项内容在同一胶囊内，蓝色选中指示块以接近临界阻尼的连续弹簧滑动，不再使用整条不透明底栏。
- 胶囊支持横向拖拽：指示块直接跟随手指，边缘使用 0.55 系数的橡皮筋阻尼，
  速度驱动约 6.5% 横向拉伸和 4.2% 纵向压缩；指示块内高光朝运动方向偏移。
  三枚图标按与指示块的连续邻近度混色、上浮 1 px 并放大至 1.075 倍。
- 松手后按位移/速度投影目标，再以 `ω=22、ζ=0.88` 的阻尼弹簧对位置与速度做连续积分；
  外壳不参与 squash keyframe，只保留极轻的速度形变并自然衰减，减少程序化“硬 Q 弹”。
- 胶囊跨档只在最终选页/越界时给触觉，不在每个中间值连续震动。
- Sheet 入场使用 320 ms 位移 + 轻微缩放过冲，关键帧透明度始终为 1；
  主体为 `rgba` 半透明面并叠加 34 px 饱和模糊，避免底层文字透出后互叠。
- Sheet 可从把手/头部下拉：短拉 480 ms 弹性复位，超过约 20% 高度或快速下甩时
  240 ms 退出；原关闭按钮和返回键继续保留。
- 品牌 Logo 使用用户确认的渐变蓝底与白色环形定位符号；Android adaptive/round/
  monochrome、全密度 PNG、通知、Splash、`android:logo`、Web 顶栏与设置 About 全部由
  `branding/logo-master.png` 同源生成，单色层再提取白色透明遮罩，不再保留旧定位针图标。
- 开屏按 Google Maps 26.50 的 2025/2026 资源结构：浅色纯白、夜间 `#131314`，
  `launch_background` layer-list 中央只放 72dp 独立蓝色渐变定位标，不铺整屏品牌蓝，
  也不再使用方形图标底；WebView 首帧以 430–560 ms 分层淡入/位移/轻弹性收束，让启动从
  系统 Splash 连续过渡到地图界面，而不是整张界面突然出现。

## 3. 本地化与系统适配

- 默认语言为 **跟随系统**；当前 HONOR 设备为 `en-US`，因此界面、默认地点名称与搜索服务使用英文。
- 设置中提供 `System / 中文 / EN` 三档，可手动覆盖后随时恢复系统语言。
- Schema v1 曾把默认语言误写为中文；v2 升级时自动迁移到 `system`。
- 深色模式跟随 `prefers-color-scheme`，地图未加载底、底图滤镜、导航、Sheet、
  分组列表、状态栏图标同步适配；地图容器与底部面板均不会闪出浅色底。
- 安全区使用 Android WindowInsets 的 dp 值，不再把物理像素当作 CSS 像素。
- 底部胶囊与上方 Place Card 之间保留 8 px 地图间隙，系统手势条仍处于独立安全区。
- `prefers-reduced-motion` 和高对比度模式有独立规则。

## 3.1 跨系统 Island Provider 与荣耀灵动胶囊

- Manifest 声明 Android 17 标准 `POST_PROMOTED_NOTIFICATIONS`（normal + appop）权限。
- 前台位置服务通知在 API 36+ 通过反射接入标准 Live Updates：
  `Notification.ProgressStyle`、`setRequestPromotedOngoing(true)`、
  `setShortCriticalText(...)` 与 `FLAG_PROMOTED_ONGOING` 对应的 extras。
- 固定位置使用不确定进度与短文本 `LIVE`；路线使用 0–100 确定进度与百分比；
  完成状态为 `DONE`，异常状态为 `ERROR`。开始/追踪图标使用应用蓝色定位针。
- 展示层固定按能力选择 Provider：`system`（API 36+ 标准 Live Updates）、
  `overlay`（API 23+ 顶部悬浮胶囊）、`notification`（常驻通知）。默认 Auto 永不叠加；
  设置允许用户显式覆盖策略，诊断卡解释最终选择原因。
- 顶部悬浮胶囊使用 `TYPE_APPLICATION_OVERLAY` 独立原生 Window，不依赖 WebView；
  折叠 238 × 52 dp、展开 336 × 100 dp（窄屏自动收窄），位于状态栏下方 6 dp。
  深色玻璃面使用 8 px 高光描边、状态圆点、路线弧、进度条与 230/190 ms 展开/收起；
  API 31+ 在系统支持时叠加 `FLAG_BLUR_BEHIND`。点击展开，再点进入应用，5.2 秒自动收起。
- 悬浮胶囊只在运行中且 Provider 实际为 `overlay` 时创建；停止、失败、服务销毁时同步移除。
- 无 Root 配置层可选 Shizuku 13.1.5：Android 7.0+ 才启用 Provider，API 23 保持禁用；
  Shell UID 2000 只执行固定白名单命令（运行时定位/通知权限、mock AppOp、悬浮窗 AppOp、
  定位开关、电池白名单），不接受 WebView 传入任意命令。
- Shizuku 未安装或未运行时只引导用户安装/启动，不尝试系统签名、SystemUI 注入或漏洞提权；
  应用明确无法绕过 `Location.isMock()`。
- 权限层内置三档：普通用户授权；Shizuku UID 2000 与 Device Owner/Profile Owner/Dhizuku
  中等通道；Magisk / KernelSU / APatch / `su` 的 Root 通道。所有自动配置只执行固定白名单，
  不接收外部任意命令；没有 Root 时不会触发 `su` 提示。
- 诊断层采集完整的本地兼容性快照，包括设备/系统、SoC/ABI、显示与字号、内存/存储、
  电池、网络、Provider 库存、区域/时区、安装器与 App 签名摘要；不采集联系人、短信、
  相册等个人内容或设备唯一标识，也不自动上传。
- 定位 Provider 除 gps/fused/network 外会探测系统暴露的 OEM Provider；瞬时注入失败采用
  最多 5 次退避重注册，只有连续失败才停止并把真实错误交给诊断页。
- 已检查实体 HONOR Android 17 的 framework 与 SystemUI 17.0.0.1：
  系统包含标准 promoted ongoing 管线以及 `smart_island_capsule_data` 原生处理路径。

## 3.2 应用内更新体验

- Settings 提供常驻“检查更新/下载更新/安装更新”按钮，Diagnostics 同时展示完整状态卡、
  版本号、更新说明、进度条和操作按钮；两处复用同一个状态机。
- 状态顺序明确：空闲 → 检查中 → 已是最新/发现新版本 → 下载中 → 已校验待安装 →
  系统安装器/权限引导；失败时保留可重试动作与诊断 code。
- 更新只读取公开 GitHub Release 的 `update.json` 与签名 APK，不以网页正文或文件名猜版本；
  只接受 HTTPS，下载后强制比对 SHA-256。
- 默认请求 `releases/latest/download/update.json` 直连地址并禁用缓存，GitHub API 只作备用；
  更新卡标题与 Settings 都保留独立刷新键；打开 Settings 或进入 Diagnostics 且状态过期/失败时
  自动刷新。检查线程无论直连成功、API 回退还是失败，都在 `finally` 中释放 busy 状态。
- 已校验 APK 保存在应用私有目录，由 exported=false 的只读 Provider 临时授权给系统安装包
  管理器；不申请外部存储权限，也不静默安装。
- Android 8+ 未知来源权限缺失时先跳到系统设置，返回后再次点击即可安装。
- Release 工作流与本地构建共用 `app/version.env` 和同一发布密钥，避免 CI 签名证书变化
  导致用户无法覆盖升级。

## 3.3 快捷设置磁贴与用户控制

- 设置页首屏在语言项之后提供独立的 Quick Settings 行，右侧为 36 px 高胶囊按钮；
  英文使用 Android 平台标准术语 `Quick Settings`，中文使用“下拉快捷设置磁贴”。
- 未添加时按钮为系统蓝描边 + Circle Plus 图标；添加成功后切换为绿色 Soft Fill + Check 状态
  文案，不弹新页面、不遮挡其他设置项，320 px 宽度下按钮独占一行。
- Android 13+ 通过系统官方 `StatusBarManager.requestAddTileService()` 请求添加；系统回调
  `tile_added` / `tile_already_added` / `tile_add_failed` 映射为本地化反馈；旧系统保持
  手动编辑指引，不伪装成“已自动添加”。
- 磁贴本身使用与通知一致的品牌单色遮罩、`Virtual Location` 标签、active/inactive 双态，
  API 29+ 显示短副标题 `Running` / `Tap to start` / `Setup needed`；完整位置名放入
  contentDescription，避免双列快捷设置卡出现文字截断。
- 点按成功的正常路径不出现 MainActivity；Android 14+ 由 `specialUse` 前台服务直接从磁贴
  启动/停止，不经过任何 Activity 过渡；Android 11–13 才使用零动画透明 TOP 桥。
- 磁贴启动和停止后必须主动刷新自身状态；停止后重新打开快捷设置必须立即显示未运行，
  不允许残留 Enabled 直到下次点按才纠正。
- 打开应用绝不自动启动定位；中断状态使用 Paused 而不是暗示会自动恢复的 Waiting to resume。
- Android 11+ 显式声明 Shizuku / Dhizuku 包可见性；Shizuku 13.6.0 下仍能判定已安装但
  未运行、已运行但未授权、已授权可配置三种状态。配置中显示“Applying shell permissions”，
  只有全部动作完成后才切为完成，不能把 configuring 误写为 lastOk。
- Android 13+ 返回键通过 `OnBackInvokedCallback` 接入预测返回，先关闭 Sheet、再退出子页、
  最后交还系统；Android 7–12 保留 `onBackPressed` 回退。
- 平台“强行停止”与普通划掉最近任务是不同语义：前者受 Android 安全模型限制会禁用磁贴，
  后者必须保持可用。

## 3.4 Google Maps 式开屏

- 实测基准来自手机上的 Google Maps 26.50（targetSdk 37）：2025 Splash 使用独立产品
  标志而不是应用方形图标，浅色背景纯白，夜间背景 `#131314`，产品标志资源画布 72dp，
  实际图形约 52 × 66dp。
- 本应用保持同一留白与视觉重量：母版定位轮廓转为独立蓝色渐变标，实际图形约 54 × 66dp，
  不再使用方形底、系统图标底颜色或整屏品牌蓝。
- Android 12+ 的 `windowSplashScreenAnimatedIcon` 与旧系统 `windowBackground` 共用同一
  layer-list，避免新旧系统出现两套 Logo 大小；浅色标从深蓝过渡到亮蓝，夜间标提高明度，
  保证在 `#131314` 上清晰且不刺眼。
- MainActivity 的深色初始 WebView 底色与夜间开屏一致，消除开屏结束时的白闪/黑闪；
  系统栏图标随浅色与夜间主题分别切换。
- App 主图标采用同一 Google Maps 2025 adaptive 逻辑：渐变蓝作为全幅背景层，白色定位标只放中央
  透明 foreground；标本身占 108dp 画布约 37% × 46%，在 72dp 可见安全区内约 54% × 69%，
  与 Google Maps 可见占比接近，不能再次让白标顶到圆角/圆形边缘。
- 旧系统方形 PNG 的标高约 54%，圆形 PNG 约 60%；monochrome 与 adaptive foreground
  使用同一 46% 尺寸，通知小图标仍保持 82% 以保证状态栏清晰度。

## 3.5 Liquid Glass 4.0 材质规范

- **玻璃配方**：主表面 = 半透明底色 + `blur(34–44px) saturate(190–205%) brightness(1.05)`
  + 145°/150° 白色斜向高光 + `inset 0 1px 0` 镜面亮边 + 低对比蓝色折射内阴影 + 多层环境投影。
- **地图 chrome**：状态胶囊、品牌标题、设置、搜索、路线工具、圆形地图按钮与 loading 必须是
  独立悬浮玻璃透镜，不能退回整块不透明灰白按钮；active 地图工具使用液态蓝高光渐变。
- **悬浮卡片**：底部位置/路线面板脱离屏幕边缘，左右各 10px、28px 全圆角、底部与导航胶囊
  保留 14px 左右间距；底色透明度足够透出地图形状，同时正文对比不降级。
- **透镜导航**：胶囊容器使用 38px 模糊与亮白内缘；tab indicator 必须有径向顶光、蓝色内折射、
  白色边线与柔和落影。拖拽时的拉伸、邻近、方向高光和惯性弹簧继续沿用，不使用硬切换背景。
- **内容页**：Diagnostics 采用连续浅色/深色渐变洗底，不使用离散光球；Hero、检查列表、
  引擎/能力/更新卡、设备卡、设置/搜索列表、运行条件卡与 Sheet 统一半透明玻璃层。
- **暗色**：使用低明度蓝黑玻璃，白色高光降到约 10–26%，蓝色 active 态保持足够对比；
  正文与按钮文本对比度不低于亮色模式的设计基线。
- **降级**：不支持 `backdrop-filter` 时自动退回不透明度 0.92 的近实心底面，保证可读性；
  `prefers-reduced-motion` 下不新增持续动画。

### Liquid Glass 4.1 交互补充

- 搜索、路线工具、圆形地图按钮、状态胶囊、品牌位、图标按钮与三类主按钮必须有跟随指针的
  径向折射高光；鼠标移动、触摸按下均生效，离开/抬起后淡出，不能遮挡文字与图标。
- 320px 顶栏必须使用状态/品牌/设置三列自适应布局，三者边界不得相交；默认选点标题需完整
  显示，不因全局字距归零而省略。
- 路线运行态顶部短标签为 `Route 30%` / `路线 30%`，完整状态保留在 aria-label 与诊断页；
  运行状态点使用呼吸动画，Toast 位于顶部工具区下方，不覆盖底部悬浮卡片。

## 4. 页面规范

### Map

- 顶部：左侧状态胶囊、居中 Tab 标题、右侧设置。
- 下方：搜索条；右侧独立缩放、图层、回到选中点按钮。
- 地图资源自动排序：Google Maps 优先，失败按健康冷却降级到高德/腾讯/Esri/OSM；
  Settings 显示当前瓦片 Provider 并允许重置探测，瓦片请求不得强制要求 CORS。
- 底部 Place Card：位置名、地址、收藏、经纬度复制、摇杆、Start / Stop。
- 运行时显示紧凑进度条或校验结果。

### Route

- 顶部：路径点数量、撤销、清空。
- 底部：总距离、预计时间、模式；Direct / Drive / Walk 分段控件。
- 速度滑杆与循环开关放在同一分组区域。
- 主按钮为 Start Route；运行时变为红色 Stop Route。

### Diagnostics

- 34 pt 大标题；复制报告、分享报告为圆形工具按钮。
- 状态 Hero：当前状态 + 一个主操作。
- 运行条件：位置权限、模拟位置应用、定位开关、开发者选项、通知、电池优化、悬浮窗、
  Live Capsule、增强配置/Shizuku、后台服务。
- 模拟引擎：模式、注入校验、Providers、运行时间、最后结果。
- 跨系统能力卡：胶囊策略、当前承载 Provider、配置通道、Shizuku 状态、选择/回退原因。
- 应用更新卡：当前/远端版本、状态 Badge、下载进度、新版本说明和单一主操作。
- 设备信息：机型、Android、安全补丁、包名、版本。

## 5. 验收基线

- 移动、桌面、深色三种视口无横向溢出。
- 所有按钮有可访问名称，主要按钮命中区域至少 44 × 44。
- 系统为 `en-US` 时，不显示中文主界面；手动切换中文后再恢复系统仍为英文。
- 长标题、英文地址、状态文字不换行挤压主按钮。
- 系统语言、深色模式、字号变化不改变业务状态与已选位置。
- 胶囊拖拽中必须有连续速度/邻近形变；松手必须由惯性弹簧收敛，且不能带动整条导航
  做机械分段抖动。
- Sheet 入场首帧不得低于全透明度；320 px 下设置项分行且不覆盖标签，短拉回弹、
  长拉关闭均通过自动化验证。
- 深色模式地图、面板背景与主文字保持明确明暗对比；`prefers-reduced-motion` 下
  关闭胶囊和 Sheet 动画并保持最终状态正确。
- Provider 自动/强制模式在 API 36 边界、权限缺失及推荐回退上通过纯逻辑测试。
- Google 瓦片可达时必须优先选中 Google；Google 连续失败后必须降级且不能阻塞到其他源，
  冷却期内保持稳定，网络恢复或“重试地图”后重新给 Google 最高优先级。
- 定位守护默认强力 0.5s、可切标准 1.0s；守护巡检发现 mock 丢失/坐标漂移/可读 Provider
  消失时必须记录纠偏并在同一 tick 重注入；系统定位 Provider 变化广播触发重建；
  诊断卡展示守护模式、间隔与纠偏次数。任何实现都不得伪造 `isMock=false` 或绕过第三方校验。
- 顶部悬浮胶囊展开前后无文字/状态球重叠，停止后 Window 与 Service 必须同时清理。
- 顶部悬浮胶囊只使用自身半透明玻璃材质与阴影，不得设置跨窗口系统模糊把桌面全屏虚化。
- 搜索 Sheet 必须随 IME insets 顶起，输入框和首条结果始终在键盘上方；隐藏 WebView 原生
  搜索清除按钮，只保留一个自定义清除键。
- 更新按钮状态机必须通过检查、下载、待安装三段 UI 回归；下载文件未经 SHA-256
  验证不得交给安装器。
- 周期状态轮询可复用短期诊断快照，但用户显式刷新、回到前台和原生回调必须走 fresh 路径；
  不允许为了刷新按钮文字而每 1.2 秒全量扫描电池、存储、网络和签名。
- 设置页必须展示可访问的 Quick Settings 添加按钮并覆盖 `tile_added` 回调状态；
  缺失运行条件时打开应用必须弹出配置 Sheet；`onResume` 不得启动服务。
- 磁贴在应用进程被回收后必须从持久化位置启动同一坐标，第二次点按必须停止服务并移除
  gps/fused/network mock override。
- 引擎停止/重启/销毁时，旧 tick、摇杆 tick、延迟悬浮窗任务都不能覆盖新 run 或重新创建悬浮窗；
  Provider 注册与撤销必须串行，配置失败必须回滚 `addTestProvider` 的副作用。
- 公里/英里切换只改变显示与输入换算，不改变 canonical speed；延迟反向地理编码不得覆盖
  之后选择的搜索结果；放大/缩小按钮必须分别暴露本地化“放大/缩小”无障碍名称。
- Splash 必须使用 72dp 独立产品标志、浅色纯白与夜间 `#131314`，不得回退到整屏蓝底、
  方形图标底或超大 Logo；旧系统启动背景、Web 首屏分层缓动和 `prefers-reduced-motion`
  均通过资源/视觉检查；Root 与 Shizuku 通道按可用性择优展示并可独立触发。
- 设备快照的字段必须能在诊断页与复制/分享报告中一致出现；无个人内容与设备标识字段。
