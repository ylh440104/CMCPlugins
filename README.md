# CMCPlugins

CMCLauncher PE 的插件源码仓库。每个模块编译成一个可安装的 zip 插件包，由 CI 自动构建并发布。

## 插件包结构

```
manifest.json
plugin.dex
icon.png      （可选）
assets/...    （可选）
```

`manifest.json`：

```json
{
  "id": "seed-map",
  "name": "种子地图",
  "version": "1.0.0",
  "versionCode": 1,
  "author": "CMC",
  "description": "离线渲染生物群系与结构位置",
  "entryClass": "com.cmc.plugin.seedmap.SeedMapPlugin",
  "minLauncherVersion": 0
}
```

启动器会把包解压到 `Android/data/com.cmc.launcher.pe/files/plugins/<id>/`，用 `DexClassLoader` 加载 `entryClass`，实例化后调用 `createView(context)` 取得界面。

## 现有插件

| 模块 | 说明 |
|---|---|
| `seed-map` | 种子地图，复用启动器的生物群系渲染引擎 |

## 编写插件

1. 新建模块目录，`build.gradle.kts` 使用 `com.android.library`
2. 在 `stubs/` 下放一份 `com.cmc.launcher.game.plugin.host.CmcPlugin` 接口声明（编译期用，打包时会被剔除）
3. 实现 `CmcPlugin`，返回一个 `android.view.View`
4. 在模块根目录放 `manifest.json`
5. 把模块名加进根 `build.gradle.kts` 的 `modules` 列表和 workflow 的 `PLUGINS` 变量

## 与启动器通信

插件是独立 dex，不能静态引用启动器的数据类。启动器通过 `SeedMapBridge` 暴露纯类型接口，插件用反射调用：

```kotlin
val bridge = Class.forName("com.cmc.launcher.game.seedmap.SeedMapBridge")
val render = bridge.getMethod(
    "render",
    Long::class.javaPrimitiveType,
    Int::class.javaPrimitiveType, Int::class.javaPrimitiveType,
    Int::class.javaPrimitiveType, Int::class.javaPrimitiveType,
    Int::class.javaPrimitiveType, Int::class.javaPrimitiveType,
    Int::class.javaPrimitiveType, Int::class.javaPrimitiveType
)
val result = render.invoke(null, seed, version, structure, centerX, centerZ, scale, dimension, width, height) as Array<*>
```

返回数组依次是：像素 `ByteArray`、生物群系 `ByteArray`、结构 `Array<IntArray>`、元信息 `IntArray[宽, 高, originX, originZ, 粒度]`、中心 `IntArray[X, Z]`。

## 构建

CI 在推送到 `main` 时自动执行：

1. `./gradlew :<模块>:assembleRelease`
2. 从编译产物里删掉 stub 的 `CmcPlugin.class`
3. 用 `d8` 生成 `plugin.dex`
4. 和 `manifest.json` 一起打成 `<模块>.zip`
5. 上传 artifact 并更新 `plugins-latest` Release

手动构建产物在 `dist/<模块>.zip`。
