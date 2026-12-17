# QIO-Packager

**本模组使用DeepSeek V4.1 Flash 1214制作**

面向 **Minecraft 1.21.1 / NeoForge** 的机械动力（Create）附属模组，用来打通机械动力的**打包机（Packager）**与通用机械（Mekanism）的 **QIO 存储网络**。

- 模组 ID：`qio_packager`
- 版本：`1.0.0`
- 开发/验证基准：NeoForge `21.1.219`、Create `6.0.10`、Mekanism `10.7.19.85`（模组元数据中为 `10.7.19`）
- 许可证：MIT

## 功能

1. **打包机读取 QIO 仪表板**
   QIO 仪表板会向相邻的打包机暴露一个只针对物品栏的虚拟物品处理器（`IItemHandler`），其中的槽位对应 QIO 频率里存储的每一种物品，数量为该类型在 QIO 网络中的总数量。打包机可以直接读取库存摘要并从中抽取物品。

2. **Stock Ticker / Factory Gauge 下单出货**
   打包装着 Stock Link 接入物流网络后，Stock Ticker 与 Factory Gauge 原有的库存统计、订单广播和打包逻辑都会把 QIO 仪表板当作一个普通库存来源；打包机按照订单从 QIO 频率中抽取对应物品并生成包裹。多个打包机指向同一 QIO 频率时，会按 QIO 频率合并库存标识（`InventoryIdentifier`），不会重复统计或互相从同一频率抢单。

3. **包裹拆包进入 QIO**
   打包机把包裹拆包到相邻的 QIO 仪表板时，会通过自定义的 `UnpackingHandler` 将包裹内容写入该仪表板当前选择的 QIO 频率。拆包前会先用 QIO 自身的模拟插入和目标容量做校验；执行阶段若遇到意外部分插入，会把已插入的物品退回 QIO，避免吞物品。

4. **无 Mixin**
   全部通过 NeoForge 能力注册与 Create 的 `InventoryIdentifier` / `UnpackingHandler` 扩展点实现，不修改 Create 或 Mekanism 的类。

## 安装

将 `build/libs/qio-packager-1.0.0.jar` 放入 `mods/` 目录，同时安装：

- Minecraft `1.21.1`
- NeoForge `21.1.219` 或更新版本
- Create `6.0.10`（含其自带的 Ponder、Flywheel、Registrate）
- Mekanism `10.7.19.85`（或同代 `10.7.19` 版本）

## 游戏内用法

### 从 QIO 网络打包出库

1. 搭建可用的 QIO 存储：QIO 驱动器阵列 + 驱动器，放入 QIO 仪表板并给仪表板选择 QIO 频率。
2. 把**打包机**贴在 QIO 仪表板旁边。注意机械动力打包机的朝向：**打包机朝向的那一面是托盘/出包侧，它读取的是朝向反方向的方块**。因此要让打包机的箭头**背对** QIO 仪表板。
3. 把 **库存链接（Stock Link）**贴在打包机上，让它接入对应的物流网络（与 Stock Ticker / Factory Gauge 同频）。
4. 正常使用 Stock Ticker 下单，或用 Factory Gauge 下单/配方请求。打包机会从 QIO 频率中抽取物品并产出包裹。

```
[QIO 驱动器阵列]   [QIO 仪表板]   [打包机 箭头→]   [Stock Link 在打包机上方]
```

### 把包裹拆包进 QIO 网络

1. 让 QIO 仪表板选择目标 QIO 频率（需有驱动器提供容量）。
2. 把打包机贴在仪表板旁边，同样让打包机箭头**背对** QIO 仪表板。
3. 通过漏斗/传送带/手动右键把包裹送入打包机。拆包后，包裹内物品会直接进入该 QIO 仪表板对应的 QIO 频率，而不是仪表板的合成窗口槽位。

## 构建

环境要求：JDK 21。仓库自带 Gradle Wrapper。

```powershell
cd "D:\DeepSeek Harness\Minecraft\QIO-Packager"
.\gradlew.bat build
```

产物：

```
build/libs/qio-packager-1.0.0.jar
```

项目不包含第三方模组的二进制文件，构建时由 Gradle 自动下载以下依赖：

| 依赖 | 坐标 | 仓库 |
| --- | --- | --- |
| Create 6.0.10 | `maven.modrinth:create:6.0.10+mc1.21.1` | Modrinth Maven |
| Mekanism 10.7.19.85 | `maven.modrinth:mekanism:10.7.19.85` | Modrinth Maven |
| Ponder 1.0.82 | `net.createmod.ponder:ponder-neoforge:1.0.82+mc1.21.1` | `maven.createmod.net` |
| Flywheel 1.0.6 | `dev.engine-room.flywheel:flywheel-neoforge-1.21.1:1.0.6` | `maven.createmod.net` |
| Registrate | `com.tterrag.registrate:Registrate:MC1.21-1.3.0+67` | `maven.ithundxr.dev` |

