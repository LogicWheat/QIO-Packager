# QIO-Packager

**本模组使用DeepSeek V4.1 Flash 1214制作**

<p align="center">
  <img src="icon.png" alt="QIO-Packager icon" width="160">
</p>

面向 **Minecraft 1.21.1 / NeoForge** 的机械动力（Create）与通用机械（Mekanism）附属模组，用来联通机械动力的 **打包机（Packager）**、**Create: Fluid Logistic 的流体打包机（Fluid Packager）** 与通用机械的 **QIO 存储网络**。

- 模组 ID：`qio_packager`
- 版本：`1.1.3`
- 开发/验证基准：NeoForge `21.1.219`、Create `6.0.10`、Mekanism `10.7.19.85`（模组元数据中为 `10.7.19`）；流体兼容部分另需 QIO Drives `1.0.0`、Create: Fluid Logistic `1.3.3`
- 许可证：MIT

## 功能

1. **打包机读取 QIO 仪表板**
   QIO 仪表板会向相邻的打包机暴露一个只针对物品栏的虚拟物品处理器（`IItemHandler`），其中的槽位对应 QIO 频率里存储的每一种物品，数量为该类型在 QIO 网络中的总数量。打包机可以直接读取库存摘要并从中抽取物品。

2. **仓储发报机 / 工厂仪表 下单出货**
   打包机接入物流网络后，仓储发报机与工厂仪表原有的库存统计、订单广播和打包逻辑都会把 QIO 仪表板当作一个普通库存来源；打包机按照订单从 QIO 频率中抽取对应物品并生成包裹。多个打包机指向同一 QIO 频率时，会按 QIO 频率合并库存标识（`InventoryIdentifier`），不会重复统计或互相从同一频率抢单。

3. **包裹拆包进入 QIO**
   打包机把包裹拆包到相邻的 QIO 仪表板时，会通过自定义的 `UnpackingHandler` 将包裹内容写入该仪表板当前选择的 QIO 频率。拆包前会先用 QIO 自身的模拟插入和目标容量做校验；执行阶段若遇到意外部分插入，会把已插入的物品退回 QIO，避免吞物品。

4. **无 Mixin**
   全部通过 NeoForge 能力注册与 Create 的 `InventoryIdentifier` / `UnpackingHandler` 扩展点实现，不修改 Create 或 Mekanism 的类。

5. **流体打包机兼容（可选）**
   同时安装 **QIO Drives** 和 **Create: Fluid Logistic** 时，QIO 仪表板还会通过本模组暴露标准的 NeoForge 流体能力（`Capabilities.FluidHandler.BLOCK`）。Create: Fluid Logistic 的**流体打包机**可以像使用普通储罐一样读取该仪表板所在的 QIO 频率：扫描 QIO 中存储的流体、把流体打包成流体包裹，也可以把流体包裹拆回 QIO 网络。未安装这两个模组时此功能自动跳过，物品打包功能不受影响。

   Jade 本体与 Mekanism / TOP / WTHIT 的查看联动都会用**无方向**（unsided）查询读取方块流体能力，并把每种流体都当成一个储罐列在 QIO 仪表板提示里；流体种类多时会刷满屏幕，即使只有驱动器而没有流体也会出现一个空槽。本模组只在**带方向**的查询中暴露 QIO 流体能力（Create 的流体打包机正是按目标面方向查询），无方向查询直接返回空；同时在 Mekanism 的查看视图里返回 **0 个储罐**作为第二层保护。这样 Jade 不会再显示 QIO 仪表板的空流体槽或流体列表，而流体打包机仍能正常看到并抽取 QIO 中的全部流体。无需修改 Jade 配置。

## 安装

将 `build/libs/qio-packager-1.1.3.jar` 放入 `mods/` 目录，同时安装：

- Minecraft `1.21.1`
- NeoForge `21.1.219` 或更新版本
- Create `6.0.10`（含其自带的 Ponder、Flywheel、Registrate）
- Mekanism `10.7.19.85`（或同代 `10.7.19` 版本）

如需使用**流体打包机兼容**，再安装这两个可选前置模组：

- QIO Drives（Mod ID：`qio_drives`，原 QIO Fluid Drive）`1.0.0` 或更新版本
- Create: Fluid Logistic（机械动力：流体包裹）`1.3.3` 或更新版本

## 游戏内用法

### 从 QIO 网络打包出库

1. 搭建可用的 QIO 存储：QIO 驱动器阵列 + 驱动器，放入 QIO 仪表板并给仪表板选择 QIO 频率。
2. 把 **打包机** 贴在 QIO 仪表板旁边。注意：要让打包机的接口对准 QIO 仪表板，但并不强制要求 QIO 仪表板贴在打包机上。
3. 把 **仓储链接站** 贴在打包机上，让它接入对应的物流网络（与 Stock Ticker / Factory Gauge 同频）。
4. 正常使用 仓库管理员 下单，或用 工厂仪表 下单/配方请求。打包机会从 QIO 频率中抽取物品并产出包裹。

