# QIO-Packager

## 环境

- JDK 21
- Minecraft `1.21.1`
- NeoForge `21.1.219`
- Create `6.0.10`
- Mekanism `10.7.19.85`（模组元数据版本为 `10.7.19`）
- QIO Drives `1.0.0`（流体兼容，可选运行时依赖）
- Create: Fluid Logistic `1.3.3`（流体兼容，可选运行时依赖）
- Gradle Wrapper：仓库自带

## 构建与测试

构建：

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21.0.12.1'
.\gradlew.bat clean build
```

Linux / macOS 使用 `./gradlew clean build`。产物：

```
build/libs/qio-packager-1.1.3.jar
```

依赖说明：

- Create、Mekanism、Ponder、Flywheel、Registrate 默认从 Maven 仓库解析。
- `libs/` 中的本地依赖（该目录已加入 `.gitignore`）优先于 Maven；离线构建需要以下文件：

```
libs/
├── create-1.21.1-6.0.10.jar
├── Mekanism-1.21.1-10.7.19.85.jar
├── ponder-neoforge-1.0.82+mc1.21.1.jar
├── flywheel-neoforge-1.21.1-1.0.6.jar
├── Registrate-MC1.21-1.3.0+67.jar
├── qio-drives-1.0.0.jar
└── fluidlogistics-1.3.3-mc1.21.1.jar
```

- 后两个 JAR 仅用于编译和开发测试，不会打进发布包；运行时只有同时安装 QIO Drives 与 Create: Fluid Logistic 才会启用流体兼容。

集成测试（真实方块实体，不会打进发布 JAR）：

```powershell
.\gradlew.bat runGameTestServer
```

- `QIOPackagerGameTests`：QIO 物品库存读取、仓储发报机 / 工厂仪表下单打包、拆包入库、同频去重与容量保护。
- `QIOFluidPackagingGameTests`：QIO 流体能力、仓储发报机流体摘要、未连接打包机的红石信号打包、流体包裹拆回 QIO，以及无方向查看查询（Jade / TOP / WTHIT）不暴露 QIO 流体。

当前结果：`All 2 required tests passed :)`

## 源码结构

| 文件 | 作用 |
| --- | --- |
| `src/main/java/dev/qiopackager/QIOPackager.java` | 模组入口；按已安装的可选模组决定是否加载流体桥接 |
| `src/main/java/dev/qiopackager/QIOPackagerIntegration.java` | 物品能力与 Create 扩展点注册 |
| `src/main/java/dev/qiopackager/QIOFluidIntegration.java` | 可选流体桥接：仅在带方向查询时为 QIO 仪表板注册 QIO Drives 流体能力 |
| `src/main/java/dev/qiopackager/qio/QIOAccess.java` | 安全获取有效的 QIO 频率 |
| `src/main/java/dev/qiopackager/qio/QIODashboardItemHandler.java` | QIO 频率的虚拟物品处理器（`IItemHandler`） |
| `src/main/java/dev/qiopackager/qio/QIOInventoryIdentifier.java` | 按 QIO 频率合并库存标识，避免同频重复统计 |
| `src/main/java/dev/qiopackager/qio/QIOUnpackingHandler.java` | 拆包写入 QIO，含模拟校验与失败回滚 |
| `src/main/java/dev/qiopackager/qio/QIOFluidDashboardHandler.java` | QIO 流体能力实现：对流体打包机暴露全部流体，对无方向查看与 Mekanism 储罐视图隐藏 |
| `src/main/java/dev/qiopackager/gametest/QIOPackagerGameTests.java` | 物品打包 GameTest |
| `src/main/java/dev/qiopackager/gametest/QIOFluidPackagingGameTests.java` | 流体打包 GameTest |