如果网络访问 Modrinth CDN 较慢，也可以把上述五个 jar 放到项目的 `libs/` 目录中（`libs/` 已被 `.gitignore` 忽略，不会提交），Gradle 会优先使用本地文件：

```
libs/
├── create-1.21.1-6.0.10.jar
├── Mekanism-1.21.1-10.7.19.85.jar
├── ponder-neoforge-1.0.82+mc1.21.1.jar
├── flywheel-neoforge-1.21.1-1.0.6.jar
└── Registrate-MC1.21-1.3.0+67.jar
```

用 IntelliJ IDEA 打开 `QIO-Packager` 目录（或作为 Gradle 项目导入），把 Project SDK 设为 JDK 21，等待 Gradle Sync 完成即可使用 `runClient`、`runServer` 与 `runGameTestServer` 运行配置。

构建配置通过 `settings.gradle` 使用 NeoForged 的官方镜像 `https://neoforged.forgecdn.net/`（与 `maven.neoforged.net` 内容相同，适用于无法直连后者的网络环境）。如果你所在网络可以直连官方仓库，也可以在 `settings.gradle` 中将仓库地址改回 `https://maven.neoforged.net/releases/`。

### 集成测试

模组带有一个真实方块实体的 GameTest（`src/main/java/dev/qiopackager/gametest/QIOPackagerGameTests.java`，不会打进发布 jar）：

```powershell
.\gradlew.bat runGameTestServer
```

测试会启动包含 Create + Mekanism + QIO-Packager 的 GameTest 服务端，放置 QIO 驱动器阵列、多个同频 QIO 仪表板、打包机、Stock Link 和真实的 Stock Ticker 方块实体，验证：

- 打包机能够读取 QIO 仪表板库存；
- 两个打包机分别对着同一 QIO 频率的两个仪表板时，物流网络摘要（Stock Ticker / Factory Gauge 使用的数据源）只统计一次 QIO 库存，不会翻倍；
- 真实 Stock Ticker 方块实体 `getAccurateSummary()` 能看到 QIO 库存；
- 通过真实 Stock Ticker 方块实体的 `broadcastPackageRequest(...)` 下单后，打包机正确产出含订单物品的包裹，并从 QIO 中扣除；两个同频打包机只会有一个接单产出包裹；
- 按 Factory Gauge 的配方订单路径调用 `LogisticsManager.findPackagersForRequest(...)` + `performPackageRequests(...)`，打包机同样正确产出包裹并扣减 QIO 库存；
- 包裹拆包进 QIO 仪表板后，物品进入 QIO 存储；模拟拆包不会修改 QIO 数据；
- 当 QIO 存储只剩 2 格容量时尝试拆包 64 个物品，拆包被拒绝且 QIO 数据不变（不会吞物品）。

当前测试结果：`All 1 required tests passed :)`

## 代码结构

| 文件 | 作用 |
| --- | --- |
| `src/main/java/dev/qiopackager/QIOPackager.java` | 模组入口，注册能力与 Create 扩展点 |
| `src/main/java/dev/qiopackager/QIOPackagerIntegration.java` | 能力/扩展点注册集中处 |
| `src/main/java/dev/qiopackager/qio/QIOAccess.java` | 安全获取 QIO 频率 |
| `src/main/java/dev/qiopackager/qio/QIODashboardItemHandler.java` | 面向打包机的 QIO 频率虚拟物品处理器 |
| `src/main/java/dev/qiopackager/qio/QIOInventoryIdentifier.java` | 按 QIO 频率合并且区分库存标识 |
| `src/main/java/dev/qiopackager/qio/QIOUnpackingHandler.java` | 包裹拆包写入 QIO 的处理逻辑 |
| `src/main/java/dev/qiopackager/gametest/QIOPackagerGameTests.java` | GameTest 集成测试 |

## 设计说明与边界

- QIO 中的物品类型匹配沿用 Mekanism 的 `HashedItem` 规则（物品 + 数据组件），因此带 NBT/组件差异的同种物品会被视作不同槽位。
- Create 的库存摘要使用 `int` 计数，虚拟槽位中的 `long` 数量会钳制到 `int` 上限；极端超大库存会受 Create 的 `BigItemStack.INF` 上限显示/下单。
- 该虚拟物品处理器只覆盖 QIO 的**物品**存储，不涉及流体、化学品或 QIO 合成窗口中的物品。
- 不提供新的方块或物品；所有交互都复用 Create 与 Mekanism 现有方块。
- 拆包时 `PackageOrderWithCrafts` 仅作为 Create 的包裹上下文透传，QIO 本身只负责入库，不执行合成逻辑。
- 仅在上述基准版本上验证。Create / Mekanism 后续若调整 `InventoryIdentifier`、`UnpackingHandler` 或 QIO API，需要相应更新。