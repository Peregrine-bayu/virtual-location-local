(function () {
  'use strict';

  const bridge = window.Android || null;
  const $ = (id) => document.getElementById(id);
  const $$ = (selector, root) => Array.from((root || document).querySelectorAll(selector));
  const RETURN_TO_ORIGIN = 'data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw==';

  const I18N = {
    zh: {
      searchPlaceholder: '搜索地点或坐标',
      search: '搜索',
      zoomIn: '放大地图',
      zoomOut: '缩小地图',
      searchTitle: '地点与坐标',
      searchHint: '输入地点、地址或纬度, 经度',
      searching: '正在搜索…',
      noResults: '没有匹配结果',
      favorites: '收藏',
      recent: '最近',
      noFavorites: '还没有收藏地点',
      noRecent: '还没有历史位置',
      routeBuilder: '路线规划',
      waypointCountOne: '1 个路径点',
      waypointCount: '{n} 个路径点',
      mapLoading: '载入地图',
      selectedPoint: '已选位置',
      mapPoint: '地图选点',
      joystick: '悬浮摇杆',
      startLocation: '开始定位',
      stopLocation: '停止定位',
      routeSummary: '路线概览',
      duration: '预计时间',
      mode: '模式',
      straight: '直线',
      driving: '驾车',
      walking: '步行',
      speed: '速度',
      loopRoute: '循环路线',
      loopRouteHint: '到终点自动重来',
      simulationProgress: '模拟进度',
      saveRoute: '保存路线',
      startRoute: '开始路线',
      stopRoute: '停止路线',
      systemStatus: '系统状态',
      diagnostics: '诊断',
      currentState: '当前状态',
      requiredPermissions: '运行条件',
      refresh: '刷新',
      engineStatus: '模拟引擎',
      verification: '注入校验',
      providers: 'Provider',
      runningTime: '运行时间',
      lastResult: '最后结果',
      device: '设备',
      deviceModel: '机型',
      securityPatch: '安全补丁',
      package: '应用包',
      localeTime: '区域 / 时区',
      hardwareSnapshot: 'SoC / ABI',
      displaySnapshot: '屏幕 / 字号',
      memorySnapshot: '内存',
      storageSnapshot: '存储',
      batterySnapshot: '电池',
      networkSnapshot: '网络',
      providersSnapshot: '定位 Provider',
      mapTab: '地图',
      routeTab: '路线',
      diagnosticsTab: '诊断',
      preferences: '偏好设置',
      settings: '设置',
      language: '语言',
      languageSystem: '系统',
      languageHint: '系统 / 中文 / English',
      distanceUnit: '距离单位',
      distanceUnitHint: '用于速度与路线',
      mapLayer: '地图图层',
      mapLayerHint: '国内与海外自动匹配坐标系',
      roadMap: '道路',
      satelliteMap: '卫星',
      guardMode: '定位守护',
      guardModeHint: '强力模式每 0.5 秒重注入并持续检测漂移',
      guardStandard: '标准',
      guardStrong: '强力',
      guard: '守护',
      corrections: '纠偏',
      tileSource: '地图资源',
      tileProviderAuto: '自动优先：Google → 高德 → 腾讯 → Esri → OSM',
      tileProviderConnecting: '正在自动探测地图资源…',
      tileProviderUnavailable: '地图资源暂不可用，点重试',
      tileProviderUsing: '自动 · 当前：{name}',
      tileRetry: '重试地图',
      tileRoutingRetried: '已重置地图资源探测',
      islandMode: '灵动胶囊样式',
      islandModeHint: '自动选择系统接口、悬浮岛或通知',
      islandAuto: '自动',
      islandSystem: '系统',
      islandOverlay: '悬浮',
      islandNotification: '通知',
      quickTile: '下拉快捷设置磁贴',
      quickTileHint: '下拉即可启动或停止上次位置，无需打开应用',
      addQuickTile: '添加到快捷设置',
      quickTileAddedLabel: '已加入快捷设置',
      quickTileAddRequested: '正在请求添加快捷设置磁贴…',
      quickTileAdded: '已添加到快捷设置',
      quickTileAlreadyAdded: '已在快捷设置中',
      quickTileManual: '请下拉快捷设置，编辑并添加 Virtual Location',
      quickTileAddFailed: '未能自动添加，请下拉快捷设置手动添加',
      exportData: '分享本地数据',
      clearRecents: '清除历史',
      setupRequired: '需要配置',
      completeSetup: '完成运行条件',
      close: '关闭',
      copy: '复制',
      copied: '已复制',
      save: '保存',
      delete: '删除',
      goSetup: '去设置',
      authorize: '授权',
      notRunning: '未运行',
      running: '定位运行中',
      routeRunning: '路线运行中',
      routeRunningCompact: '路线 {n}%',
      needsSetup: '需要配置',
      interrupted: '已暂停',
      startFailed: '启动失败',
      ready: '可以启动',
      readyDetail: '核心运行条件已就绪',
      setupDetail: '{n} 项运行条件待处理',
      routeProgress: '路线进度',
      fixedPoint: '固定位置',
      activeJoystick: '摇杆运行中',
      activeJoystickCompact: '摇杆',
      verified: '已校验',
      pending: '校验中',
      unverified: '未校验',
      mismatch: '结果不一致',
      failed: '失败',
      engineIdle: '空闲',
      engineError: '异常',
      engineRunning: '运行中',
      engineCompleted: '已完成',
      routeCalc: '正在计算道路路线…',
      routeCalculating: '计算中…',
      routeCalcFallback: '未取得道路路线，已使用直线',
      routeCalcReady: '道路路线已更新',
      routeSaved: '路线已保存',
      routeEmpty: '请在地图上至少选择两个路径点',
      pointAdded: '已添加路径点',
      noRouteRoad: '道路规划服务暂不可用，已回退直线',
      favoriteAdded: '已收藏',
      favoriteRemoved: '已取消收藏',
      recentsCleared: '历史位置已清除',
      settingsSaved: '设置已更新',
      startQueued: '正在启动定位…',
      stopQueued: '正在停止定位…',
      joystickQueued: '正在打开悬浮摇杆…',
      joystickNeedsOverlay: '请先允许显示在其他应用上层',
      routeActiveOnlyFixed: '路线运行时不能使用固定摇杆',
      locationPermission: '位置权限',
      mockPermission: '模拟位置应用',
      locationSwitch: '系统定位开关',
      developerOptions: '开发者选项',
      notifications: '通知权限',
      batteryOptimization: '电池优化',
      overlayPermission: '悬浮窗权限',
      liveCapsule: '灵动胶囊',
      elevatedSetup: '增强配置',
      serviceState: '后台服务',
      capabilities: '跨系统能力',
      islandProvider: '胶囊策略',
      activeSurface: '当前承载',
      privilegeProvider: '配置通道',
      runtimeReason: '选择原因',
      updates: '应用更新',
      checkUpdates: '检查更新',
      refreshUpdates: '刷新更新',
      updateRefreshing: '正在强制刷新 GitHub Release…',
      downloadUpdate: '下载更新',
      installUpdate: '安装更新',
      retryingUpdate: '重试更新',
      updateIdle: '从 GitHub Release 检查已签名的新版本',
      updateChecking: '正在检查 GitHub Release…',
      updateUpToDate: '当前已是最新版本',
      updateAvailable: '发现新版本 {name}',
      updateDownloading: '正在下载更新… {n}%',
      updateReady: '更新已下载并通过 SHA-256 校验',
      updatePermission: '请允许本应用安装未知来源应用，然后再次点击安装',
      updateInstalling: '系统安装器已打开',
      updateError: '检查或下载更新失败',
      currentVersion: '当前版本 {name} · {code}',
      releaseNotes: '更新说明',
      providerSystem: '系统 Live Updates',
      providerOverlay: '顶部悬浮胶囊',
      providerNotification: '常驻通知',
      providerAuto: '自动选择',
      elevatedStandard: '标准权限已就绪',
      elevatedDeviceOwner: 'Device Owner 设备管理',
      elevatedProfileOwner: 'Profile Owner 工作资料',
      dhizukuDetected: '检测到 Dhizuku',
      deviceOwnerLabel: '设备管理',
      ownerDetected: 'Device Owner 已激活',
      ownerNone: '未启用',
      rootConfigure: '用 Root 配置',
      rootReady: '检测到 {manager}，可一键授予权限与模拟位置',
      rootDetected: '{manager}',
      rootGranted: '{manager} · 已配置',
      rootNotDetected: '未检测到 Root',
      rootConfiguring: 'Root 正在配置权限…',
      rootComplete: 'Root 配置完成',
      rootDenied: 'Root 授权被拒绝',
      elevatedNormal: '普通应用 + 用户授权',
      elevatedShizukuReady: 'Shizuku 可一键配置',
      elevatedShizukuMissing: 'Shizuku 未安装',
      shizukuOptional: '可选：Shizuku 可免电脑授予模拟位置',
      shizukuInstall: '安装并启动 Shizuku 后可一键配置',
      shizukuMissing: 'Shizuku 未安装',
      shizukuStart: 'Shizuku 已安装，请先启动服务',
      shizukuPermission: '需要在 Shizuku 中授权本应用',
      shizukuReady: 'Shizuku 已就绪，可自动授予模拟位置',
      shizukuConfigure: '用 Shizuku 配置',
      shizukuPermissionRequested: '请在 Shizuku 中确认授权…',
      shizukuConfiguring: 'Shizuku 正在配置权限…',
      shizukuSetupComplete: 'Shizuku 配置完成',
      shizukuSetupPartial: '部分能力未生效，请查看诊断',
      shizukuUnavailable: '当前系统需要 Android 7.0 以上',
      reason_standard_live_updates: 'Android 16+ 标准 Live Updates 已就绪',
      reason_system_live_updates_unavailable: '当前系统或权限不支持标准胶囊',
      reason_floating_capsule_ready: '已授权悬浮窗，可显示跨机型顶部胶囊',
      reason_overlay_permission_required: '需要“显示在其他应用上层”权限',
      reason_notifications_preferred: '用户选择仅使用通知形态',
      reason_notification_permission_missing: '通知权限未授权',
      reason_floating_capsule_fallback: '系统无标准胶囊，自动改用顶部悬浮胶囊',
      reason_notifications_only: '当前仅能使用常驻通知',
      reason_island_setup_required: '请授权通知或悬浮窗以显示胶囊',
      ok: '正常',
      missing: '未开启',
      enabled: '已开启',
      disabled: '未开启',
      granted: '已授权',
      notGranted: '未授权',
      exempt: '不受限制',
      restricted: '仍受限制',
      allowed: '已允许',
      denied: '未允许',
      serviceRunning: '服务运行中',
      serviceStopped: '服务未运行',
      permLocationDetail: 'ACCESS_FINE_LOCATION',
      permMockDetail: '开发者选项中的模拟位置信息应用',
      switchDetail: 'LocationManager 当前位置信息开关',
      devDetail: '用于选择模拟位置应用',
      notifDetail: '前台服务状态通知',
      batteryDetail: '避免锁屏或长时间后台时被系统限制',
      overlayDetail: '悬浮摇杆和跨机型顶部胶囊需要',
      serviceDetail: '当前进程中的定位模拟服务',
      go: '前往',
      request: '授权',
      reportCopied: '诊断报告已复制',
      reportTitle: 'Virtual Location 诊断报告',
      exportTitle: 'Virtual Location 本地数据',
      dataShared: '已打开分享面板',
      backward: '返回',
      minutes: '分钟',
      hours: '小时',
      meters: '米',
      kilometers: '公里',
      miles: '英里',
      none: '无',
      routeStraightName: '直线路线',
      routeDrivingName: '驾车路线',
      routeWalkingName: '步行路线',
      error_permission_location: '缺少位置权限',
      error_permission_mock_location: '尚未选择为模拟位置信息应用',
      error_location_switch_off: '系统定位开关未打开',
      error_no_mock_provider: '系统没有可写的模拟 Provider',
      error_injection_failed: '定位注入失败',
      error_not_running: '模拟服务尚未运行',
      error_route_needs_two_points: '路线至少需要两个点',
      error_route_too_short: '路线距离过短',
      error_overlay_permission_required: '需要悬浮窗权限',
      error_overlay_add_failed: '无法创建悬浮摇杆',
      simStop: '停止定位',
      deviceUnknown: '未知'
    },
    en: {
      searchPlaceholder: 'Search places or coordinates',
      search: 'Search',
      zoomIn: 'Zoom in',
      zoomOut: 'Zoom out',
      searchTitle: 'Places & coordinates',
      searchHint: 'Enter a place, address, or latitude, longitude',
      searching: 'Searching…',
      noResults: 'No matching places',
      favorites: 'Favorites',
      recent: 'Recent',
      noFavorites: 'No favorite places yet',
      noRecent: 'No recent locations yet',
      routeBuilder: 'Route builder',
      waypointCountOne: '1 waypoint',
      waypointCount: '{n} waypoints',
      mapLoading: 'Loading map',
      selectedPoint: 'Selected point',
      mapPoint: 'Map point',
      joystick: 'Joystick',
      startLocation: 'Start location',
      stopLocation: 'Stop location',
      routeSummary: 'Route overview',
      duration: 'Estimate',
      mode: 'Mode',
      straight: 'Direct',
      driving: 'Drive',
      walking: 'Walk',
      speed: 'Speed',
      loopRoute: 'Loop route',
      loopRouteHint: 'Restart after reaching the end',
      simulationProgress: 'Simulation progress',
      saveRoute: 'Save route',
      startRoute: 'Start route',
      stopRoute: 'Stop route',
      systemStatus: 'System status',
      diagnostics: 'Diagnostics',
      currentState: 'Current state',
      requiredPermissions: 'Requirements',
      refresh: 'Refresh',
      engineStatus: 'Simulation engine',
      verification: 'Injection check',
      providers: 'Providers',
      runningTime: 'Run time',
      lastResult: 'Last result',
      device: 'Device',
      deviceModel: 'Model',
      securityPatch: 'Security patch',
      package: 'Package',
      localeTime: 'Locale / timezone',
      hardwareSnapshot: 'SoC / ABI',
      displaySnapshot: 'Display / font',
      memorySnapshot: 'Memory',
      storageSnapshot: 'Storage',
      batterySnapshot: 'Battery',
      networkSnapshot: 'Network',
      providersSnapshot: 'Location providers',
      mapTab: 'Map',
      routeTab: 'Route',
      diagnosticsTab: 'Diagnostics',
      preferences: 'Preferences',
      settings: 'Settings',
      language: 'Language',
      languageSystem: 'System',
      languageHint: 'System / 中文 / English',
      distanceUnit: 'Distance unit',
      distanceUnitHint: 'Used for speed and routes',
      mapLayer: 'Map layer',
      mapLayerHint: 'Coordinates are matched automatically',
      roadMap: 'Road',
      satelliteMap: 'Satellite',
      guardMode: 'Location guard',
      guardModeHint: 'Strong re-injects every 0.5s and watches for drift',
      guardStandard: 'Standard',
      guardStrong: 'Strong',
      guard: 'Guard',
      corrections: 'Corrections',
      tileSource: 'Map tiles',
      tileProviderAuto: 'Auto: Google → AMap → Tencent → Esri → OSM',
      tileProviderConnecting: 'Detecting map tiles…',
      tileProviderUnavailable: 'Map tiles unavailable; tap retry',
      tileProviderUsing: 'Auto · Using {name}',
      tileRetry: 'Retry map',
      tileRoutingRetried: 'Tile source probe reset',
      islandMode: 'Live capsule style',
      islandModeHint: 'Auto-select system, floating, or notification surface',
      islandAuto: 'Auto',
      islandSystem: 'System',
      islandOverlay: 'Float',
      islandNotification: 'Alert',
      quickTile: 'Quick Settings tile',
      quickTileHint: 'Start or stop the last location without opening the app',
      addQuickTile: 'Add to Quick Settings',
      quickTileAddedLabel: 'In Quick Settings',
      quickTileAddRequested: 'Adding Virtual Location to Quick Settings…',
      quickTileAdded: 'Added to Quick Settings',
      quickTileAlreadyAdded: 'Already in Quick Settings',
      quickTileManual: 'Open Quick Settings, edit tiles, and add Virtual Location',
      quickTileAddFailed: 'Could not add automatically; add Virtual Location in Quick Settings',
      exportData: 'Share local data',
      clearRecents: 'Clear history',
      setupRequired: 'Setup required',
      completeSetup: 'Complete requirements',
      close: 'Close',
      copy: 'Copy',
      copied: 'Copied',
      save: 'Save',
      delete: 'Delete',
      goSetup: 'Open',
      authorize: 'Allow',
      notRunning: 'Not running',
      running: 'Location active',
      routeRunning: 'Route active',
      routeRunningCompact: 'Route {n}%',
      needsSetup: 'Setup needed',
      interrupted: 'Paused',
      startFailed: 'Start failed',
      ready: 'Ready to start',
      readyDetail: 'Core requirements are ready',
      setupDetail: '{n} requirements need attention',
      routeProgress: 'Route progress',
      fixedPoint: 'Fixed location',
      activeJoystick: 'Joystick active',
      activeJoystickCompact: 'Joystick',
      verified: 'Verified',
      pending: 'Checking',
      unverified: 'Unverified',
      mismatch: 'Mismatch',
      failed: 'Failed',
      engineIdle: 'Idle',
      engineError: 'Error',
      engineRunning: 'Running',
      engineCompleted: 'Completed',
      routeCalc: 'Calculating road route…',
      routeCalculating: 'Routing…',
      routeCalcFallback: 'No road route found; using direct line',
      routeCalcReady: 'Road route updated',
      routeSaved: 'Route saved',
      routeEmpty: 'Choose at least two waypoints on the map',
      pointAdded: 'Waypoint added',
      noRouteRoad: 'Road routing unavailable; using direct line',
      favoriteAdded: 'Added to favorites',
      favoriteRemoved: 'Removed from favorites',
      recentsCleared: 'Recent locations cleared',
      settingsSaved: 'Settings updated',
      startQueued: 'Starting location…',
      stopQueued: 'Stopping location…',
      joystickQueued: 'Opening floating joystick…',
      joystickNeedsOverlay: 'Allow display over other apps first',
      routeActiveOnlyFixed: 'Fixed joystick is unavailable during a route',
      locationPermission: 'Location permission',
      mockPermission: 'Mock location app',
      locationSwitch: 'System location',
      developerOptions: 'Developer options',
      notifications: 'Notifications',
      batteryOptimization: 'Battery optimization',
      overlayPermission: 'Display over other apps',
      liveCapsule: 'Live Capsule',
      elevatedSetup: 'Elevated setup',
      serviceState: 'Background service',
      capabilities: 'Cross-system capabilities',
      islandProvider: 'Capsule policy',
      activeSurface: 'Active surface',
      privilegeProvider: 'Setup channel',
      runtimeReason: 'Selection reason',
      updates: 'App updates',
      checkUpdates: 'Check for updates',
      refreshUpdates: 'Refresh updates',
      updateRefreshing: 'Force-refreshing GitHub Releases…',
      downloadUpdate: 'Download update',
      installUpdate: 'Install update',
      retryingUpdate: 'Retry update',
      updateIdle: 'Check signed releases from GitHub',
      updateChecking: 'Checking GitHub Releases…',
      updateUpToDate: 'You are on the latest version',
      updateAvailable: 'Version {name} is available',
      updateDownloading: 'Downloading update… {n}%',
      updateReady: 'Update downloaded and verified with SHA-256',
      updatePermission: 'Allow install unknown apps, then tap Install update again',
      updateInstalling: 'System package installer opened',
      updateError: 'Unable to check or download the update',
      currentVersion: 'Current {name} · {code}',
      releaseNotes: 'Release notes',
      providerSystem: 'System Live Updates',
      providerOverlay: 'Top floating capsule',
      providerNotification: 'Ongoing notification',
      providerAuto: 'Automatic',
      elevatedStandard: 'Standard permissions ready',
      elevatedDeviceOwner: 'Device Owner management',
      elevatedProfileOwner: 'Profile Owner work profile',
      dhizukuDetected: 'Dhizuku detected',
      deviceOwnerLabel: 'Device management',
      ownerDetected: 'Device Owner active',
      ownerNone: 'Not enabled',
      rootConfigure: 'Configure with Root',
      rootReady: '{manager} detected; grant permissions and mock location in one step',
      rootDetected: '{manager}',
      rootGranted: '{manager} · configured',
      rootNotDetected: 'No root detected',
      rootConfiguring: 'Root is applying permissions…',
      rootComplete: 'Root setup complete',
      rootDenied: 'Root authorization was denied',
      elevatedNormal: 'Normal app + user grants',
      elevatedShizukuReady: 'Shizuku setup available',
      elevatedShizukuMissing: 'Shizuku not installed',
      shizukuOptional: 'Optional: Shizuku grants mock location without a PC',
      shizukuInstall: 'Install and start Shizuku for one-tap setup',
      shizukuMissing: 'Shizuku is not installed',
      shizukuStart: 'Shizuku is installed; start its service first',
      shizukuPermission: 'Authorize Virtual Location in Shizuku',
      shizukuReady: 'Shizuku is ready to grant mock location',
      shizukuConfigure: 'Configure with Shizuku',
      shizukuPermissionRequested: 'Confirm authorization in Shizuku…',
      shizukuConfiguring: 'Shizuku is applying permissions…',
      shizukuSetupComplete: 'Shizuku setup complete',
      shizukuSetupPartial: 'Some capabilities were not applied; check diagnostics',
      shizukuUnavailable: 'This feature requires Android 7.0 or newer',
      reason_standard_live_updates: 'Android 16+ standard Live Updates are ready',
      reason_system_live_updates_unavailable: 'This OS or permission set lacks standard capsule support',
      reason_floating_capsule_ready: 'Overlay access is granted for a cross-device top capsule',
      reason_overlay_permission_required: 'Display-over-other-apps permission is required',
      reason_notifications_preferred: 'The notification-only surface is selected',
      reason_notification_permission_missing: 'Notification permission is missing',
      reason_floating_capsule_fallback: 'No standard capsule; using the top floating capsule',
      reason_notifications_only: 'Only an ongoing notification is available',
      reason_island_setup_required: 'Allow notifications or overlay access to show a capsule',
      ok: 'OK',
      missing: 'Off',
      enabled: 'Enabled',
      disabled: 'Disabled',
      granted: 'Granted',
      notGranted: 'Not granted',
      exempt: 'Unrestricted',
      restricted: 'Restricted',
      allowed: 'Allowed',
      denied: 'Not allowed',
      serviceRunning: 'Service running',
      serviceStopped: 'Service stopped',
      permLocationDetail: 'ACCESS_FINE_LOCATION',
      permMockDetail: 'Developer options · mock-location app',
      switchDetail: 'LocationManager master switch',
      devDetail: 'Used to choose the mock location app',
      notifDetail: 'Foreground service status notification',
      batteryDetail: 'Prevents background limits and lock-screen stops',
      overlayDetail: 'Required for the floating joystick and cross-device capsule',
      serviceDetail: 'Location simulation in the current process',
      go: 'Open',
      request: 'Allow',
      reportCopied: 'Diagnostic report copied',
      reportTitle: 'Virtual Location diagnostics',
      exportTitle: 'Virtual Location local data',
      dataShared: 'Share sheet opened',
      backward: 'Back',
      minutes: 'min',
      hours: 'h',
      meters: 'm',
      kilometers: 'km',
      miles: 'mi',
      none: 'None',
      routeStraightName: 'Direct route',
      routeDrivingName: 'Driving route',
      routeWalkingName: 'Walking route',
      error_permission_location: 'Location permission is missing',
      error_permission_mock_location: 'This app is not selected as the mock location app',
      error_location_switch_off: 'System location is off',
      error_no_mock_provider: 'No writable mock provider is available',
      error_injection_failed: 'Location injection failed',
      error_not_running: 'Simulation service is not running',
      error_route_needs_two_points: 'A route needs at least two points',
      error_route_too_short: 'Route is too short',
      error_overlay_permission_required: 'Overlay permission is required',
      error_overlay_add_failed: 'Unable to create the floating joystick',
      simStop: 'Stop location',
      deviceUnknown: 'Unknown'
    }
  };

  const ui = {
    tab: 'map',
    language: 'zh',
    languageSetting: 'system',
    systemLanguage: 'en',
    units: 'km',
    mapLayer: 'road',
    guardMode: 'strong',
    islandMode: 'auto',
    tileHealth: Object.create(null),
    tileActiveByKind: { road: '', satellite: '' },
    tileUnavailable: false,
    selected: null,
    map: null,
    roadLayer: null,
    satelliteLayer: null,
    selectedMarker: null,
    simulationMarker: null,
    routeLayer: null,
    routeGeometryLayer: null,
    mapReady: false,
    routePoints: [],
    routeGeometry: [],
    routeSeeded: true,
    routeMode: 'straight',
    routeSpeedKmh: 5,
    routeLoop: false,
    routeCalcToken: 0,
    routeCalculating: false,
    routeFallback: false,
    searchSequence: 0,
    activeSearchId: '',
    searchTimer: null,
    reverseSequence: 0,
    activeReverseId: '',
    sheet: null,
    state: null,
    lastToastError: '',
    toastTimer: null,
    cancelCapsuleSpring: null
  };

  function t(key, replacements) {
    const lang = I18N[ui.language] || I18N.zh;
    let value = lang[key] || I18N.zh[key] || key;
    if (replacements) {
      Object.keys(replacements).forEach((name) => {
        value = value.replace(new RegExp('\\{' + name + '\\}', 'g'), String(replacements[name]));
      });
    }
    return value;
  }

  function normalizeLanguageSetting(value) {
    return value === 'zh' || value === 'en' || value === 'system' ? value : 'system';
  }

  function normalizeIslandMode(value) {
    return value === 'system' || value === 'overlay' || value === 'notification'
      ? value : 'auto';
  }

  function resolveLanguage(setting) {
    if (setting === 'zh' || setting === 'en') {
      return setting;
    }
    return ui.systemLanguage === 'zh' ? 'zh' : 'en';
  }

  function parseJson(value, fallback) {
    try {
      return JSON.parse(value);
    } catch (error) {
      return fallback;
    }
  }

  function setText(id, value) {
    const node = $(id);
    if (node) {
      node.textContent = value == null ? '' : String(value);
    }
  }

  function triggerHaptic(kind) {
    if (!bridge || typeof bridge.haptic !== 'function') {
      return;
    }
    try {
      bridge.haptic(kind || 'selection');
    } catch (error) {
      // Haptic feedback is progressive enhancement and must never block UI actions.
    }
  }

  function clone(value) {
    return JSON.parse(JSON.stringify(value));
  }

  function validCoordinates(lat, lon) {
    return Number.isFinite(Number(lat))
      && Number.isFinite(Number(lon))
      && Number(lat) >= -90
      && Number(lat) <= 90
      && Number(lon) >= -180
      && Number(lon) <= 180;
  }

  function normalizePlace(place, source) {
    if (!place || !validCoordinates(place.lat, place.lon)) {
      return null;
    }
    const lat = Number(place.lat);
    const lon = Number(place.lon);
    return {
      lat: lat,
      lon: lon,
      label: String(place.label || coordinateLabel(lat, lon)),
      address: String(place.address || ''),
      source: String(place.source || source || 'map'),
      id: place.id || '',
      updatedAt: Number(place.updatedAt || Date.now())
    };
  }

  function coordinateLabel(lat, lon) {
    return Number(lat).toFixed(6) + ', ' + Number(lon).toFixed(6);
  }

  function samePoint(a, b) {
    return a && b
      && Math.abs(Number(a.lat) - Number(b.lat)) <= 0.00001
      && Math.abs(Number(a.lon) - Number(b.lon)) <= 0.00001;
  }

  function distanceMeters(a, b) {
    const radius = 6371008.8;
    const phi1 = Number(a.lat) * Math.PI / 180;
    const phi2 = Number(b.lat) * Math.PI / 180;
    const dPhi = (Number(b.lat) - Number(a.lat)) * Math.PI / 180;
    const dLambda = (Number(b.lon) - Number(a.lon)) * Math.PI / 180;
    const x = Math.sin(dPhi / 2) * Math.sin(dPhi / 2)
      + Math.cos(phi1) * Math.cos(phi2) * Math.sin(dLambda / 2) * Math.sin(dLambda / 2);
    return 2 * radius * Math.atan2(Math.sqrt(x), Math.sqrt(Math.max(0, 1 - x)));
  }

  function polylineDistance(points) {
    let total = 0;
    for (let i = 1; i < points.length; i += 1) {
      total += distanceMeters(points[i - 1], points[i]);
    }
    return total;
  }

  function formatDistance(meters, compact) {
    const value = Math.max(0, Number(meters) || 0);
    if (ui.units === 'mi') {
      const miles = value / 1609.344;
      if (miles < 0.1 && !compact) {
        return Math.round(value / 0.3048) + ' ft';
      }
      return miles.toFixed(miles < 10 ? 2 : 1) + ' mi';
    }
    if (value < 1000 && !compact) {
      return Math.round(value) + ' m';
    }
    const km = value / 1000;
    return km.toFixed(km < 10 ? 2 : 1) + ' km';
  }

  function formatBytes(bytes) {
    const value = Math.max(0, Number(bytes) || 0);
    const gib = value / 1073741824;
    if (gib >= 1) {
      return gib.toFixed(gib < 10 ? 2 : 1) + ' GB';
    }
    const mib = value / 1048576;
    return mib.toFixed(mib < 10 ? 1 : 0) + ' MB';
  }

  function formatDuration(seconds) {
    const safe = Math.max(0, Number(seconds) || 0);
    if (safe < 3600) {
      return Math.max(1, Math.round(safe / 60)) + ' ' + t('minutes');
    }
    const hours = Math.floor(safe / 3600);
    const minutes = Math.round((safe % 3600) / 60);
    return hours + ' ' + t('hours') + (minutes ? ' ' + minutes + ' ' + t('minutes') : '');
  }

  function formatElapsed(ms) {
    const total = Math.max(0, Math.floor((Number(ms) || 0) / 1000));
    const hours = Math.floor(total / 3600);
    const minutes = Math.floor((total % 3600) / 60);
    const seconds = total % 60;
    if (hours > 0) {
      return hours + ':' + String(minutes).padStart(2, '0') + ':' + String(seconds).padStart(2, '0');
    }
    return minutes + ':' + String(seconds).padStart(2, '0');
  }

  function formatTime(timestamp) {
    const date = new Date(Number(timestamp) || Date.now());
    return date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  }

  function toMapLatLng(lat, lon) {
    const converted = GCJ.wgs2gcj(Number(lat), Number(lon));
    return [converted.lat, converted.lng];
  }

  function fromMapLatLng(latlng) {
    const converted = GCJ.gcj2wgs(Number(latlng.lat), Number(latlng.lng));
    return { lat: converted.lat, lon: converted.lng };
  }

  function tileProviderName(id) {
    if (id === 'google') {
      return 'Google Maps';
    }
    if (id === 'amap') {
      return ui.language === 'zh' ? '高德' : 'AMap';
    }
    if (id === 'tencent') {
      return ui.language === 'zh' ? '腾讯' : 'Tencent';
    }
    if (id === 'esri') {
      return 'Esri';
    }
    if (id === 'osm') {
      return 'OpenStreetMap';
    }
    return String(id || '');
  }

  function tileProviderHealth(id) {
    if (!ui.tileHealth[id]) {
      ui.tileHealth[id] = {
        failures: 0,
        cooldownUntil: 0,
        lastSuccess: 0,
        lastFailure: 0
      };
    }
    return ui.tileHealth[id];
  }

  function prioritizeTileProviders(chain) {
    const now = Date.now();
    return chain.map((provider, index) => ({ provider, index }))
      .sort((left, right) => {
        const lh = tileProviderHealth(left.provider.id);
        const rh = tileProviderHealth(right.provider.id);
        const lcool = lh.cooldownUntil > now ? 1 : 0;
        const rcool = rh.cooldownUntil > now ? 1 : 0;
        if (lcool !== rcool) {
          return lcool - rcool;
        }
        if (lcool && lh.cooldownUntil !== rh.cooldownUntil) {
          return lh.cooldownUntil - rh.cooldownUntil;
        }
        if (lh.failures !== rh.failures) {
          return lh.failures - rh.failures;
        }
        return left.index - right.index;
      })
      .map((entry) => entry.provider);
  }

  function markTileProviderSuccess(id, kind) {
    const health = tileProviderHealth(id);
    health.failures = 0;
    health.cooldownUntil = 0;
    health.lastSuccess = Date.now();
    ui.tileUnavailable = false;
    if (ui.tileActiveByKind[kind] !== id) {
      ui.tileActiveByKind[kind] = id;
      updateTileProviderStatus();
    }
  }

  function markTileProviderFailure(id) {
    const health = tileProviderHealth(id);
    health.failures += 1;
    health.lastFailure = Date.now();
    if (health.failures >= 2) {
      const step = Math.min(4, health.failures - 2);
      health.cooldownUntil = Date.now() + 30000 * Math.pow(2, step);
    }
  }

  function updateTileProviderStatus() {
    const node = $('tileProviderStatus');
    if (!node) {
      return;
    }
    const active = ui.tileActiveByKind[ui.mapLayer];
    node.textContent = active
      ? t('tileProviderUsing', { name: tileProviderName(active) })
      : ui.tileUnavailable ? t('tileProviderUnavailable') : t('tileProviderConnecting');
  }

  function resetTileRouting(reloadLayer) {
    ui.tileHealth = Object.create(null);
    ui.tileActiveByKind = { road: '', satellite: '' };
    ui.tileUnavailable = false;
    if (!reloadLayer || !ui.mapReady) {
      updateTileProviderStatus();
      return;
    }
    if (ui.roadLayer) {
      ui.map.removeLayer(ui.roadLayer);
      ui.roadLayer = null;
    }
    if (ui.satelliteLayer) {
      ui.map.removeLayer(ui.satelliteLayer);
      ui.satelliteLayer = null;
    }
    setMapLayer(ui.mapLayer, false);
  }

  function createFallbackTileLayer(kind) {
    const FallbackTileLayer = L.TileLayer.extend({
      initialize: function () {
        L.TileLayer.prototype.initialize.call(this, '', {
          attribution: kind === 'satellite'
            ? '&copy; Google / 高德 / Esri'
            : '&copy; Google / 高德 / Tencent / Esri / OpenStreetMap',
          maxZoom: 19,
          minZoom: 3,
          updateWhenZooming: false,
          keepBuffer: 3
        });
        this._kind = kind;
      },
      createTile: function (coords, done) {
        const tile = document.createElement('img');
        tile.alt = '';
        tile.setAttribute('role', 'presentation');
        tile.referrerPolicy = 'no-referrer';
        const query = { x: coords.x, y: coords.y, z: coords.z };
        const chain = prioritizeTileProviders(tileProviders(kind, query));
        let index = 0;
        let finished = false;
        let timer = null;

        const finish = (error, provider) => {
          if (finished) {
            return;
          }
          finished = true;
          clearTimeout(timer);
          tile.onload = null;
          tile.onerror = null;
          if (error || !provider) {
            tile.src = RETURN_TO_ORIGIN;
            if (!ui.tileActiveByKind[kind]) {
              ui.tileUnavailable = true;
              updateTileProviderStatus();
            }
          } else {
            markTileProviderSuccess(provider.id, kind);
          }
          done(error || null, tile);
        };

        const next = () => {
          if (finished) {
            return;
          }
          if (index >= chain.length) {
            finish(new Error('All tile providers failed'));
            return;
          }
          const provider = chain[index];
          index += 1;
          tile.onload = () => {
            clearTimeout(timer);
            finish(null, provider);
          };
          tile.onerror = () => {
            clearTimeout(timer);
            markTileProviderFailure(provider.id);
            next();
          };
          clearTimeout(timer);
          timer = setTimeout(() => {
            tile.onload = null;
            tile.onerror = null;
            markTileProviderFailure(provider.id);
            next();
          }, provider.timeout || 6000);
          tile.src = provider.url;
        };
        next();
        return tile;
      }
    });
    return new FallbackTileLayer();
  }

  function tileProviders(kind, coords) {
    const n = Math.pow(2, coords.z);
    const lon = (coords.x + 0.5) / n * 360 - 180;
    const rad = Math.PI * (1 - 2 * (coords.y + 0.5) / n);
    const lat = Math.atan(Math.sinh(rad)) * 180 / Math.PI;
    const inChina = !GCJ.outOfChina(lat, lon);
    const server = 1 + ((coords.x + coords.y) & 3);
    const english = ui.language === 'en';
    const google = {
      id: 'google',
      timeout: 2800,
      url: 'https://mt' + (server - 1) + '.google.com/vt/lyrs='
        + (kind === 'satellite' ? 's' : 'm')
        + '&hl=' + (english ? 'en' : 'zh-CN')
        + '&x=' + coords.x + '&y=' + coords.y + '&z=' + coords.z
    };
    const amapSatellite = {
      id: 'amap',
      timeout: 5200,
      url: 'https://webst0' + server + '.is.autonavi.com/appmaptile?style=6&x='
        + coords.x + '&y=' + coords.y + '&z=' + coords.z
    };
    const esriImagery = {
      id: 'esri',
      timeout: 6000,
      url: 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/'
        + coords.z + '/' + coords.y + '/' + coords.x
    };
    if (kind === 'satellite') {
      if (inChina) {
        return [google, amapSatellite, esriImagery];
      }
      return [google, esriImagery];
    }
    const amapRoad = {
      id: 'amap',
      timeout: 5500,
      url: 'https://webrd0' + server + '.is.autonavi.com/appmaptile?lang='
        + (english ? 'en' : 'zh_cn')
        + '&size=1&scale=1&style=8&x=' + coords.x + '&y=' + coords.y + '&z=' + coords.z
    };
    if (inChina) {
      const yTencent = n - 1 - coords.y;
      const tencent = {
        id: 'tencent',
        timeout: 5500,
        url: 'https://rt' + (server - 1) + '.map.gtimg.com/tile?z=' + coords.z
          + '&x=' + coords.x + '&y=' + yTencent + '&type=vector&styleid=1'
      };
      const esriStreet = {
        id: 'esri',
        timeout: 6000,
        url: 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/'
          + coords.z + '/' + coords.y + '/' + coords.x
      };
      return [google, amapRoad, tencent, esriStreet];
    }
    const esriStreet = {
      id: 'esri',
      timeout: 6000,
      url: 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/'
        + coords.z + '/' + coords.y + '/' + coords.x
    };
    const esriTopo = {
      id: 'esri',
      timeout: 6000,
      url: 'https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/'
        + coords.z + '/' + coords.y + '/' + coords.x
    };
    const osm = {
      id: 'osm',
      timeout: 6000,
      url: 'https://tile.openstreetmap.org/' + coords.z + '/' + coords.x + '/' + coords.y + '.png'
    };
    return [google, esriStreet, esriTopo, osm];
  }

  function initMap() {
    ui.map = L.map('map', {
      zoomControl: false,
      attributionControl: true,
      minZoom: 3,
      maxZoom: 19,
      zoomSnap: 0.5,
      zoomDelta: 1,
      preferCanvas: true,
      worldCopyJump: true
    }).setView(toMapLatLng(31.230416, 121.473701), 15);

    ui.routeLayer = L.layerGroup().addTo(ui.map);
    ui.routeGeometryLayer = L.layerGroup().addTo(ui.map);
    ui.map.on('click', onMapClick);
    ui.map.on('load', () => hideMapLoading());
    setTimeout(hideMapLoading, 4500);
    ui.mapReady = true;
  }

  function hideMapLoading() {
    const node = $('mapLoading');
    if (node) {
      node.classList.add('idle');
    }
  }

  function setMapLayer(layer, persist) {
    const next = layer === 'satellite' ? 'satellite' : 'road';
    ui.mapLayer = next;
    if (!ui.mapReady) {
      return;
    }
    if (ui.roadLayer) {
      ui.map.removeLayer(ui.roadLayer);
    }
    if (ui.satelliteLayer) {
      ui.map.removeLayer(ui.satelliteLayer);
    }
    if (!ui.roadLayer) {
      ui.roadLayer = createFallbackTileLayer('road');
    }
    if (!ui.satelliteLayer) {
      ui.satelliteLayer = createFallbackTileLayer('satellite');
    }
    const active = next === 'satellite' ? ui.satelliteLayer : ui.roadLayer;
    active.on('load', hideMapLoading);
    active.addTo(ui.map);
    $('layerButton').classList.toggle('active', next === 'satellite');
    renderSettingsControls();
    updateTileProviderStatus();
    if (persist) {
      persistSettings();
    }
  }

  function createSelectedMarker(place) {
    const icon = L.divIcon({
      className: 'map-pin',
      html: '<div class="map-pin-wrap"><span class="map-pin-ring"></span><span class="map-pin-core"></span></div>',
      iconSize: [0, 0],
      iconAnchor: [0, 0]
    });
    if (!ui.selectedMarker) {
      ui.selectedMarker = L.marker(toMapLatLng(place.lat, place.lon), {
        icon: icon,
        keyboard: false,
        zIndexOffset: 900
      }).addTo(ui.map);
    } else {
      ui.selectedMarker.setLatLng(toMapLatLng(place.lat, place.lon));
    }
  }

  function createSimulationMarker(lat, lon, visible) {
    if (!validCoordinates(lat, lon)) {
      if (ui.simulationMarker) {
        ui.simulationMarker.remove();
        ui.simulationMarker = null;
      }
      return;
    }
    if (!ui.simulationMarker) {
      const icon = L.divIcon({
        className: 'sim-pin',
        html: '<div class="sim-pin-core"></div>',
        iconSize: [0, 0],
        iconAnchor: [0, 0]
      });
      ui.simulationMarker = L.marker(toMapLatLng(lat, lon), {
        icon: icon,
        interactive: false,
        keyboard: false,
        zIndexOffset: 800
      }).addTo(ui.map);
    } else {
      ui.simulationMarker.setLatLng(toMapLatLng(lat, lon));
    }
    ui.simulationMarker.setOpacity(visible ? 1 : 0);
  }

  function onMapClick(event) {
    if (ui.tab === 'diagnostics') {
      return;
    }
    const point = fromMapLatLng(event.latlng);
    if (!validCoordinates(point.lat, point.lon)) {
      return;
    }
    if (ui.tab === 'route') {
      addRoutePoint(point);
    } else {
      chooseSelectedPoint({
        lat: point.lat,
        lon: point.lon,
        label: coordinateLabel(point.lat, point.lon),
        address: '',
        source: 'map'
      }, {
        pan: false,
        reverse: true,
        save: true
      });
    }
  }

  function chooseSelectedPoint(place, options) {
    const normalized = normalizePlace(place, 'map');
    if (!normalized) {
      return;
    }
    const opts = options || {};
    ui.selected = normalized;
    if (ui.routeSeeded && ui.routePoints.length <= 1) {
      ui.routePoints = [clone(normalized)];
      ui.routeGeometry = clone(ui.routePoints);
      ui.routeFallback = false;
    }
    createSelectedMarker(normalized);
    if (opts.pan && ui.mapReady) {
      ui.map.panTo(toMapLatLng(normalized.lat, normalized.lon), { animate: true });
    }
    if (opts.save !== false) {
      saveSelectedToNative(normalized);
    }
    if (!opts.reverse) {
      ui.activeReverseId = '';
    }
    renderLocationPanel();
    if (opts.reverse) {
      requestReverseGeocode(normalized);
    }
  }

  function saveSelectedToNative(place) {
    if (!bridge) {
      return;
    }
    try {
      const data = parseJson(bridge.saveSelection(JSON.stringify(place)), null);
      if (data && ui.state) {
        ui.state.data = data;
      }
    } catch (error) {
      console.error('saveSelection failed', error);
    }
  }

  function requestReverseGeocode(place) {
    if (!bridge || !bridge.reverseGeocode) {
      return;
    }
    const id = 'reverse_' + (++ui.reverseSequence);
    ui.activeReverseId = id;
    try {
      bridge.reverseGeocode(Number(place.lat), Number(place.lon), id);
    } catch (error) {
      console.error('reverseGeocode failed', error);
    }
  }

  function onReverseGeocode(id, result) {
    if (id !== ui.activeReverseId || !ui.selected || !result) {
      return;
    }
    const updated = Object.assign({}, ui.selected, {
      label: result.label || ui.selected.label,
      address: result.address || '',
      source: result.source || ui.selected.source
    });
    if (updated.label === ui.selected.label
      && updated.address === ui.selected.address
      && updated.source === ui.selected.source) {
      return;
    }
    ui.selected = updated;
    saveSelectedToNative(updated);
    renderLocationPanel();
  }

  function onTileRequestResult(code) {
    const labels = {
      tile_added: 'quickTileAdded',
      tile_already_added: 'quickTileAlreadyAdded',
      tile_add_failed: 'quickTileAddFailed'
    };
    if (ui.state && ui.state.environment) {
      const quickTile = ui.state.environment.quickTile || {};
      quickTile.lastCode = code;
      quickTile.added = code === 'tile_added' || code === 'tile_already_added';
      ui.state.environment.quickTile = quickTile;
      renderSettingsControls();
    }
    showToast(t(labels[code] || 'quickTileAddFailed'));
    setTimeout(() => refreshState(false), 180);
  }

  function refreshState(initial, fresh) {
    if (!bridge) {
      return;
    }
    let next;
    try {
      const getState = fresh && typeof bridge.getStateJsonFresh === 'function'
        ? bridge.getStateJsonFresh : bridge.getStateJson;
      next = parseJson(getState.call(bridge), null);
    } catch (error) {
      console.error('getStateJson failed', error);
      return;
    }
    if (!next) {
      return;
    }
    ui.state = next;
    const data = next.data || {};
    const settings = data.settings || {};
    const environment = next.environment || {};
    const localeTag = String(environment.locale || navigator.language || 'en-US').toLowerCase();
    ui.systemLanguage = environment.systemLanguage === 'zh'
      || environment.systemLanguage === 'en'
      ? environment.systemLanguage
      : (localeTag.indexOf('zh') === 0 ? 'zh' : 'en');
    if (initial) {
      ui.languageSetting = normalizeLanguageSetting(settings.language);
      ui.language = resolveLanguage(ui.languageSetting);
      ui.selected = normalizePlace(data.selected, 'default') || {
        lat: 31.230416,
        lon: 121.473701,
        label: ui.language === 'en' ? "Shanghai · People's Square" : '上海 · 人民广场',
        address: ui.language === 'en' ? 'Huangpu District, Shanghai' : '上海市黄浦区',
        source: 'default'
      };
      ui.units = settings.units === 'mi' ? 'mi' : 'km';
      ui.mapLayer = settings.mapLayer === 'satellite' ? 'satellite' : 'road';
      ui.guardMode = settings.guardMode === 'standard' ? 'standard' : 'strong';
      ui.islandMode = normalizeIslandMode(settings.islandMode);
      if (ui.routePoints.length === 0) {
        ui.routePoints = [clone(ui.selected)];
        ui.routeGeometry = clone(ui.routePoints);
        ui.routeSeeded = true;
      }
      applyLocalization();
      setMapLayer(ui.mapLayer, false);
      createSelectedMarker(ui.selected);
      ui.map.setView(toMapLatLng(ui.selected.lat, ui.selected.lon), 15, { animate: false });
    } else if (!ui.selected) {
      ui.selected = normalizePlace(data.selected, 'default');
    }

    if (!initial && ui.languageSetting === 'system') {
      const resolved = resolveLanguage(ui.languageSetting);
      if (resolved !== ui.language) {
        ui.language = resolved;
        applyLocalization();
        return;
      }
    }

    const simulation = next.simulation || {};
    const error = String(simulation.lastError || '');
    if (error && error !== ui.lastToastError) {
      ui.lastToastError = error;
      showToast(errorText(error));
    }
    if (!error) {
      ui.lastToastError = '';
    }
    renderAll();
  }

  function errorText(code) {
    const key = 'error_' + code;
    return I18N[ui.language] && I18N[ui.language][key] ? t(key) : String(code || t('startFailed'));
  }

  function applyLocalization() {
    document.documentElement.lang = ui.language === 'en' ? 'en' : 'zh-CN';
    $$('[data-i18n]').forEach((node) => {
      node.textContent = t(node.getAttribute('data-i18n'));
    });
    $$('[data-i18n-aria]').forEach((node) => {
      const label = t(node.getAttribute('data-i18n-aria'));
      node.setAttribute('aria-label', label);
      node.title = label;
    });
    const input = $('searchInput');
    if (input) {
      input.placeholder = t('searchHint');
    }
    const labels = {
      settingsButton: 'settings',
      searchTrigger: 'search',
      zoomInButton: 'zoomIn',
      zoomOutButton: 'zoomOut',
      layerButton: 'mapLayer',
      recenterButton: 'selectedPoint',
      favoriteButton: 'favorites',
      copyCoordinateButton: 'copy',
      routeUndoButton: 'backward',
      routeClearButton: 'delete',
      copyReportButton: 'copy',
      shareReportButton: 'exportData'
    };
    Object.keys(labels).forEach((id) => {
      const node = $(id);
      if (node) {
        node.setAttribute('aria-label', t(labels[id]));
        node.title = t(labels[id]);
      }
    });
    renderAll();
  }

  function renderNavTitle() {
    const key = ui.tab === 'route' ? 'routeTab' : ui.tab === 'diagnostics' ? 'diagnosticsTab' : 'mapTab';
    setText('navTitle', t(key));
    setText('navSubtitle', ui.tab === 'route'
      ? waypointCountText(ui.routePoints.length)
      : ((ui.state && ui.state.versionName) || 'Local'));
    const button = $('brandButton');
    if (button) {
      button.setAttribute('aria-label', t(key));
      button.title = t(key);
    }
  }

  function renderAll() {
    renderNavTitle();
    renderStatus();
    renderLocationPanel();
    renderRoutePanel();
    if (ui.tab === 'diagnostics') {
      renderDiagnostics();
    }
    renderUpdateControls();
    renderMapRuntime();
    renderSettingsControls();
    decorateIcons();
  }

  function decorateIcons() {
    if (window.lucide && window.lucide.createIcons) {
      window.lucide.createIcons({ attrs: { 'stroke-width': 2 } });
    }
  }

  function simulationRunning() {
    return Boolean(ui.state && ui.state.simulation && ui.state.simulation.running);
  }

  function currentStatus() {
    const simulation = ui.state && ui.state.simulation ? ui.state.simulation : {};
    const blockers = ui.state && Array.isArray(ui.state.blockers) ? ui.state.blockers : [];
    if (simulation.running) {
      if (simulation.status === 'completed') {
        return { key: 'completed', label: t('engineCompleted'), className: 'warning' };
      }
      if (simulation.mode === 'route') {
        const percent = simulation.distanceMeters > 0
          ? Math.min(100, Math.round(simulation.progressMeters / simulation.distanceMeters * 100))
          : 0;
        return {
          key: 'running',
          label: t('routeRunning') + ' · ' + percent + '%',
          compactLabel: t('routeRunningCompact', { n: percent }),
          className: 'running'
        };
      }
      return {
        key: 'running',
        label: simulation.joystick ? t('activeJoystick') : t('running'),
        compactLabel: simulation.joystick ? t('activeJoystickCompact') : t('running'),
        className: 'running'
      };
    }
    if (simulation.status === 'interrupted' || simulation.wantRunning) {
      return { key: 'interrupted', label: t('interrupted'), className: 'warning' };
    }
    if (simulation.status === 'error') {
      return { key: 'error', label: t('startFailed'), className: 'error' };
    }
    if (blockers.length > 0) {
      return { key: 'blocked', label: t('needsSetup'), className: 'warning' };
    }
    return { key: 'idle', label: t('notRunning'), className: '' };
  }

  function renderStatus() {
    const status = currentStatus();
    const pill = $('statusPill');
    if (pill) {
      pill.classList.remove('running', 'warning', 'error');
      if (status.className) {
        pill.classList.add(status.className);
      }
      pill.setAttribute('aria-label', status.label);
      pill.title = status.label;
    }
    setText('statusText', status.compactLabel || status.label);
  }

  function renderLocationPanel() {
    if (!ui.selected) {
      return;
    }
    setText('selectedLabel', ui.selected.label || coordinateLabel(ui.selected.lat, ui.selected.lon));
    setText('selectedAddress', ui.selected.address || t('mapPoint') + ' · WGS-84');
    setText('latitudeText', Number(ui.selected.lat).toFixed(6));
    setText('longitudeText', Number(ui.selected.lon).toFixed(6));

    const favorites = ui.state && ui.state.data && Array.isArray(ui.state.data.favorites)
      ? ui.state.data.favorites : [];
    const liked = favorites.some((item) => samePoint(item, ui.selected));
    const favoriteButton = $('favoriteButton');
    favoriteButton.classList.toggle('liked', liked);
    favoriteButton.setAttribute('aria-label', t('favorites'));
    favoriteButton.title = t('favorites');

    const simulation = ui.state && ui.state.simulation ? ui.state.simulation : {};
    const running = Boolean(simulation.running);
    const fixedButton = $('fixedPrimaryButton');
    fixedButton.classList.toggle('stop', running);
    fixedButton.innerHTML = running
      ? '<i data-lucide="square"></i><span>' + escapeText(t('stopLocation')) + '</span>'
      : '<i data-lucide="play"></i><span>' + escapeText(t('startLocation')) + '</span>';
    const joystickButton = $('joystickButton');
    joystickButton.classList.toggle('active', Boolean(simulation.joystick));
    joystickButton.classList.toggle('stop', false);
    joystickButton.innerHTML = '<i data-lucide="move"></i><span>'
      + escapeText(simulation.joystick ? t('activeJoystick') : t('joystick')) + '</span>';

    const strip = $('activeRunStrip');
    if (running) {
      strip.hidden = false;
      if (simulation.mode === 'route') {
        const percent = simulation.distanceMeters > 0
          ? Math.min(100, Math.max(0, simulation.progressMeters / simulation.distanceMeters * 100))
          : 100;
        setText('activeRunLabel', simulation.label || t('routeRunning'));
        setText('activeRunMetric', Math.round(percent) + '% · '
          + formatDistance(simulation.progressMeters, true) + ' / '
          + formatDistance(simulation.distanceMeters, true));
        $('activeRunProgress').style.width = percent.toFixed(1) + '%';
      } else {
        setText('activeRunLabel', simulation.joystick ? t('activeJoystick') : t('fixedPoint'));
        setText('activeRunMetric', verificationLabel(simulation.verification));
        const progress = simulation.verification === 'verified' ? 100
          : simulation.verification === 'pending' ? 52
            : simulation.verification === 'mismatch' || simulation.verification === 'failed' ? 22 : 12;
        $('activeRunProgress').style.width = progress + '%';
      }
    } else {
      strip.hidden = true;
    }
  }

  function verificationLabel(value) {
    const normalized = String(value || 'unchecked');
    if (normalized === 'verified') {
      return t('verified');
    }
    if (normalized === 'pending') {
      return t('pending');
    }
    if (normalized === 'mismatch') {
      return t('mismatch');
    }
    if (normalized === 'failed' || normalized === 'blocked') {
      return t('failed');
    }
    return t('unverified');
  }

  function renderMapRuntime() {
    const simulation = ui.state && ui.state.simulation ? ui.state.simulation : {};
    const visible = Boolean(simulation.running && validCoordinates(simulation.lat, simulation.lon));
    if (visible) {
      createSimulationMarker(Number(simulation.lat), Number(simulation.lon), true);
    } else if (ui.simulationMarker) {
      ui.simulationMarker.setOpacity(0);
    }
  }

  function renderRoutePanel() {
    const pointCount = ui.routePoints.length;
    setText('waypointCount', waypointCountText(pointCount));
    const geometry = ui.routeGeometry.length >= 2 ? ui.routeGeometry : ui.routePoints;
    const meters = polylineDistance(geometry);
    const speedKmh = Math.max(1, Number(ui.routeSpeedKmh) || 5);
    const seconds = meters / 1000 / speedKmh * 3600;
    setText('routeDistance', formatDistance(meters, false));
    setText('routeDuration', meters > 0 ? formatDuration(seconds) : '0 ' + t('minutes'));
    const modeKey = ui.routeMode === 'driving' ? 'driving' : ui.routeMode === 'walking' ? 'walking' : 'straight';
    setText('routeModeValue', ui.routeCalculating ? t('routeCalculating') : t(modeKey));
    if (ui.routeFallback && ui.routeMode !== 'straight') {
      setText('routeModeValue', t(modeKey) + ' · ' + t('straight'));
    }
    $$('.route-mode-control button').forEach((button) => {
      button.classList.toggle('active', button.getAttribute('data-route-mode') === ui.routeMode);
    });

    const slider = $('routeSpeedSlider');
    const displayValue = ui.units === 'mi'
      ? ui.routeSpeedKmh / 1.609344
      : ui.routeSpeedKmh;
    slider.max = ui.units === 'mi' ? '75' : '120';
    if (document.activeElement !== slider) {
      slider.value = String(Math.max(1, Math.round(displayValue)));
    }
    setText('routeSpeedValue', Math.max(1, Math.round(displayValue)) + ' ' + (ui.units === 'mi' ? 'mph' : 'km/h'));
    $('routeLoopSwitch').checked = Boolean(ui.routeLoop);
    $('routeUndoButton').disabled = ui.routePoints.length === 0;
    $('routeClearButton').disabled = ui.routePoints.length === 0;
    $('saveRouteButton').disabled = ui.routePoints.length < 2;

    const simulation = ui.state && ui.state.simulation ? ui.state.simulation : {};
    const runningRoute = Boolean(simulation.running && simulation.mode === 'route');
    const routeButton = $('routePrimaryButton');
    routeButton.disabled = !simulation.running && ui.routePoints.length < 2;
    routeButton.classList.toggle('stop', Boolean(simulation.running));
    routeButton.innerHTML = simulation.running
      ? '<i data-lucide="square"></i><span>' + escapeText(t(runningRoute ? 'stopRoute' : 'stopLocation')) + '</span>'
      : '<i data-lucide="play"></i><span>' + escapeText(t('startRoute')) + '</span>';

    const progressStrip = $('routeProgressStrip');
    if (runningRoute) {
      progressStrip.hidden = false;
      const percent = simulation.distanceMeters > 0
        ? Math.min(100, Math.max(0, simulation.progressMeters / simulation.distanceMeters * 100))
        : 0;
      setText('routeProgressText', Math.round(percent) + '%');
      $('routeProgressFill').style.width = percent.toFixed(1) + '%';
    } else {
      progressStrip.hidden = true;
    }
    renderRouteLayers();
  }

  function waypointCountText(count) {
    return count === 1 ? t('waypointCountOne') : t('waypointCount', { n: count });
  }

  function renderRouteLayers() {
    if (!ui.mapReady || !ui.routeLayer || !ui.routeGeometryLayer) {
      return;
    }
    ui.routeLayer.clearLayers();
    ui.routeGeometryLayer.clearLayers();
    if (ui.tab !== 'route') {
      return;
    }
    const geometry = ui.routeGeometry.length >= 2 ? ui.routeGeometry : ui.routePoints;
    if (geometry.length >= 2) {
      const latlngs = geometry.map((point) => toMapLatLng(point.lat, point.lon));
      L.polyline(latlngs, {
        color: '#007aff',
        weight: 5,
        opacity: 0.9,
        lineCap: 'round',
        lineJoin: 'round',
        dashArray: ui.routeFallback && ui.routeMode !== 'straight' ? '9 8' : null
      }).addTo(ui.routeGeometryLayer);
    }
    ui.routePoints.forEach((point, index) => {
      const icon = L.divIcon({
        className: 'route-point',
        html: '<div class="route-number">' + (index + 1) + '</div>',
        iconSize: [0, 0],
        iconAnchor: [0, 0]
      });
      L.marker(toMapLatLng(point.lat, point.lon), {
        icon: icon,
        keyboard: false,
        zIndexOffset: 700 + index
      }).addTo(ui.routeLayer);
    });
  }

  function addRoutePoint(point) {
    if (!validCoordinates(point.lat, point.lon)) {
      return;
    }
    ui.routePoints.push({
      lat: Number(point.lat),
      lon: Number(point.lon),
      label: coordinateLabel(point.lat, point.lon),
      address: '',
      source: 'route'
    });
    ui.routeSeeded = false;
    ui.routeGeometry = clone(ui.routePoints);
    ui.routeFallback = false;
    renderRoutePanel();
    recalculateRoadRoute();
  }

  function setRouteMode(mode) {
    const next = mode === 'driving' || mode === 'walking' ? mode : 'straight';
    if (ui.routeMode === next) {
      return;
    }
    ui.routeMode = next;
    ui.routeFallback = false;
    if (next === 'walking') {
      ui.routeSpeedKmh = 5;
    } else if (next === 'driving') {
      ui.routeSpeedKmh = 40;
    } else {
      ui.routeSpeedKmh = 20;
    }
    ui.routeGeometry = clone(ui.routePoints);
    renderRoutePanel();
    recalculateRoadRoute();
  }

  function recalculateRoadRoute() {
    const token = ++ui.routeCalcToken;
    ui.routeFallback = false;
    if (ui.routeMode === 'straight' || ui.routePoints.length < 2 || !navigator.onLine) {
      ui.routeGeometry = clone(ui.routePoints);
      ui.routeCalculating = false;
      renderRoutePanel();
      return;
    }
    ui.routeCalculating = true;
    renderRoutePanel();
    const profile = ui.routeMode === 'walking' ? 'foot' : 'driving';
    const routeType = ui.routeMode === 'walking' ? 'foot' : 'driving';
    const path = ui.routePoints.map((point) => Number(point.lon).toFixed(6) + ',' + Number(point.lat).toFixed(6)).join(';');
    const url = 'https://routing.openstreetmap.de/routed-' + profile
      + '/route/v1/' + routeType + '/' + path
      + '?overview=full&geometries=geojson&steps=false';
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 7000);
    fetch(url, { signal: controller.signal, headers: { Accept: 'application/json' } })
      .then((response) => {
        if (!response.ok) {
          throw new Error('HTTP ' + response.status);
        }
        return response.json();
      })
      .then((json) => {
        if (token !== ui.routeCalcToken) {
          return;
        }
        const coordinates = json && json.routes && json.routes[0]
          && json.routes[0].geometry && json.routes[0].geometry.coordinates;
        if (!Array.isArray(coordinates) || coordinates.length < 2) {
          throw new Error('No route geometry');
        }
        const geometry = coordinates.map((pair) => ({ lat: Number(pair[1]), lon: Number(pair[0]) }))
          .filter((point) => validCoordinates(point.lat, point.lon));
        if (geometry.length < 2) {
          throw new Error('Invalid route geometry');
        }
        ui.routeGeometry = geometry;
        ui.routeFallback = false;
        ui.routeCalculating = false;
        renderRoutePanel();
        showToast(t('routeCalcReady'));
      })
      .catch(() => {
        if (token !== ui.routeCalcToken) {
          return;
        }
        ui.routeGeometry = clone(ui.routePoints);
        ui.routeFallback = true;
        ui.routeCalculating = false;
        renderRoutePanel();
      })
      .finally(() => clearTimeout(timer));
  }

  function routeName() {
    if (ui.routeMode === 'driving') {
      return t('routeDrivingName');
    }
    if (ui.routeMode === 'walking') {
      return t('routeWalkingName');
    }
    return t('routeStraightName');
  }

  function providerLabel(code) {
    if (code === 'system') {
      return t('providerSystem');
    }
    if (code === 'overlay') {
      return t('providerOverlay');
    }
    if (code === 'notification') {
      return t('providerNotification');
    }
    return t('providerAuto');
  }

  function islandReasonLabel(code) {
    const key = 'reason_' + String(code || '');
    const language = I18N[ui.language] || I18N.zh;
    return language[key] ? t(key) : String(code || '');
  }

  function elevatedSetupState(env) {
    const shizuku = env.shizuku || {};
    const privilege = env.privilege || {};
    if (env.fineLocation && env.mockLocation) {
      return {
        status: 'ok',
        detail: t('elevatedStandard'),
        action: '',
        actionLabel: ''
      };
    }
    if (!shizuku.supported) {
      return {
        status: 'warn',
        detail: t('shizukuUnavailable'),
        action: '',
        actionLabel: ''
      };
    }
    if (shizuku.running && shizuku.permissionGranted) {
      return {
        status: 'warn',
        detail: t('shizukuReady'),
        action: 'shizuku_setup',
        actionLabel: t('shizukuConfigure')
      };
    }
    if (privilege.rootAvailable) {
      const manager = privilege.rootManager || 'Root';
      return {
        status: 'warn',
        detail: t('rootReady', { manager }),
        action: 'root_setup',
        actionLabel: t('rootConfigure')
      };
    }
    if (shizuku.running) {
      return {
        status: 'warn',
        detail: t('shizukuPermission'),
        action: 'shizuku_setup',
        actionLabel: t('authorize')
      };
    }
    if (shizuku.installed) {
      return {
        status: 'warn',
        detail: t('shizukuStart'),
        action: 'shizuku_setup',
        actionLabel: t('goSetup')
      };
    }
    return {
      status: 'warn',
      detail: t('shizukuInstall'),
      action: 'shizuku_setup',
      actionLabel: t('goSetup')
    };
  }

  function updateUiModel() {
    const update = ui.state && ui.state.update ? ui.state.update : {};
    const status = String(update.status || 'idle');
    const progress = Math.max(0, Math.min(100, Number(update.progress || 0)));
    const currentName = update.currentVersionName || (ui.state && ui.state.versionName) || 'Local';
    const currentCode = update.currentVersionCode || (ui.state && ui.state.versionCode) || 0;
    const latestName = update.latestVersionName || '';
    const latestCode = update.latestVersionCode || 0;
    let title = t('currentVersion', { name: currentName, code: currentCode });
    let detail = t('updateIdle');
    let badge = 'IDLE';
    let buttonLabel = t('checkUpdates');
    let action = 'check';
    let disabled = false;
    let icon = 'cloud-download';
    let busy = false;
    if (status === 'checking') {
      detail = update.refreshForced ? t('updateRefreshing') : t('updateChecking');
      badge = 'CHECK';
      buttonLabel = update.refreshForced ? t('updateRefreshing') : t('updateChecking');
      disabled = true;
      busy = true;
      icon = 'refresh-cw';
    } else if (status === 'up_to_date') {
      title = latestName
        ? t('currentVersion', { name: latestName, code: latestCode })
        : title;
      detail = t('updateUpToDate');
      badge = 'LATEST';
      buttonLabel = t('checkUpdates');
      icon = 'badge-check';
    } else if (status === 'available') {
      title = t('updateAvailable', { name: latestName });
      const notes = String(update.notes || '').replace(/\s+/g, ' ').trim();
      detail = t('currentVersion', { name: currentName, code: currentCode })
        + (notes ? ' · ' + t('releaseNotes') + ': ' + notes.slice(0, 180) : '');
      badge = 'NEW';
      buttonLabel = t('downloadUpdate');
      action = 'download';
      icon = 'download';
    } else if (status === 'downloading') {
      title = t('updateAvailable', { name: latestName || '' });
      detail = t('updateDownloading', { n: Math.round(progress) });
      badge = progress + '%';
      buttonLabel = t('updateDownloading', { n: Math.round(progress) });
      disabled = true;
      busy = true;
      icon = 'loader-circle';
    } else if (status === 'ready_to_install') {
      title = t('updateAvailable', { name: latestName || '' });
      detail = t('updateReady');
      badge = 'READY';
      buttonLabel = t('installUpdate');
      action = 'install';
      icon = 'package-check';
    } else if (status === 'permission_required') {
      title = t('updateAvailable', { name: latestName || '' });
      detail = t('updatePermission');
      badge = 'ALLOW';
      buttonLabel = t('installUpdate');
      action = 'install';
      icon = 'shield-check';
    } else if (status === 'installing') {
      title = t('updateAvailable', { name: latestName || '' });
      detail = t('updateInstalling');
      badge = 'INSTALL';
      buttonLabel = t('installUpdate');
      action = 'install';
      icon = 'package-check';
    } else if (status === 'error') {
      detail = t('updateError')
        + (update.error ? ' · ' + update.error : '')
        + (update.errorDetail ? ' · ' + String(update.errorDetail).slice(0, 180) : '');
      badge = 'ERROR';
      buttonLabel = t('retryingUpdate');
      icon = 'refresh-cw';
    }
    return {
      status, progress, title, detail, badge, buttonLabel, action, disabled, icon, busy
    };
  }

  function renderUpdateControls() {
    if (!ui.state) {
      return;
    }
    const model = updateUiModel();
    const versionName = (ui.state && ui.state.versionName) || 'Virtual Location';
    const versionCode = (ui.state && ui.state.versionCode) || '-';
    document.title = 'Virtual Location · ' + versionName;
    setText('aboutVersionName', 'Virtual Location · ' + versionName);
    setText('aboutVersionCode', 'versionCode ' + versionCode);
    const diagnosticsButton = $('updateButton');
    if (diagnosticsButton) {
      diagnosticsButton.disabled = model.disabled;
      diagnosticsButton.dataset.updateAction = model.action;
      diagnosticsButton.classList.toggle('update-available',
        model.status === 'available' || model.status === 'ready_to_install'
          || model.status === 'permission_required');
      setText('updateButtonLabel', model.buttonLabel);
      const icon = diagnosticsButton.querySelector('svg, i');
      if (icon) {
        icon.outerHTML = '<i data-lucide="' + model.icon + '"></i>';
      }
    }
    setText('updateTitle', model.title);
    setText('updateDetail', model.detail);
    const badge = $('updateBadge');
    if (badge) {
      badge.textContent = model.badge;
      badge.style.background = model.status === 'error' ? '#FFE8E6'
        : model.status === 'available' || model.status === 'ready_to_install' ? '#E5F1FF'
          : model.status === 'up_to_date' ? '#E8F8ED' : 'rgba(118,118,128,.12)';
      badge.style.color = model.status === 'error' ? '#D70015'
        : model.status === 'available' || model.status === 'ready_to_install' ? '#0062CC'
          : model.status === 'up_to_date' ? '#248A3D' : '#6C6C70';
    }
    const progress = $('updateProgress');
    if (progress) {
      const show = model.status === 'downloading' || model.status === 'ready_to_install';
      progress.hidden = !show;
      const fill = $('updateProgressFill');
      if (fill) {
        fill.style.width = model.progress + '%';
      }
    }
    const settingsButton = $('settingsUpdateButton');
    if (settingsButton) {
      settingsButton.disabled = model.disabled;
      settingsButton.dataset.updateAction = model.action;
      settingsButton.classList.toggle('update-available',
        model.status === 'available' || model.status === 'ready_to_install'
          || model.status === 'permission_required');
      setText('settingsUpdateLabel', model.buttonLabel);
      const icon = settingsButton.querySelector('svg, i');
      if (icon) {
        icon.outerHTML = '<i data-lucide="' + model.icon + '"></i>';
      }
    }
    [$('updateRefreshButton'), $('settingsRefreshUpdateButton')].forEach((button) => {
      if (!button) {
        return;
      }
      button.disabled = model.status === 'checking' || model.status === 'downloading';
      button.classList.toggle('refreshing', model.status === 'checking');
    });
    decorateIcons();
  }

  function refreshUpdates(silent) {
    if (!bridge) {
      return;
    }
    if (typeof bridge.refreshUpdates !== 'function') {
      if (typeof bridge.checkForUpdates !== 'function') {
        return;
      }
      const legacyResponse = parseJson(bridge.checkForUpdates(), {});
      if (legacyResponse.accepted === false) {
        showToast(legacyResponse.detail || errorText(legacyResponse.code));
        return;
      }
      if (!silent) {
        showToast(t('updateChecking'));
      }
      setTimeout(() => refreshState(false), 320);
      setTimeout(() => refreshState(false), 1400);
      return;
    }
    const response = parseJson(bridge.refreshUpdates(), {});
    if (response.accepted === false) {
      showToast(response.detail || errorText(response.code));
      return;
    }
    if (!silent) {
      showToast(t('updateRefreshing'));
    }
    setTimeout(() => refreshState(false), 320);
    setTimeout(() => refreshState(false), 1400);
    setTimeout(() => refreshState(false), 3200);
  }

  function maybeAutoRefreshUpdates() {
    const updateState = ui.state && ui.state.update ? ui.state.update : {};
    const status = String(updateState.status || 'idle');
    if (status === 'checking' || status === 'downloading') {
      return;
    }
    const checkedAt = Number(updateState.checkedAt || 0);
    const maxAge = status === 'error' ? 30000 : 10 * 60 * 1000;
    if (!checkedAt || Date.now() - checkedAt > maxAge) {
      refreshUpdates(true);
    }
  }

  function handleUpdateAction() {
    if (!bridge) {
      return;
    }
    const model = updateUiModel();
    if (model.disabled) {
      return;
    }
    let response;
    if (model.action === 'download' && typeof bridge.downloadUpdate === 'function') {
      response = parseJson(bridge.downloadUpdate(), {});
      showToast(t('updateDownloading', { n: 0 }));
    } else if (model.action === 'install' && typeof bridge.installUpdate === 'function') {
      response = parseJson(bridge.installUpdate(), {});
      showToast(t('updateInstalling'));
    } else if (typeof bridge.refreshUpdates === 'function'
        || typeof bridge.checkForUpdates === 'function') {
      refreshUpdates(false);
      return;
    } else {
      return;
    }
    if (response && response.accepted === false) {
      showToast(response.detail || errorText(response.code));
    }
    setTimeout(() => refreshState(false), 260);
    setTimeout(() => refreshState(false), 1100);
  }

  function requestQuickTileAdd() {
    if (!bridge || typeof bridge.addQuickSettingsTile !== 'function') {
      showToast(t('quickTileManual'));
      return;
    }
    const response = parseJson(bridge.addQuickSettingsTile(), {});
    if (response.accepted === false) {
      showToast(response.code === 'tile_manual_required'
        ? t('quickTileManual')
        : t('quickTileAddFailed'));
      return;
    }
    if (response.code === 'tile_add_requested') {
      showToast(t('quickTileAddRequested'));
      setTimeout(() => refreshState(false), 420);
      setTimeout(() => refreshState(false), 1400);
    }
  }

  function renderDiagnostics() {
    if (!ui.state) {
      return;
    }
    const env = ui.state.environment || {};
    const simulation = ui.state.simulation || {};
    const blockers = Array.isArray(ui.state.blockers) ? ui.state.blockers : [];
    const checks = diagnosticChecks(env, simulation);
    const list = $('checkList');
    list.textContent = '';
    checks.forEach((check) => {
      const row = document.createElement('div');
      row.className = 'check-row ' + check.status;
      const icon = document.createElement('span');
      icon.className = 'check-icon';
      icon.innerHTML = '<i data-lucide="' + (check.status === 'ok' ? 'check' : check.status === 'neutral' ? 'circle' : 'alert-triangle') + '"></i>';
      const copy = document.createElement('div');
      copy.className = 'check-copy';
      const title = document.createElement('strong');
      title.textContent = check.title;
      const detail = document.createElement('span');
      detail.textContent = check.detail;
      copy.append(title, detail);
      row.append(icon, copy);
      if (check.action) {
        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'check-action';
        button.setAttribute('data-check-action', check.action);
        button.innerHTML = '<span>' + escapeText(check.actionLabel) + '</span><i data-lucide="chevron-right"></i>';
        row.append(button);
      }
      list.append(row);
    });

    const hero = $('diagnosticHero');
    hero.classList.remove('ready', 'running', 'warning', 'error');
    let heroClass;
    let heroTitle;
    let heroSubtitle;
    let heroIcon;
    if (simulation.running) {
      heroClass = 'running';
      heroTitle = currentStatus().label;
      heroSubtitle = simulation.mode === 'route'
        ? t('routeProgress') + ' · ' + Math.round((simulation.progressMeters || 0) / Math.max(1, simulation.distanceMeters || 1) * 100) + '%'
        : t('fixedPoint') + ' · ' + verificationLabel(simulation.verification);
      heroIcon = 'navigation';
    } else if (simulation.status === 'error') {
      heroClass = 'error';
      heroTitle = t('startFailed');
      heroSubtitle = errorText(simulation.lastError);
      heroIcon = 'triangle-alert';
    } else if (blockers.length > 0) {
      heroClass = 'warning';
      heroTitle = t('needsSetup');
      heroSubtitle = t('setupDetail', { n: blockers.length });
      heroIcon = 'settings-2';
    } else {
      heroClass = 'ready';
      heroTitle = t('ready');
      heroSubtitle = t('readyDetail');
      heroIcon = 'map-pin';
    }
    hero.classList.add(heroClass);
    setText('heroStatusTitle', heroTitle);
    setText('heroStatusSubtitle', heroSubtitle);
    $('heroStatusIcon').innerHTML = '<i data-lucide="' + heroIcon + '"></i>';
    const mainDiagnosticButton = $('diagnosticPrimaryButton');
    mainDiagnosticButton.classList.toggle('stop', Boolean(simulation.running));
    mainDiagnosticButton.innerHTML = simulation.running
      ? '<i data-lucide="square"></i><span>' + escapeText(t('stopLocation')) + '</span>'
      : '<i data-lucide="play"></i><span>' + escapeText(t('startLocation')) + '</span>';

    setText('engineBadge', simulation.running
      ? (simulation.status === 'completed' ? t('engineCompleted').toUpperCase() : t('engineRunning').toUpperCase())
      : (simulation.status === 'error' ? t('engineError').toUpperCase() : t('engineIdle').toUpperCase()));
    const engineBadge = $('engineBadge');
    engineBadge.style.background = simulation.running ? '#E8F8ED'
      : simulation.status === 'error' ? '#FFE8E6' : 'rgba(118,118,128,.12)';
    engineBadge.style.color = simulation.running ? '#248A3D'
      : simulation.status === 'error' ? '#D70015' : '#6C6C70';
    setText('engineMode', simulation.mode === 'route' ? t('routeTab') : t('fixedPoint'));
    setText('engineVerification', verificationLabel(simulation.verification));
    const providers = Array.isArray(simulation.providers) ? simulation.providers : [];
    setText('engineProviders', providers.length ? providers.join(' · ') : t('none'));
    setText('engineElapsed', formatElapsed(simulation.elapsedMs));
    const guardStandard = simulation.guardMode === 'standard';
    const guardInterval = Math.max(100, Number(simulation.guardIntervalMs)
      || (guardStandard ? 1000 : 500));
    const guardSeconds = guardInterval % 1000 === 0
      ? String(guardInterval / 1000) : (guardInterval / 1000).toFixed(1);
    setText('engineGuard', (guardStandard ? t('guardStandard') : t('guardStrong'))
      + ' · ' + guardSeconds + 's');
    setText('engineCorrections', String(Math.max(0, Number(simulation.guardCorrections) || 0)));
    let detail = simulation.verificationDetail || simulation.lastError || '';
    if (detail && /^[a-z0-9_]+$/.test(detail)) {
      detail = errorText(detail);
    }
    if (simulation.lastGuardAction) {
      detail = (detail ? detail + ' · ' : '') + simulation.lastGuardAction;
    }
    setText('engineDetail', detail || t('none'));
    $('diagnosticJoystickButton').innerHTML = '<i data-lucide="move"></i><span>'
      + escapeText(simulation.joystick ? t('activeJoystick') : t('joystick')) + '</span>';
    $('diagnosticStopButton').hidden = !simulation.running;

    const island = env.island || {};
    const shizuku = env.shizuku || {};
    const privilege = env.privilege || {};
    const provider = island.provider
      || simulation.islandProvider
      || (env.liveCapsule ? 'system' : 'notification');
    const preference = island.preference || ui.islandMode;
    setText('capabilityPolicy', providerLabel(preference) + ' → ' + providerLabel(provider));
    setText('capabilitySurface', providerLabel(provider));
    setText('capabilityPrivilege',
      privilege.deviceOwner ? t('elevatedDeviceOwner')
        : privilege.profileOwner ? t('elevatedProfileOwner')
        : (env.fineLocation && env.mockLocation) ? t('elevatedStandard')
        : shizuku.running && shizuku.permissionGranted ? t('elevatedShizukuReady')
          : t('elevatedNormal'));
    const shizukuText = !shizuku.supported ? t('shizukuUnavailable')
      : shizuku.running && shizuku.permissionGranted ? t('shizukuReady')
        : shizuku.running ? t('shizukuPermission')
          : shizuku.installed ? t('shizukuStart') : t('shizukuMissing');
    setText('capabilityShizuku', shizukuText);
    setText('capabilityDeviceOwner',
      privilege.deviceOwner ? t('ownerDetected')
        : privilege.profileOwner ? t('elevatedProfileOwner')
          : privilege.dhizukuInstalled ? t('dhizukuDetected') : t('ownerNone'));
    const rootManager = privilege.rootManager || 'Root';
    setText('capabilityRoot',
      privilege.rootGranted ? t('rootGranted', { manager: rootManager })
        : privilege.rootAvailable ? t('rootDetected', { manager: rootManager })
          : t('rootNotDetected'));
    const shizukuResult = shizuku.lastAction
      ? (shizuku.lastOk ? t('shizukuSetupComplete') : shizuku.lastMessage || shizuku.lastAction)
      : '';
    const reason = islandReasonLabel(island.reason || '');
    const dhizuku = privilege.dhizukuInstalled ? t('dhizukuDetected') : '';
    const rootResult = privilege.lastAction && privilege.lastAction.indexOf('root_') === 0
      ? (privilege.lastOk ? t('rootComplete') : privilege.lastMessage || privilege.lastAction)
      : '';
    setText('capabilityReason',
      [reason, shizukuResult, rootResult, dhizuku].filter(Boolean).join(' · ') || t('none'));

    setText('deviceModel', [env.manufacturer, env.model].filter(Boolean).join(' ') || t('deviceUnknown'));
    setText('deviceAndroid', (env.androidRelease || '-') + ' / API ' + (env.sdkInt || '-'));
    setText('devicePatch', env.securityPatch || '-');
    setText('devicePackage', ui.state.packageName || '-');
    setText('deviceVersion', (ui.state.versionName || '-') + ' · ' + (ui.state.versionCode || '-'));
    const snapshot = ui.state.diagnostics || {};
    const deviceSnapshot = snapshot.device || {};
    const systemSnapshot = snapshot.system || {};
    const displaySnapshot = snapshot.display || {};
    const memorySnapshot = snapshot.memory || {};
    const storageSnapshot = snapshot.storage || {};
    const batterySnapshot = snapshot.battery || {};
    const networkSnapshot = snapshot.network || {};
    const locationSnapshot = snapshot.location || {};
    setText('deviceLocale', [systemSnapshot.locale, systemSnapshot.timezone].filter(Boolean).join(' · ') || '-');
    setText('deviceHardware', [
      deviceSnapshot.socManufacturer, deviceSnapshot.socModel, deviceSnapshot.supportedAbis
    ].filter(Boolean).join(' · ') || '-');
    setText('deviceDisplay', displaySnapshot.widthDp
      ? displaySnapshot.widthDp + ' × ' + displaySnapshot.heightDp + ' dp · '
        + displaySnapshot.densityDpi + ' dpi · ' + Number(systemSnapshot.fontScale || 1).toFixed(2) + '×'
      : '-');
    setText('deviceMemory', memorySnapshot.totalBytes
      ? formatBytes(memorySnapshot.availableBytes) + ' / ' + formatBytes(memorySnapshot.totalBytes)
        + (memorySnapshot.lowMemory ? ' · LOW' : '')
      : '-');
    setText('deviceStorage', storageSnapshot.dataTotalBytes
      ? formatBytes(storageSnapshot.dataAvailableBytes) + ' / ' + formatBytes(storageSnapshot.dataTotalBytes)
      : '-');
    const batteryValue = Number(batterySnapshot.percent);
    setText('deviceBattery', Number.isFinite(batteryValue) && batteryValue >= 0
      ? batteryValue + '% · ' + (batterySnapshot.charging ? 'CHARGING' : 'ON BATTERY')
        + ' · ' + Number(batterySnapshot.temperatureC || 0).toFixed(1) + '°C'
      : '-');
    const transports = [];
    if (networkSnapshot.wifi) transports.push('Wi-Fi');
    if (networkSnapshot.cellular) transports.push('Cellular');
    if (networkSnapshot.ethernet) transports.push('Ethernet');
    if (networkSnapshot.vpn) transports.push('VPN');
    setText('deviceNetwork', [transports.join('+') || (networkSnapshot.available ? 'Connected' : 'Offline'),
      networkSnapshot.validated ? 'VALIDATED' : 'UNVALIDATED',
      networkSnapshot.metered ? 'METERED' : 'UNMETERED'].join(' · '));
    const providerNames = Array.isArray(locationSnapshot.providers)
      ? locationSnapshot.providers.map((item) => item.name + (item.enabled ? ' ✓' : ' ×')).join(' · ')
      : '';
    setText('deviceProviders', providerNames || '-');
    decorateIcons();
  }

  function diagnosticChecks(env, simulation) {
    const island = env.island || {};
    const provider = island.provider || (env.liveCapsule ? 'system' : 'notification');
    const liveStatus = provider === 'notification'
      && island.reason === 'island_setup_required' ? 'fail'
      : provider === 'notification' ? 'warn' : 'ok';
    let liveAction = '';
    if (liveStatus !== 'ok') {
      if (island.reason === 'overlay_permission_required'
          || island.reason === 'notifications_only'
          || (island.notificationsAllowed !== false && island.overlayGranted === false)) {
        liveAction = 'overlay';
      } else {
        liveAction = 'request_notifications';
      }
    }
    const elevated = elevatedSetupState(env);
    return [
      {
        title: t('locationPermission'),
        detail: t('permLocationDetail'),
        status: env.fineLocation ? 'ok' : 'fail',
        action: env.fineLocation ? '' : 'permission_location',
        actionLabel: env.fineLocation ? '' : t('authorize')
      },
      {
        title: t('mockPermission'),
        detail: t('permMockDetail'),
        status: env.mockLocation ? 'ok' : 'fail',
        action: env.mockLocation ? '' : 'permission_mock_location',
        actionLabel: env.mockLocation ? '' : t('goSetup')
      },
      {
        title: t('locationSwitch'),
        detail: t('switchDetail'),
        status: env.locationEnabled ? 'ok' : 'fail',
        action: env.locationEnabled ? '' : 'location_switch_off',
        actionLabel: env.locationEnabled ? '' : t('goSetup')
      },
      {
        title: t('developerOptions'),
        detail: t('devDetail'),
        status: env.developerOptions ? 'ok' : 'warn',
        action: env.developerOptions ? '' : 'developer_options',
        actionLabel: env.developerOptions ? '' : t('goSetup')
      },
      {
        title: t('notifications'),
        detail: env.notifications ? t('granted') : t('notifDetail'),
        status: env.notifications ? 'ok' : 'warn',
        action: env.notifications ? '' : 'request_notifications',
        actionLabel: env.notifications ? '' : t('authorize')
      },
      {
        title: t('batteryOptimization'),
        detail: env.batteryExempt ? t('exempt') : t('batteryDetail'),
        status: env.batteryExempt ? 'ok' : 'warn',
        action: env.batteryExempt ? '' : 'battery',
        actionLabel: env.batteryExempt ? '' : t('goSetup')
      },
      {
        title: t('overlayPermission'),
        detail: env.overlay ? t('allowed') : t('overlayDetail'),
        status: env.overlay ? 'ok' : 'warn',
        action: env.overlay ? '' : 'overlay',
        actionLabel: env.overlay ? '' : t('goSetup')
      },
      {
        title: t('liveCapsule'),
        detail: providerLabel(provider),
        status: liveStatus,
        action: liveAction,
        actionLabel: liveAction ? t('goSetup') : ''
      },
      {
        title: t('elevatedSetup'),
        detail: elevated.detail,
        status: elevated.status,
        action: elevated.action,
        actionLabel: elevated.actionLabel
      },
      {
        title: t('serviceState'),
        detail: env.serviceRunning ? t('serviceRunning') : t('serviceStopped'),
        status: env.serviceRunning ? 'ok' : 'neutral',
        action: env.serviceRunning ? '' : '',
        actionLabel: ''
      }
    ];
  }

  function showRequiredSheet(blockers) {
    const codes = Array.isArray(blockers) ? blockers : [];
    const list = $('requiredList');
    list.textContent = '';
    if (codes.length === 0) {
      closeSheets();
      return;
    }
    const meta = {
      permission_location: { title: t('locationPermission'), detail: t('permLocationDetail'), icon: 'map-pin' },
      permission_mock_location: { title: t('mockPermission'), detail: t('permMockDetail'), icon: 'mouse-pointer-2' },
      location_switch_off: { title: t('locationSwitch'), detail: t('switchDetail'), icon: 'satellite-dish' }
    };
    codes.forEach((code) => {
      const info = meta[code] || { title: errorText(code), detail: code, icon: 'alert-triangle' };
      const row = document.createElement('div');
      row.className = 'required-item';
      const icon = document.createElement('span');
      icon.className = 'check-icon';
      icon.innerHTML = '<i data-lucide="' + info.icon + '"></i>';
      const copy = document.createElement('div');
      copy.className = 'check-copy';
      const strong = document.createElement('strong');
      strong.textContent = info.title;
      const span = document.createElement('span');
      span.textContent = info.detail;
      copy.append(strong, span);
      const button = document.createElement('button');
      button.type = 'button';
      button.textContent = code === 'permission_location' ? t('authorize') : t('goSetup');
      button.setAttribute('data-required-action', code);
      row.append(icon, copy, button);
      list.append(row);
    });
    openSheet('requiredSheet');
    decorateIcons();
  }

  function handleRequiredAction(code) {
    if (code === 'permission_location') {
      if (bridge) {
        bridge.requestLocationPermission();
      }
    } else if (bridge) {
      bridge.openSetting(code);
    }
  }

  function handleCheckAction(action) {
    if (action === 'request_notifications') {
      if (bridge) {
        bridge.requestNotificationPermission();
      }
      return;
    }
    if (action === 'shizuku_setup') {
      runShizukuSetup();
      return;
    }
    if (action === 'root_setup') {
      runRootSetup();
      return;
    }
    if (bridge) {
      bridge.openSetting(action);
    }
  }

  function runShizukuSetup() {
    if (!bridge || typeof bridge.prepareWithShizuku !== 'function') {
      return;
    }
    const result = parseJson(bridge.prepareWithShizuku(), {});
    if (!result.accepted) {
      if (result.code === 'shizuku_missing' || result.code === 'shizuku_not_running') {
        showToast(result.code === 'shizuku_missing' ? t('shizukuInstall') : t('shizukuStart'));
        bridge.openSetting('shizuku_manager');
      } else if (result.code === 'unsupported_android') {
        showToast(t('shizukuUnavailable'));
      } else {
        showToast(result.detail || errorText(result.code));
      }
      return;
    }
    if (result.code === 'shizuku_permission_requested') {
      showToast(t('shizukuPermissionRequested'));
    } else if (result.code === 'shizuku_configuring') {
      showToast(t('shizukuConfiguring'));
    } else {
      showToast(result.detail || t('settingsSaved'));
    }
    setTimeout(() => refreshState(false), 800);
    setTimeout(() => refreshState(false), 1800);
  }

  function runRootSetup() {
    if (!bridge || typeof bridge.prepareWithRoot !== 'function') {
      return;
    }
    const result = parseJson(bridge.prepareWithRoot(), {});
    if (!result.accepted) {
      showToast(result.code === 'root_not_detected'
        ? t('rootNotDetected') : result.detail || errorText(result.code));
      return;
    }
    showToast(result.code === 'root_requested'
      ? t('rootConfiguring') : result.detail || t('settingsSaved'));
    setTimeout(() => refreshState(false), 900);
    setTimeout(() => refreshState(false), 1900);
  }

  function startFixedAction() {
    if (!ui.selected) {
      return;
    }
    if (!bridge) {
      return;
    }
    const response = parseJson(bridge.startFixed(JSON.stringify(ui.selected)), {});
    if (!response.accepted) {
      showRequiredSheet(response.blockers || (ui.state && ui.state.blockers) || []);
      return;
    }
    showToast(t('startQueued'));
    setTimeout(() => refreshState(false), 450);
  }

  function stopAction() {
    if (bridge) {
      bridge.stopSimulation();
      showToast(t('stopQueued'));
      setTimeout(() => refreshState(false), 350);
    }
  }

  function handleFixedPrimary() {
    if (simulationRunning()) {
      stopAction();
    } else {
      startFixedAction();
    }
  }

  function handleJoystickAction() {
    if (!ui.state || !bridge) {
      return;
    }
    const env = ui.state.environment || {};
    const simulation = ui.state.simulation || {};
    if (!env.overlay) {
      showToast(t('joystickNeedsOverlay'));
      bridge.openSetting('overlay');
      return;
    }
    if (simulation.running && simulation.mode !== 'fixed') {
      showToast(t('routeActiveOnlyFixed'));
      return;
    }
    if (simulation.joystick) {
      bridge.hideJoystick();
      showToast(t('stopQueued'));
      setTimeout(() => refreshState(false), 300);
      return;
    }
    if (simulation.running) {
      bridge.showJoystick();
      showToast(t('joystickQueued'));
      setTimeout(() => refreshState(false), 350);
      return;
    }
    const response = parseJson(bridge.startFixed(JSON.stringify(ui.selected)), {});
    if (!response.accepted) {
      showRequiredSheet(response.blockers || (ui.state && ui.state.blockers) || []);
      return;
    }
    showToast(t('joystickQueued'));
    setTimeout(() => {
      bridge.showJoystick();
      refreshState(false);
    }, 750);
  }

  function saveRouteAction() {
    if (ui.routePoints.length < 2 || !bridge) {
      showToast(t('routeEmpty'));
      return;
    }
    const geometry = ui.routeGeometry.length >= 2 ? ui.routeGeometry : ui.routePoints;
    const payload = {
      name: routeName() + ' · ' + ui.routePoints.length,
      mode: ui.routeMode,
      modeLabel: routeName(),
      points: geometry.map((point) => [Number(point.lat), Number(point.lon)]),
      distanceMeters: polylineDistance(geometry)
    };
    const data = parseJson(bridge.saveRoute(JSON.stringify(payload)), null);
    if (data && ui.state) {
      ui.state.data = data;
    }
    showToast(t('routeSaved'));
    refreshState(false);
  }

  function startRouteAction() {
    if (simulationRunning()) {
      stopAction();
      return;
    }
    if (ui.routePoints.length < 2 || !bridge) {
      showToast(t('routeEmpty'));
      return;
    }
    const geometry = ui.routeGeometry.length >= 2 ? ui.routeGeometry : ui.routePoints;
    const speedMps = Math.max(0.1, ui.routeSpeedKmh / 3.6);
    const payload = {
      name: routeName() + ' · ' + ui.routePoints.length,
      points: geometry.map((point) => [Number(point.lat), Number(point.lon)]),
      speedMps: speedMps,
      loop: Boolean(ui.routeLoop)
    };
    const response = parseJson(bridge.startRoute(JSON.stringify(payload)), {});
    if (!response.accepted) {
      if (Array.isArray(response.blockers) && response.blockers.length) {
        showRequiredSheet(response.blockers);
      } else {
        showToast(errorText(response.code));
      }
      return;
    }
    showToast(t('startQueued'));
    setTimeout(() => refreshState(false), 450);
  }

  function renderSettingsControls() {
    $$('[data-setting-language]').forEach((button) => {
      button.classList.toggle('active', button.getAttribute('data-setting-language') === ui.languageSetting);
    });
    $$('[data-setting-units]').forEach((button) => {
      button.classList.toggle('active', button.getAttribute('data-setting-units') === ui.units);
    });
    $$('[data-setting-layer]').forEach((button) => {
      button.classList.toggle('active', button.getAttribute('data-setting-layer') === ui.mapLayer);
    });
    $$('[data-setting-guard]').forEach((button) => {
      button.classList.toggle('active', button.getAttribute('data-setting-guard') === ui.guardMode);
    });
    $$('[data-setting-island]').forEach((button) => {
      button.classList.toggle('active', button.getAttribute('data-setting-island') === ui.islandMode);
    });
    updateTileProviderStatus();
    const quickTile = ui.state && ui.state.environment && ui.state.environment.quickTile
      ? ui.state.environment.quickTile : {};
    const addTileButton = $('addQuickTileButton');
    const addTileLabel = $('addQuickTileLabel');
    if (addTileButton && addTileLabel) {
      const added = Boolean(quickTile.added);
      addTileButton.classList.toggle('added', added);
      addTileLabel.removeAttribute('data-i18n');
      addTileLabel.textContent = added ? t('quickTileAddedLabel') : t('addQuickTile');
      addTileButton.setAttribute('aria-label', addTileLabel.textContent);
      addTileButton.title = addTileLabel.textContent;
    }
  }

  function persistSettings() {
    if (!bridge) {
      return;
    }
    try {
      const data = parseJson(bridge.updateSettings(JSON.stringify({
        language: ui.languageSetting,
        units: ui.units,
        mapLayer: ui.mapLayer,
        guardMode: ui.guardMode,
        islandMode: ui.islandMode
      })), null);
      if (data && ui.state) {
        ui.state.data = data;
      }
    } catch (error) {
      console.error('updateSettings failed', error);
    }
  }

  function updateSetting(kind, value) {
    if (kind === 'language') {
      ui.languageSetting = normalizeLanguageSetting(value);
      ui.language = resolveLanguage(ui.languageSetting);
      applyLocalization();
    } else if (kind === 'units') {
      ui.units = value === 'mi' ? 'mi' : 'km';
      renderAll();
    } else if (kind === 'layer') {
      setMapLayer(value, false);
    } else if (kind === 'guard') {
      ui.guardMode = value === 'standard' ? 'standard' : 'strong';
      renderSettingsControls();
    } else if (kind === 'island') {
      ui.islandMode = normalizeIslandMode(value);
    }
    persistSettings();
    refreshState(false);
  }

  function openSearch() {
    openSheet('searchSheet');
    const input = $('searchInput');
    input.value = '';
    $('searchClearButton').hidden = true;
    setText('searchStatus', '');
    renderEmptySearch();
    setTimeout(() => input.focus(), 180);
  }

  function openSettings() {
    renderSettingsControls();
    openSheet('settingsSheet');
    setTimeout(maybeAutoRefreshUpdates, 220);
  }

  function openSheet(id) {
    ui.sheet = id;
    const backdrop = $('sheetBackdrop');
    backdrop.hidden = false;
    backdrop.classList.remove('sheet-active-drag', 'sheet-dismissing');
    backdrop.style.removeProperty('opacity');
    $$('.sheet').forEach((sheet) => {
      resetSheetMotion(sheet);
      sheet.hidden = sheet.id !== id;
    });
    triggerHaptic('selection');
  }

  function closeSheets() {
    ui.sheet = null;
    const backdrop = $('sheetBackdrop');
    backdrop.hidden = true;
    backdrop.classList.remove('sheet-active-drag', 'sheet-dismissing');
    backdrop.style.removeProperty('opacity');
    $$('.sheet').forEach((sheet) => {
      resetSheetMotion(sheet);
      sheet.hidden = true;
    });
    const input = $('searchInput');
    if (input) {
      input.blur();
    }
  }

  function resetSheetMotion(sheet) {
    if (!sheet) {
      return;
    }
    sheet.classList.remove('sheet-dragging', 'sheet-settling', 'sheet-settled', 'sheet-dismissing');
    sheet.style.removeProperty('--sheet-drag');
  }

  function renderEmptySearch() {
    const list = $('searchResults');
    list.textContent = '';
    const favorites = ui.state && ui.state.data && Array.isArray(ui.state.data.favorites)
      ? ui.state.data.favorites : [];
    const recents = ui.state && ui.state.data && Array.isArray(ui.state.data.recents)
      ? ui.state.data.recents : [];
    if (favorites.length) {
      list.append(resultSection(t('favorites'), favorites, 'favorite'));
    }
    if (recents.length) {
      list.append(resultSection(t('recent'), recents, 'history'));
    }
    if (!favorites.length && !recents.length) {
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.textContent = t('noRecent');
      list.append(empty);
    }
  }

  function resultSection(titleText, items, iconName) {
    const section = document.createElement('div');
    const heading = document.createElement('div');
    heading.className = 'result-section-label';
    heading.textContent = titleText;
    section.append(heading);
    items.forEach((item) => {
      section.append(resultItem(item, iconName, item.id || ''));
    });
    return section;
  }

  function resultItem(item, iconName, id) {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'result-item';
    button.setAttribute('data-result-id', id || '');
    button.setAttribute('data-lat', Number(item.lat));
    button.setAttribute('data-lon', Number(item.lon));
    const icon = document.createElement('span');
    icon.className = 'result-icon ' + (iconName === 'history' ? 'history' : iconName === 'favorite' ? 'favorite' : '');
    icon.innerHTML = '<i data-lucide="' + (iconName === 'history' ? 'history' : iconName === 'favorite' ? 'heart' : 'map-pin') + '"></i>';
    const copy = document.createElement('span');
    copy.className = 'result-copy';
    const strong = document.createElement('strong');
    strong.textContent = item.label || coordinateLabel(item.lat, item.lon);
    const detail = document.createElement('span');
    detail.textContent = item.address || coordinateLabel(item.lat, item.lon);
    copy.append(strong, detail);
    const meta = document.createElement('span');
    meta.className = 'result-meta';
    meta.textContent = item.updatedAt ? formatTime(item.updatedAt) : item.source === 'coordinates' ? 'WGS-84' : '';
    button.append(icon, copy, meta);
    return button;
  }

  function handleSearchInput() {
    const input = $('searchInput');
    const query = input.value.trim();
    $('searchClearButton').hidden = query.length === 0;
    clearTimeout(ui.searchTimer);
    if (!query) {
      ui.activeSearchId = '';
      setText('searchStatus', '');
      renderEmptySearch();
      decorateIcons();
      return;
    }
    setText('searchStatus', t('searching'));
    ui.activeSearchId = '';
    ui.searchTimer = setTimeout(() => {
      const id = 'search_' + (++ui.searchSequence);
      ui.activeSearchId = id;
      if (bridge && bridge.searchPlaces) {
        bridge.searchPlaces(query, id);
      }
    }, 320);
  }

  function onSearch(id, result) {
    if (id !== ui.activeSearchId) {
      return;
    }
    const list = $('searchResults');
    list.textContent = '';
    const items = result && Array.isArray(result.items) ? result.items : [];
    if (items.length === 0) {
      setText('searchStatus', t('noResults'));
      const empty = document.createElement('div');
      empty.className = 'empty-state';
      empty.textContent = t('noResults');
      list.append(empty);
      return;
    }
    setText('searchStatus', items.length + ' · ' + t('search'));
    items.forEach((item) => list.append(resultItem(item, 'search', 'search')));
    decorateIcons();
  }

  function chooseSearchResult(button) {
    const lat = Number(button.getAttribute('data-lat'));
    const lon = Number(button.getAttribute('data-lon'));
    const id = button.getAttribute('data-result-id');
    const labelNode = button.querySelector('.result-copy strong');
    const addressNode = button.querySelector('.result-copy span');
    let label = labelNode ? labelNode.textContent : '';
    const address = addressNode ? addressNode.textContent : '';
    selectPlaceByCoordinates(lat, lon, label, address, id);
  }

  function selectPlaceByCoordinates(lat, lon, label, address, id) {
    if (!validCoordinates(lat, lon)) {
      return;
    }
    const source = String(id || '').indexOf('place_') === 0 ? 'favorite' : 'search';
    ui.searchSequence += 1;
    closeSheets();
    chooseSelectedPoint({
      lat: lat,
      lon: lon,
      label: label || coordinateLabel(lat, lon),
      address: address || '',
      source: source
    }, {
      pan: true,
      reverse: source !== 'search' && !address,
      save: true
    });
    setTab('map');
  }

  function toggleFavorite() {
    if (!ui.selected || !bridge) {
      return;
    }
    const favorites = ui.state && ui.state.data && Array.isArray(ui.state.data.favorites)
      ? ui.state.data.favorites : [];
    const existed = favorites.some((item) => samePoint(item, ui.selected));
    try {
      const data = parseJson(bridge.toggleFavorite(JSON.stringify(ui.selected)), null);
      if (data && ui.state) {
        ui.state.data = data;
      }
      showToast(t(existed ? 'favoriteRemoved' : 'favoriteAdded'));
      renderLocationPanel();
      decorateIcons();
    } catch (error) {
      console.error('toggleFavorite failed', error);
    }
  }

  function copyCoordinate() {
    if (!ui.selected || !bridge) {
      return;
    }
    const value = Number(ui.selected.lat).toFixed(6) + ', ' + Number(ui.selected.lon).toFixed(6);
    bridge.copyText(value);
    showToast(t('copied'));
  }

  function clearRecents() {
    if (!bridge) {
      return;
    }
    const data = parseJson(bridge.clearRecents(), null);
    if (data && ui.state) {
      ui.state.data = data;
    }
    showToast(t('recentsCleared'));
  }

  function exportLocalData() {
    if (!bridge) {
      return;
    }
    const object = parseJson(bridge.exportData(), {});
    bridge.shareText(JSON.stringify(object, null, 2), t('exportTitle'));
    showToast(t('dataShared'));
  }

  function buildDiagnosticReport() {
    const env = ui.state && ui.state.environment ? ui.state.environment : {};
    const simulation = ui.state && ui.state.simulation ? ui.state.simulation : {};
    return JSON.stringify({
      format: 'virtual-location-diagnostics',
      generatedAt: new Date().toISOString(),
      app: {
        packageName: ui.state ? ui.state.packageName : '',
        versionName: ui.state ? ui.state.versionName : '',
        versionCode: ui.state ? ui.state.versionCode : 0
      },
      device: env,
      deviceSnapshot: ui.state ? ui.state.diagnostics || {} : {},
      checks: diagnosticChecks(env, simulation),
      update: ui.state ? ui.state.update || {} : {},
      simulation: simulation
    }, null, 2);
  }

  function copyDiagnosticReport() {
    if (!bridge) {
      return;
    }
    bridge.copyText(buildDiagnosticReport());
    showToast(t('reportCopied'));
  }

  function shareDiagnosticReport() {
    if (!bridge) {
      return;
    }
    bridge.shareText(buildDiagnosticReport(), t('reportTitle'));
    showToast(t('dataShared'));
  }

  function setTab(tab, options) {
    const next = tab === 'route' || tab === 'diagnostics' ? tab : 'map';
    const tabOrder = ['map', 'route', 'diagnostics'];
    const changed = ui.tab !== next;
    const animateIndicator = !options || options.animateIndicator !== false;
    ui.tab = next;
    if (changed) {
      triggerHaptic('selection');
    }
    if (next === 'diagnostics') {
      clearTimeout(ui.toastTimer);
      $('toast').classList.remove('show');
      $('diagnosticsToast').hidden = true;
      setTimeout(maybeAutoRefreshUpdates, 260);
    }
    document.body.setAttribute('data-tab', next);
    $('locationPanel').hidden = next !== 'map';
    $('routePanel').hidden = next !== 'route';
    $('searchTrigger').hidden = next !== 'map';
    $('routeToolbar').style.display = next === 'route' ? 'flex' : 'none';
    $('diagnosticsPage').style.display = next === 'diagnostics' ? 'block' : 'none';
    $('mapTools').hidden = next === 'diagnostics';
    $('mapLoading').hidden = next === 'diagnostics';
    $$('.bottom-nav button').forEach((button) => {
      button.classList.toggle('active', button.getAttribute('data-tab') === next);
    });
    const indicator = $('tabIndicator');
    if (indicator && animateIndicator) {
      if (ui.cancelCapsuleSpring) {
        ui.cancelCapsuleSpring();
      }
      positionTabIndicator(tabOrder.indexOf(next), true);
    }
    if (next === 'route' && ui.routePoints.length === 0 && ui.selected) {
      ui.routePoints = [clone(ui.selected)];
      ui.routeGeometry = clone(ui.routePoints);
      ui.routeSeeded = true;
    }
    if (next !== 'diagnostics' && ui.mapReady) {
      setTimeout(() => ui.map.invalidateSize({ pan: false, animate: false }), 30);
    }
    const entering = next === 'map' ? $('locationPanel')
      : next === 'route' ? $('routePanel') : $('diagnosticsPage');
    if (entering) {
      entering.classList.remove('tab-enter');
      void entering.offsetWidth;
      entering.classList.add('tab-enter');
    }
    renderAll();
  }

  function positionTabIndicator(index, animate) {
    const indicator = $('tabIndicator');
    const nav = document.querySelector('.bottom-nav');
    if (!indicator || !nav) {
      return;
    }
    if (ui.cancelCapsuleSpring) {
      ui.cancelCapsuleSpring();
    }
    const step = (nav.clientWidth - 12) / 3;
    if (animate === false) {
      indicator.style.transition = 'none';
    } else {
      indicator.style.removeProperty('transition');
    }
    indicator.style.transform = 'translate3d(' + (index * step) + 'px,0,0) scale3d(1,1,1)';
  }

  function bindCapsuleDrag() {
    const nav = document.querySelector('.bottom-nav');
    const indicator = $('tabIndicator');
    if (!nav || !indicator) {
      return;
    }
    const order = ['map', 'route', 'diagnostics'];
    const buttons = $$('.bottom-nav button[data-tab]', nav);
    let dragging = false;
    let pointerId = null;
    let startX = 0;
    let lastX = 0;
    let lastAt = 0;
    let velocity = 0;
    let startOffset = 0;
    let offset = 0;
    let step = 0;
    let moved = false;
    let suppressClick = false;
    let downTab = '';
    let dragSource = '';
    let boundaryLatched = false;
    let springFrame = 0;
    let springToken = 0;
    let displayedEnergy = 0;
    let displayedShift = 0;

    const rubberBand = (overshoot) => {
      const dimension = Math.max(1, step);
      const distance = Math.max(0, overshoot);
      return (1 - (1 / ((distance * 0.55 / dimension) + 1))) * dimension * 0.55;
    };
    const buttonMotionProperties = [
      '--tab-proximity', '--tab-mix', '--tab-lift', '--tab-scale'
    ];
    const paintButtonMotion = (button, index, nextOffset) => {
      const proximity = Math.max(0, 1 - Math.abs((nextOffset / step) - index));
      const eased = proximity * proximity * (3 - 2 * proximity);
      button.style.setProperty('--tab-proximity', eased.toFixed(4));
      button.style.setProperty('--tab-mix', (eased * 100).toFixed(1) + '%');
      button.style.setProperty('--tab-lift', (-1.0 * eased).toFixed(2) + 'px');
      button.style.setProperty('--tab-scale', (1 + 0.075 * eased).toFixed(4));
    };
    const clearButtonMotion = (button) => {
      buttonMotionProperties.forEach((property) => button.style.removeProperty(property));
    };

    const applyIndicatorMotion = (nextOffset, currentVelocity, smoothDelta) => {
      offset = nextOffset;
      const targetEnergy = Math.min(1, Math.abs(currentVelocity) / 2200);
      const direction = Math.abs(currentVelocity) > 18 ? Math.sign(currentVelocity) : 0;
      const targetShift = direction * 4;
      if (smoothDelta) {
        const blend = 1 - Math.exp(-Math.max(0.001, smoothDelta) / 0.055);
        displayedEnergy += (targetEnergy - displayedEnergy) * blend;
        displayedShift += (targetShift - displayedShift) * blend;
      } else {
        displayedEnergy = targetEnergy;
        displayedShift = targetShift;
      }
      const stretch = 1 + displayedEnergy * 0.065;
      const compress = 1 - displayedEnergy * 0.042;
      const nearIndex = Math.max(0, Math.min(order.length - 1, Math.round(offset / step)));
      indicator.style.setProperty('--drag-energy', displayedEnergy.toFixed(4));
      indicator.style.setProperty('--drag-shift', displayedShift.toFixed(1) + 'px');
      buttons.forEach((button, index) => {
        paintButtonMotion(button, index, offset);
      });
      nav.classList.remove('near-0', 'near-1', 'near-2');
      nav.classList.add('near-' + nearIndex);
      indicator.style.transform = 'translate3d(' + offset + 'px,0,0) scale3d('
        + stretch.toFixed(4) + ',' + compress.toFixed(4) + ',1)';
    };

    const cancelCapsuleSpring = (resetVisual = true) => {
      springToken += 1;
      if (springFrame) {
        cancelAnimationFrame(springFrame);
        springFrame = 0;
      }
      nav.classList.remove('springing', 'near-0', 'near-1', 'near-2');
      if (resetVisual) {
        displayedEnergy = 0;
        displayedShift = 0;
        indicator.style.setProperty('--drag-energy', '0');
        indicator.style.setProperty('--drag-shift', '0px');
        buttons.forEach(clearButtonMotion);
      }
    };
    ui.cancelCapsuleSpring = cancelCapsuleSpring;

    const startCapsuleSpring = (targetOffset, initialVelocity) => {
      cancelCapsuleSpring(false);
      const token = springToken;
      let position = offset;
      let currentVelocity = Math.max(-900, Math.min(900, initialVelocity));
      const target = Math.max(0, Math.min(step * (order.length - 1), targetOffset));
      if (window.matchMedia
          && window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
        applyIndicatorMotion(target, 0);
        nav.classList.remove('springing', 'near-0', 'near-1', 'near-2');
        buttons.forEach(clearButtonMotion);
        indicator.style.removeProperty('transition');
        return;
      }
      const omega = 22;
      const dampingRatio = 0.88;
      const stiffness = omega * omega;
      const damping = 2 * dampingRatio * omega;
      let previous = performance.now();
      indicator.style.transition = 'none';
      nav.classList.add('springing');

      const tick = (now) => {
        if (token !== springToken) {
          return;
        }
        const elapsed = Math.min(0.032, Math.max(0.001, (now - previous) / 1000));
        previous = now;
        const substeps = Math.max(1, Math.ceil(elapsed / (1 / 120)));
        const dt = elapsed / substeps;
        for (let index = 0; index < substeps; index += 1) {
          const acceleration = -stiffness * (position - target)
            - damping * currentVelocity;
          currentVelocity += acceleration * dt;
          position += currentVelocity * dt;
        }
        applyIndicatorMotion(position, currentVelocity, elapsed);
        if (Math.abs(position - target) < 0.12 && Math.abs(currentVelocity) < 8) {
          applyIndicatorMotion(target, 0);
          displayedEnergy = 0;
          displayedShift = 0;
          indicator.style.setProperty('--drag-energy', '0');
          indicator.style.setProperty('--drag-shift', '0px');
          springFrame = 0;
          nav.classList.remove('springing', 'near-0', 'near-1', 'near-2');
          buttons.forEach(clearButtonMotion);
          indicator.style.removeProperty('transition');
          return;
        }
        springFrame = requestAnimationFrame(tick);
      };
      springFrame = requestAnimationFrame(tick);
    };

    const beginDrag = (clientX, target, source, id) => {
      if (dragging) {
        return;
      }
      cancelCapsuleSpring();
      dragging = true;
      dragSource = source;
      pointerId = id;
      startX = lastX = clientX;
      lastAt = performance.now();
      velocity = 0;
      step = (nav.clientWidth - 12) / 3;
      startOffset = Math.max(0, order.indexOf(ui.tab)) * step;
      offset = startOffset;
      moved = false;
      boundaryLatched = false;
      indicator.style.setProperty('--drag-energy', '0');
      indicator.style.setProperty('--drag-shift', '0px');
      buttons.forEach((button, index) => {
        paintButtonMotion(button, index, startOffset);
      });
      const tabButton = target && target.closest ? target.closest('button[data-tab]') : null;
      downTab = tabButton ? tabButton.getAttribute('data-tab') : '';
      indicator.style.transition = 'none';
      nav.classList.add('dragging');
      nav.classList.remove('springing');
    };

    const moveDrag = (clientX, event) => {
      if (!dragging) {
        return;
      }
      const now = performance.now();
      const dt = Math.max(1, now - lastAt);
      const instantVelocity = ((clientX - lastX) / dt) * 1000;
      velocity = velocity * 0.28 + instantVelocity * 0.72;
      lastX = clientX;
      lastAt = now;
      const dx = clientX - startX;
      if (Math.abs(dx) > 5) {
        moved = true;
      }
      let nextOffset = startOffset + dx;
      const maxOffset = step * (order.length - 1);
      if (nextOffset < 0) {
        nextOffset = -rubberBand(-nextOffset);
        if (!boundaryLatched) {
          boundaryLatched = true;
          triggerHaptic('boundary');
        }
      } else if (nextOffset > maxOffset) {
        nextOffset = maxOffset + rubberBand(nextOffset - maxOffset);
        if (!boundaryLatched) {
          boundaryLatched = true;
          triggerHaptic('boundary');
        }
      }
      applyIndicatorMotion(nextOffset, velocity);
      if (event && event.cancelable) {
        event.preventDefault();
      }
    };

    const finishDrag = (cancelled) => {
      if (!dragging) {
        return;
      }
      dragging = false;
      nav.classList.remove('dragging', 'near-0', 'near-1', 'near-2');
      try {
        if (dragSource === 'pointer' && pointerId !== null
            && nav.hasPointerCapture(pointerId)) {
          nav.releasePointerCapture(pointerId);
        }
      } catch (error) {
        // Pointer capture can already be released when the system cancels a gesture.
      }
      if (performance.now() - lastAt > 120) {
        velocity = 0;
      }
      const projected = cancelled
        ? startOffset
        : offset + Math.max(-1800, Math.min(1800, velocity)) * 0.115;
      let targetIndex = Math.max(0, Math.min(order.length - 1, Math.round(projected / step)));
      const settledVelocity = cancelled
        ? 0 : Math.max(-1600, Math.min(1600, velocity)) * 0.36;
      suppressClick = !cancelled;
      setTimeout(() => { suppressClick = false; }, 300);
      if (!cancelled && !moved && downTab) {
        targetIndex = Math.max(0, order.indexOf(downTab));
        setTab(downTab, { animateIndicator: false });
      } else if (!cancelled && order[targetIndex] !== ui.tab) {
        setTab(order[targetIndex], { animateIndicator: false });
      }
      pointerId = null;
      dragSource = '';
      startCapsuleSpring(targetIndex * step, settledVelocity);
    };

    nav.addEventListener('pointerdown', (event) => {
      if (event.pointerType === 'touch' || (event.pointerType === 'mouse' && event.button !== 0)) {
        return;
      }
      beginDrag(event.clientX, event.target, 'pointer', event.pointerId);
      try {
        nav.setPointerCapture(pointerId);
      } catch (error) {
        // Non-primary synthetic pointers may not support capture.
      }
    });

    nav.addEventListener('pointermove', (event) => {
      if (!dragging || event.pointerId !== pointerId) {
        return;
      }
      moveDrag(event.clientX, event);
    });

    nav.addEventListener('pointerup', (event) => {
      if (dragging && dragSource === 'pointer' && event.pointerId === pointerId) {
        finishDrag(false);
      }
    });
    nav.addEventListener('pointercancel', (event) => {
      if (dragging && dragSource === 'pointer' && event.pointerId === pointerId) {
        finishDrag(true);
      }
    });
    nav.addEventListener('touchstart', (event) => {
      if (event.touches.length !== 1) {
        return;
      }
      const touch = event.touches[0];
      beginDrag(touch.clientX, event.target, 'touch', touch.identifier);
    }, { passive: true });
    nav.addEventListener('touchmove', (event) => {
      if (!dragging || dragSource !== 'touch' || event.touches.length !== 1) {
        return;
      }
      moveDrag(event.touches[0].clientX, event);
    }, { passive: false });
    nav.addEventListener('touchend', (event) => {
      if (dragging && dragSource === 'touch') {
        if (event.cancelable) {
          event.preventDefault();
        }
        finishDrag(false);
      }
    }, { passive: false });
    nav.addEventListener('touchcancel', () => {
      if (dragging && dragSource === 'touch') {
        finishDrag(true);
      }
    });
    nav.addEventListener('click', (event) => {
      if (suppressClick) {
        event.preventDefault();
        event.stopPropagation();
        suppressClick = false;
      }
    }, true);
    window.addEventListener('resize', () => {
      if (!dragging) {
        positionTabIndicator(Math.max(0, order.indexOf(ui.tab)), false);
        requestAnimationFrame(() => positionTabIndicator(Math.max(0, order.indexOf(ui.tab)), true));
      }
    });
  }

  function bindSheetGestures() {
    const backdrop = $('sheetBackdrop');
    $$('.sheet').forEach((sheet) => {
      let pointerId = null;
      let startY = 0;
      let lastY = 0;
      let lastAt = 0;
      let velocity = 0;

      const settleSheet = (cancelled) => {
        if (pointerId === null) {
          return;
        }
        if (performance.now() - lastAt > 120) {
          velocity = 0;
        }
        const height = Math.max(1, sheet.getBoundingClientRect().height);
        const distance = Math.max(0, lastY - startY);
        const threshold = Math.max(72, Math.min(144, height * 0.20));
        const dismiss = !cancelled
          && (distance > threshold || (velocity > 0.72 && distance > 24));
        try {
          if (sheet.hasPointerCapture(pointerId)) {
            sheet.releasePointerCapture(pointerId);
          }
        } catch (error) {
          // Pointer capture can already be released when the system cancels a gesture.
        }
        pointerId = null;
        sheet.classList.remove('sheet-dragging');
        backdrop.classList.remove('sheet-active-drag');
        sheet.classList.add('sheet-settling');
        if (dismiss) {
          sheet.classList.add('sheet-dismissing');
          sheet.style.setProperty('--sheet-drag', (height + 48) + 'px');
          backdrop.classList.add('sheet-dismissing');
          backdrop.style.opacity = '0';
          triggerHaptic('confirm');
          setTimeout(() => closeSheets(), 250);
          return;
        }
        sheet.style.setProperty('--sheet-drag', '0px');
        backdrop.style.removeProperty('opacity');
        setTimeout(() => {
          if (!sheet.classList.contains('sheet-dragging')
              && !sheet.classList.contains('sheet-dismissing')) {
            sheet.classList.remove('sheet-settling');
            sheet.classList.add('sheet-settled');
            sheet.style.removeProperty('--sheet-drag');
          }
        }, 480);
      };

      sheet.addEventListener('pointerdown', (event) => {
        if (pointerId !== null || (event.pointerType === 'mouse' && event.button !== 0)) {
          return;
        }
        if (event.target.closest('button, input, textarea, select, a, [contenteditable]')) {
          return;
        }
        if (!event.target.closest('.sheet-handle, .sheet-header')) {
          return;
        }
        pointerId = event.pointerId;
        startY = lastY = event.clientY;
        lastAt = performance.now();
        velocity = 0;
        sheet.classList.remove('sheet-settling', 'sheet-dismissing');
        sheet.classList.add('sheet-dragging');
        backdrop.classList.add('sheet-active-drag');
        sheet.style.setProperty('--sheet-drag', '0px');
        try {
          sheet.setPointerCapture(pointerId);
        } catch (error) {
          // Synthetic pointers may not support capture.
        }
      });

      sheet.addEventListener('pointermove', (event) => {
        if (pointerId === null || event.pointerId !== pointerId) {
          return;
        }
        const now = performance.now();
        const dt = Math.max(1, now - lastAt);
        const instant = ((event.clientY - lastY) / dt) * 1000;
        velocity = velocity * 0.28 + instant * 0.72;
        lastY = event.clientY;
        lastAt = now;
        const raw = Math.max(0, lastY - startY);
        const height = Math.max(1, sheet.getBoundingClientRect().height);
        const distance = raw <= 96 ? raw : 96 + (raw - 96) * 0.78;
        const progress = Math.min(1, distance / Math.max(1, height * 0.46));
        sheet.style.setProperty('--sheet-drag', distance.toFixed(1) + 'px');
        backdrop.style.opacity = (1 - progress * 0.72).toFixed(3);
        if (event.cancelable) {
          event.preventDefault();
        }
      });

      sheet.addEventListener('pointerup', (event) => {
        if (pointerId !== null && event.pointerId === pointerId) {
          settleSheet(false);
        }
      });
      sheet.addEventListener('pointercancel', (event) => {
        if (pointerId !== null && event.pointerId === pointerId) {
          settleSheet(true);
        }
      });
    });
  }

  function showToast(message) {
    if (ui.tab === 'diagnostics') {
      const inline = $('diagnosticsToast');
      inline.textContent = message;
      inline.hidden = false;
      clearTimeout(ui.toastTimer);
      ui.toastTimer = setTimeout(() => {
        inline.hidden = true;
      }, 2400);
      return;
    }
    const node = $('toast');
    if (!node) {
      return;
    }
    node.textContent = message;
    node.classList.add('show');
    clearTimeout(ui.toastTimer);
    ui.toastTimer = setTimeout(() => node.classList.remove('show'), 2400);
  }

  function escapeText(value) {
    return String(value == null ? '' : value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function bindLiquidGlassGlints() {
    const selector = [
      '.search-trigger', '.route-toolbar', '.map-tools button', '.status-pill',
      '.brand-button', '.icon-button', '.primary-button', '.secondary-button',
      '.outline-button', '.compact-primary'
    ].join(',');
    let active = null;
    const clear = () => {
      if (active) {
        active.classList.remove('is-glinting');
        active = null;
      }
    };
    const track = (event) => {
      const host = event.target && event.target.closest
        ? event.target.closest(selector) : null;
      if (!host) {
        clear();
        return;
      }
      const rect = host.getBoundingClientRect();
      host.style.setProperty('--glint-x',
        Math.max(0, Math.min(rect.width, event.clientX - rect.left)) + 'px');
      host.style.setProperty('--glint-y',
        Math.max(0, Math.min(rect.height, event.clientY - rect.top)) + 'px');
      if (active && active !== host) {
        active.classList.remove('is-glinting');
      }
      host.classList.add('is-glinting');
      active = host;
    };
    document.addEventListener('pointermove', track, { passive: true });
    document.addEventListener('pointerdown', track, { passive: true });
    document.addEventListener('pointerleave', clear, true);
    document.addEventListener('pointerup', () => setTimeout(clear, 320), { passive: true });
    window.addEventListener('blur', clear);
  }

  function bindEvents() {
    $('brandButton').addEventListener('click', () => setTab('map'));
    $('statusPill').addEventListener('click', () => setTab('diagnostics'));
    $('settingsButton').addEventListener('click', openSettings);
    $('searchTrigger').addEventListener('click', openSearch);

    $('zoomInButton').addEventListener('click', () => ui.map.zoomIn(1));
    $('zoomOutButton').addEventListener('click', () => ui.map.zoomOut(1));
    $('layerButton').addEventListener('click', () => {
      setMapLayer(ui.mapLayer === 'satellite' ? 'road' : 'satellite', true);
    });
    $('recenterButton').addEventListener('click', () => {
      if (ui.tab === 'route' && ui.routePoints.length) {
        const bounds = L.latLngBounds(ui.routePoints.map((point) => toMapLatLng(point.lat, point.lon)));
        ui.map.fitBounds(bounds.pad(0.35), { animate: true, maxZoom: 17 });
      } else if (ui.selected) {
        ui.map.panTo(toMapLatLng(ui.selected.lat, ui.selected.lon), { animate: true });
      }
    });

    $('favoriteButton').addEventListener('click', toggleFavorite);
    $('copyCoordinateButton').addEventListener('click', copyCoordinate);
    $('fixedPrimaryButton').addEventListener('click', handleFixedPrimary);
    $('joystickButton').addEventListener('click', handleJoystickAction);

    $$('.route-mode-control button').forEach((button) => {
      button.addEventListener('click', () => setRouteMode(button.getAttribute('data-route-mode')));
    });
    $('routeUndoButton').addEventListener('click', () => {
      if (ui.routePoints.length) {
        ui.routePoints.pop();
        ui.routeSeeded = ui.routePoints.length <= 1;
        ui.routeGeometry = clone(ui.routePoints);
        ui.routeFallback = false;
        renderRoutePanel();
        recalculateRoadRoute();
      }
    });
    $('routeClearButton').addEventListener('click', () => {
      ui.routeCalcToken += 1;
      ui.routePoints = [];
      ui.routeGeometry = [];
      ui.routeSeeded = false;
      ui.routeCalculating = false;
      ui.routeFallback = false;
      renderRoutePanel();
    });
    $('routeSpeedSlider').addEventListener('input', (event) => {
      const value = Number(event.target.value);
      ui.routeSpeedKmh = ui.units === 'mi' ? value * 1.609344 : value;
      renderRoutePanel();
    });
    $('routeLoopSwitch').addEventListener('change', (event) => {
      ui.routeLoop = Boolean(event.target.checked);
      renderRoutePanel();
    });
    $('saveRouteButton').addEventListener('click', saveRouteAction);
    $('routePrimaryButton').addEventListener('click', startRouteAction);

    $$('.bottom-nav button').forEach((button) => {
      button.addEventListener('click', () => setTab(button.getAttribute('data-tab')));
    });

    $('sheetBackdrop').addEventListener('click', (event) => {
      if (event.target === $('sheetBackdrop')) {
        closeSheets();
      }
    });
    $$('.sheet-close').forEach((button) => button.addEventListener('click', closeSheets));

    $('searchInput').addEventListener('input', handleSearchInput);
    $('searchClearButton').addEventListener('click', () => {
      $('searchInput').value = '';
      $('searchInput').focus();
      handleSearchInput();
    });
    $('searchResults').addEventListener('click', (event) => {
      const button = event.target.closest('.result-item');
      if (button) {
        chooseSearchResult(button);
      }
    });

    $$('[data-setting-language]').forEach((button) => {
      button.addEventListener('click', () => updateSetting('language', button.getAttribute('data-setting-language')));
    });
    $$('[data-setting-units]').forEach((button) => {
      button.addEventListener('click', () => updateSetting('units', button.getAttribute('data-setting-units')));
    });
    $$('[data-setting-layer]').forEach((button) => {
      button.addEventListener('click', () => updateSetting('layer', button.getAttribute('data-setting-layer')));
    });
    $$('[data-setting-guard]').forEach((button) => {
      button.addEventListener('click', () => updateSetting('guard', button.getAttribute('data-setting-guard')));
    });
    $$('[data-setting-island]').forEach((button) => {
      button.addEventListener('click', () => updateSetting('island', button.getAttribute('data-setting-island')));
    });
    $('tileRetryButton').addEventListener('click', () => {
      resetTileRouting(true);
      showToast(t('tileRoutingRetried'));
    });
    $('exportDataButton').addEventListener('click', exportLocalData);
    $('clearRecentsButton').addEventListener('click', clearRecents);
    $('addQuickTileButton').addEventListener('click', requestQuickTileAdd);
    $('updateButton').addEventListener('click', handleUpdateAction);
    $('settingsUpdateButton').addEventListener('click', handleUpdateAction);
    $('updateRefreshButton').addEventListener('click', () => refreshUpdates(false));
    $('settingsRefreshUpdateButton').addEventListener('click', () => refreshUpdates(false));

    $('requiredList').addEventListener('click', (event) => {
      const button = event.target.closest('[data-required-action]');
      if (button) {
        handleRequiredAction(button.getAttribute('data-required-action'));
      }
    });
    $('checkList').addEventListener('click', (event) => {
      const button = event.target.closest('[data-check-action]');
      if (button) {
        handleCheckAction(button.getAttribute('data-check-action'));
      }
    });
    $('refreshButton').addEventListener('click', () => {
      refreshState(false, true);
      showToast(t('refresh'));
    });
    $('copyReportButton').addEventListener('click', copyDiagnosticReport);
    $('shareReportButton').addEventListener('click', shareDiagnosticReport);
    $('diagnosticPrimaryButton').addEventListener('click', handleFixedPrimary);
    $('diagnosticJoystickButton').addEventListener('click', handleJoystickAction);
    $('diagnosticStopButton').addEventListener('click', stopAction);
    bindCapsuleDrag();
    bindSheetGestures();

    document.addEventListener('visibilitychange', () => {
      if (!document.hidden) {
        refreshState(false, true);
        if (ui.mapReady && !ui.tileActiveByKind[ui.mapLayer]) {
          resetTileRouting(true);
        }
      }
    });
    window.addEventListener('online', () => {
      if (ui.mapReady) {
        resetTileRouting(true);
      }
    });
  }

  window.VLNative = {
    setSafeArea: function (top, bottom, left, right) {
      const root = document.documentElement.style;
      root.setProperty('--safe-top', Math.max(0, Number(top) || 0) + 'px');
      root.setProperty('--safe-bottom', Math.max(0, Number(bottom) || 0) + 'px');
      root.setProperty('--safe-left', Math.max(0, Number(left) || 0) + 'px');
      root.setProperty('--safe-right', Math.max(0, Number(right) || 0) + 'px');
    },
    refreshFromNative: function () {
      refreshState(false, true);
    },
    onSearch: onSearch,
    onReverseGeocode: onReverseGeocode,
    onTileRequestResult: onTileRequestResult,
    openRequirements: function () {
      refreshState(false, true);
      const blockers = ui.state && Array.isArray(ui.state.blockers) ? ui.state.blockers : [];
      if (blockers.length) {
        showRequiredSheet(blockers);
      }
    },
    handleBack: function () {
      if (ui.sheet) {
        closeSheets();
        return true;
      }
      if (ui.tab !== 'map') {
        setTab('map');
        return true;
      }
      return false;
    }
  };

  function start() {
    initMap();
    bindEvents();
    bindLiquidGlassGlints();
    decorateIcons();
    refreshState(true, true);
    document.body.classList.add('app-launch');
    setTab('map');
    setTimeout(() => document.body.classList.remove('app-launch'), 900);
    setInterval(() => {
      if (!document.hidden) {
        refreshState(false);
      }
    }, 1200);
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', start);
  } else {
    start();
  }
})();