```
[QIO 驱动器阵列]  ~~~  [QIO 仪表板] [←（接口面）打包机] [仓储链接站]
```

### 把包裹拆包进 QIO 网络

1. 让 QIO 仪表板选择目标 QIO 频率（需有驱动器提供容量）。
2. 把打包机贴在仪表板旁边，同样让打包机箭头**背对** QIO 仪表板。
3. 通过漏斗/传送带/手动右键把包裹送入打包机。拆包后，包裹内物品会直接进入该 QIO 仪表板对应的 QIO 频率，而不是仪表板的合成窗口槽位。

### 用流体打包机从 QIO 网络打包流体（可选）

需要已安装 QIO Drives 与 Create: Fluid Logistic。

1. 搭建 QIO 存储网络：QIO 驱动器阵列中至少放入一个 **QIO 流体驱动器**，用 QIO 仪表板选择有效频率，并通过 QIO 仪表板（手持液体容器右键）或 QIO 输入端口存入流体。
2. 把 Create: Fluid Logistic 的 **流体打包机** 贴在 QIO 仪表板旁边，让流体打包机的箭头**背对** QIO 仪表板。刚放置时它也会优先朝向相邻的可用流体存储。
3. 正常下发流体订单，或触发流体打包机手动打包：它会从 QIO 频率中取出流体并生成对应的**流体包裹**。每种流体每包的最大数量由 Create: Fluid Logistic 的 `fluidPackageCapacity` 配置决定（默认 `10,000 mB`）。
4. 把流体包裹送入贴着 QIO 仪表板的流体打包机，包裹里的流体会拆回该仪表板对应的 QIO 频率。

```
[QIO 驱动器阵列（含 QIO 流体驱动器）]  ~~~  [QIO 仪表板] [←（接口面）流体打包机] [仓储链接站]
```

**红石信号说明：** 按 Create 的原生规则，只有**没有连接仓储链接站**的流体打包机处于红石模式。未连接时给流体打包机通入红石信号，它会直接从 QIO 流体库存手动打包出一个流体包裹；已经贴上仓储链接站（已连接物流网络）的流体打包机用于处理仓储发报机 / 工厂仪表的订单，此时红石信号不会触发手动打包。

**Jade 显示说明：** QIO 仪表板不会在 Jade（包括 Mekanism 的 Jade 联动）或 TOP / WTHIT 中显示流体槽或流体列表，即使 QIO 阵列里装有流体驱动器也是如此；查看 QIO 中存了哪些流体请直接查看 QIO 仪表板界面。

## 构建

环境要求：JDK 21。仓库自带 Gradle Wrapper。

产物：

```
build/libs/qio-packager-1.1.3.jar
```

项目不包含第三方模组的二进制文件，构建时由 Gradle 自动下载以下依赖：

| 依赖 | 坐标 | 仓库 |
| --- | --- | --- |
| Create 6.0.10 | `maven.modrinth:create:6.0.10+mc1.21.1` | Modrinth Maven |
| Mekanism 10.7.19.85 | `maven.modrinth:mekanism:10.7.19.85` | Modrinth Maven |
| Ponder 1.0.82 | `net.createmod.ponder:ponder-neoforge:1.0.82+mc1.21.1` | `maven.createmod.net` |
| Flywheel 1.0.6 | `dev.engine-room.flywheel:flywheel-neoforge-1.21.1:1.0.6` | `maven.createmod.net` |
| Registrate | `com.tterrag.registrate:Registrate:MC1.21-1.3.0+67` | `maven.ithundxr.dev` |

如果网络访问 Modrinth CDN 较慢，也可以把上述五个 jar 放到项目的 `libs/` 目录中，Gradle 会优先使用本地文件。可选的流体兼容依赖也放在 `libs/` 中（当前本地开发目录即采用这种离线构建方式）：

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

用 IntelliJ IDEA 打开 `QIO-Packager` 目录（或作为 Gradle 项目导入），把 Project SDK 设为 JDK 21，等待 Gradle Sync 完成即可使用 `runClient`、`runServer` 与 `runGameTestServer` 运行配置。

构建配置通过 `settings.gradle` 使用 NeoForged 的官方镜像 `https://neoforged.forgecdn.net/`（与 `maven.neoforged.net` 内容相同，适用于无法直连后者的网络环境）。如果你所在网络可以直连官方仓库，也可以在 `settings.gradle` 中将仓库地址改回 `https://maven.neoforged.net/releases/`。

### 集成测试

模组带有两个真实方块实体的 GameTest（`src/main/java/dev/qiopackager/gametest/QIOPackagerGameTests.java` 与 `QIOFluidPackagingGameTests.java`，均不会打进发布 jar）：

```powershell
.\gradlew.bat runGameTestServer
```

测试会启动包含 Create + Mekanism + QIO Drives + Create: Fluid Logistic + QIO-Packager 的 GameTest 服务端，放置 QIO 驱动器阵列、多个同频 QIO 仪表板、打包机、仓储链接站和真实的仓储发报机方块实体，验证：

