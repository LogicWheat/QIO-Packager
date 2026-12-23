# QIO-Packager

Create / Mekanism 1.21.1 附属模组，为 Create 打包机与 Create: Fluid Logistic 流体打包机接入 Mekanism QIO 存储网络。Loader ID 与资源命名空间为 `qio_packager`，Java 根包为 `dev.qiopackager`。

## 环境

- JDK 21
- Gradle Wrapper 9.5.1
- Minecraft 1.21.1
- NeoForge 21.1.219
- Create 6.0.10（必需，构建时使用 Modrinth Maven）
- Mekanism 10.7.19.85（必需；模组元数据版本为 10.7.19）
- QIO Drives 1.1.1（可选运行时前置，流体兼容需要）
- Create: Fluid Logistic 1.3.3（可选运行时前置，流体兼容需要）

## 构建与测试

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21.0.12.1'

.\gradlew.bat clean build         # 编译、处理资源与打包
.\gradlew.bat runGameTestServer   # 运行真实方块实体 GameTest
.\gradlew.bat runClient           # 启动开发客户端
.\gradlew.bat runServer           # 启动开发服务端
```

- 构建产物：`build/libs/qio-packager-1.1.4.jar`
- GameTest：`src/main/java/dev/qiopackager/gametest`，2 个真实方块实体测试；开发构建中包含，发布 JAR 中排除
- 无独立 JUnit 测试；`qio-packager-1.1.4.jar` 不包含 `gametest/` 与 `data/` 资源
- 当前 GameTest 结果：2/2 通过

本地依赖放在 `libs/`（已加入 `.gitignore`，不会进入仓库或发布 JAR）：

```text
libs/
  create-1.21.1-6.0.10.jar
  Mekanism-1.21.1-10.7.19.85.jar
  ponder-neoforge-1.0.82+mc1.21.1.jar
  flywheel-neoforge-1.21.1-1.0.6.jar
  Registrate-MC1.21-1.3.0+67.jar
  MekMoreQIODrives.jar
  fluidlogistics-1.3.3-mc1.21.1.jar
```

- 前 5 个核心依赖均存在时走本地离线构建；否则由 Gradle 从 Maven 解析。
- `MekMoreQIODrives.jar`（QIO Drives 1.1.1+，包名 `dev.qiodrive`）与 `fluidlogistics-1.3.3-mc1.21.1.jar` 始终从 `libs/` 作为可选兼容依赖参与编译与开发测试；运行时只有同时安装 QIO Drives 1.1.1+ 与 Create: Fluid Logistic 才会加载流体桥接。
- GameTest 覆盖：物品库存读取、仓储发报机 / 工厂仪表下单打包、拆包入库、同频去重与容量保护；流体库存读取、仓储发报机流体摘要、红石信号打包、流体包裹拆回 QIO，以及 Jade / TOP / WTHIT 无方向查看不暴露 QIO 流体。

## 源码结构

```text
src/main/java/dev/qiopackager/
  QIOPackager.java             模组入口（@Mod），按已安装的可选模组加载流体桥接
  QIOPackagerIntegration.java  物品能力与 Create 扩展点注册（InventoryIdentifier、UnpackingHandler）
  QIOFluidIntegration.java     可选流体桥接：带方向查询时为 QIO 仪表板注册 QIO Drives 流体能力
  qio/
    QIOAccess.java             安全获取有效的 QIO 频率
    QIODashboardItemHandler.java  QIO 频率虚拟物品处理器（IItemHandler）
    QIOInventoryIdentifier.java   按 QIO 频率合并库存标识，避免同频重复统计
    QIOUnpackingHandler.java      拆包写入 QIO，含模拟校验与失败回滚
    QIOFluidDashboardHandler.java QIO 流体能力：对流体打包机暴露全部流体，对无方向查看与 Mekanism 储罐视图隐藏
  gametest/
    QIOPackagerGameTests.java         物品打包集成测试（QIO 读取、下单、拆包、同频去重、容量保护）
    QIOFluidPackagingGameTests.java   流体打包集成测试（流体能力、仓储发报机、红石打包、拆包、Jade 屏蔽）
src/main/resources/
  META-INF/neoforge.mods.toml  模组元数据与依赖声明
  pack.mcmeta                  Pack 元数据
  assets/qio_packager/lang/    中英文语言文件
  data/qio_packager/structure/empty.nbt  GameTest 空结构模板
.github/workflows/mc-publish.yml  Release 发布工作流（Modrinth / CurseForge）
```