- 打包机能够读取 QIO 仪表板库存；
- 两个打包机分别对着同一 QIO 频率的两个仪表板时，物流网络摘要（仓储发报机 / 工厂仪表使用的数据源）只统计一次 QIO 库存，不会翻倍；
- 真实 仓储发报机 方块实体 `getAccurateSummary()` 能看到 QIO 库存；
- 通过真实 仓储发报机 方块实体的 `broadcastPackageRequest(...)` 下单后，打包机正确产出含订单物品的包裹，并从 QIO 中扣除；两个同频打包机只会有一个接单产出包裹；
- 按 工厂仪表 的配方订单路径调用 `LogisticsManager.findPackagersForRequest(...)` + `performPackageRequests(...)`，打包机同样正确产出包裹并扣减 QIO 库存；
- 包裹拆包进 QIO 仪表板后，物品进入 QIO 存储；模拟拆包不会修改 QIO 数据；
- 当 QIO 存储只剩 2 格容量时尝试拆包 64 个物品，拆包被拒绝且 QIO 数据不变（不会吞物品）。

流体兼容测试另外验证：

- QIO 仪表板暴露流体能力，能读取 QIO 中存储的水与岩浆；
- 无方向的 looking-at 查询（Jade/TOP/WTHIT 与 Mekanism 查看联动使用的查询方式）拿不到 QIO 仪表板的流体能力，因此既不会显示空流体槽也不会列出 QIO 中的流体；带方向的查询仍返回全部流体，且 Mekanism 查看视图即使被调用也返回空储罐列表；
- Create: Fluid Logistic 流体打包机通过自身的 `fluidTarget` 发现 QIO 流体来源；
- `getAvailableItems()` 与资源打包机 API 都列出 QIO 中的流体库存；
- 物流网络摘要与真实仓储发报机方块实体的 `getAccurateSummary()` 都能看到 QIO 中存储的水与岩浆；
- 未连接的流体打包机收到真实红石信号后会自动产出真实流体包裹，包裹内容与从 QIO 中扣减的流体种类、数量一致；
- 把该流体包裹拆回 QIO 仪表板后，流体正确恢复到 QIO 存储。

当前测试结果：`All 2 required tests passed :)`

## 代码结构

| 文件 | 作用 |
| --- | --- |
| `src/main/java/dev/qiopackager/QIOPackager.java` | 模组入口，注册能力与 Create 扩展点 |
| `src/main/java/dev/qiopackager/QIOPackagerIntegration.java` | 能力/扩展点注册集中处 |
| `src/main/java/dev/qiopackager/QIOFluidIntegration.java` | 可选流体兼容：为 QIO 仪表板注册 QIO Drives 的流体能力 |
| `src/main/java/dev/qiopackager/qio/QIOFluidDashboardHandler.java` | 流体能力实现：对流体打包机暴露 QIO 全部流体，对 Mekanism/Jade 视图隐藏储罐列表 |
| `src/main/java/dev/qiopackager/qio/QIOAccess.java` | 安全获取 QIO 频率 |
| `src/main/java/dev/qiopackager/qio/QIODashboardItemHandler.java` | 面向打包机的 QIO 频率虚拟物品处理器 |
| `src/main/java/dev/qiopackager/qio/QIOInventoryIdentifier.java` | 按 QIO 频率合并且区分库存标识 |
| `src/main/java/dev/qiopackager/qio/QIOUnpackingHandler.java` | 包裹拆包写入 QIO 的处理逻辑 |
| `src/main/java/dev/qiopackager/gametest/QIOPackagerGameTests.java` | GameTest 集成测试 |
| `src/main/java/dev/qiopackager/gametest/QIOFluidPackagingGameTests.java` | 流体打包兼容 GameTest |

## 设计说明与边界

- QIO 中的物品类型匹配沿用 Mekanism 的 `HashedItem` 规则（物品 + 数据组件），因此带 NBT/组件差异的同种物品会被视作不同槽位。
- Create 的库存摘要使用 `int` 计数，虚拟槽位中的 `long` 数量会钳制到 `int` 上限；极端超大库存会受 Create 的 `BigItemStack.INF` 上限显示/下单。
- 物品虚拟处理器只覆盖 QIO 的**物品**存储；流体由可选的流体能力单独暴露，化学品暂未涉及。
- 流体兼容只在 **QIO Drives + Create: Fluid Logistic** 同时安装时启用；未安装时不会加载流体桥接类，也不会影响原有的物品打包功能。流体的 `long` 数量进入 Create/NeoForge 的 `int` 流体接口时会按 `Integer.MAX_VALUE` 钳制，与 QIO Drives 自身的 `FluidNetworkHandler` 行为一致。
- 不提供新的方块或物品；所有交互都复用 Create 与 Mekanism 现有方块。
- 拆包时 `PackageOrderWithCrafts` 仅作为 Create 的包裹上下文透传，QIO 本身只负责入库，不执行合成逻辑。
- 仅在上述基准版本上验证。Create / Mekanism 后续若调整 `InventoryIdentifier`、`UnpackingHandler` 或 QIO API，需要相应更新。
