<div align="center">

# PlainCraft Wings TaCZ Punchy Render Compat

**历史 TaCZ / Punchy / Wings: AC 渲染兼容补丁（含未接线的跨维度飞行恢复代码）**

![Minecraft 1.21.1](https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=flat-square)
![Loader Fabric](https://img.shields.io/badge/Loader-Fabric-DBD0B4?style=flat-square)
![Java 21+](https://img.shields.io/badge/Java-21%2B-ED8B00?style=flat-square)
![Version 0.1.0-local](https://img.shields.io/badge/Version-0.1.0--local-2F81F7?style=flat-square)
![Status 归档 / 未启用](https://img.shields.io/badge/%E7%8A%B6%E6%80%81-%E5%BD%92%E6%A1%A3%20%2F%20%E6%9C%AA%E5%90%AF%E7%94%A8-orange?style=flat-square)
![License 未声明](https://img.shields.io/badge/License-%E6%9C%AA%E5%A3%B0%E6%98%8E-lightgrey?style=flat-square)
[![GitHub Stars](https://img.shields.io/github/stars/My-World-Traveling-the-World/PlainCraft-Wings-TaCZ-Punchy-Render-Compat?style=flat-square)](https://github.com/My-World-Traveling-the-World/PlainCraft-Wings-TaCZ-Punchy-Render-Compat/stargazers)
[![GitHub Issues](https://img.shields.io/github/issues/My-World-Traveling-the-World/PlainCraft-Wings-TaCZ-Punchy-Render-Compat?style=flat-square)](https://github.com/My-World-Traveling-the-World/PlainCraft-Wings-TaCZ-Punchy-Render-Compat/issues)

</div>

---

> [!WARNING]
> **状态：⚠️ 归档 / 当前整合包未启用**
>
> 当前「云游四海」整合包已移除 TaCZ 对应依赖环境，本仓库作为历史兼容工程归档保留。

> [!IMPORTANT]
> **已知接线不一致说明（务必阅读）**
>
> 本仓库存在历史遗留的**配置与代码接线不一致**：
> - 原先的 `README.md` 仅描述了 **Wings 跨维度飞行恢复（Wings Dimension Recovery）**；
> - 但实际上，[fabric.mod.json](src/main/resources/fabric.mod.json) 当前**仅注册了** [plaincraft-wings-tacz-punchy-render-compat.mixins.json](src/main/resources/plaincraft-wings-tacz-punchy-render-compat.mixins.json)，并强依赖 `wings_ac >= 0.1.0-alpha.6`、`punchy = 2.7d` 与 `tacz *`，运行时**实际生效的只有旧版 TaCZ + Punchy 2.7d 第一人称渲染防重层补丁**；
> - 仓库中同存的另一套 Wings 跨维度飞行恢复模块（[plaincraft-wings-dimension-recovery.mixins.json](src/main/resources/plaincraft-wings-dimension-recovery.mixins.json) 及 `local.plaincraft.wingsdimensionrecovery` 包下的 **8 个 Java 类**）**并未被 `fabric.mod.json` 接入**，在当前配置下不会参与运行。

## 代码模块全景

```mermaid
flowchart TD
    FMJ["fabric.mod.json (id: plaincraft_wings_tacz_punchy_render_compat)"] --> ACTIVE["已接线: plaincraft-wings-tacz-punchy-render-compat.mixins.json"]
    FMJ -. "未引用 / 未接线" .-> UNWIRED["未接线: plaincraft-wings-dimension-recovery.mixins.json"]
    ACTIVE --> M1["PunchyArmRendererTaczMixin (flight 时禁用 Punchy 重复渲染)"]
    ACTIVE --> M2["WeaponMasterItemInHandTaczMixin (第一人称隐藏 TaCZ 工作台第三人称层)"]
    UNWIRED -.-> R1["3 个状态/推力类 + 5 个 Wings 维度恢复 Mixin (共 8 个类，运行时未加载)"]
```

### 一、当前实际已接线的模块（TaCZ + Punchy 渲染防重层）

由 [plaincraft-wings-tacz-punchy-render-compat.mixins.json](src/main/resources/plaincraft-wings-tacz-punchy-render-compat.mixins.json) 声明（`client` 环境，`defaultRequire: 0`）：

1. [PunchyArmRendererTaczMixin.java](src/main/java/local/plaincraftwingstaczpunchy/mixin/PunchyArmRendererTaczMixin.java)
   - `@Pseudo` 注入 `punchy/client/render/PunchyArmRenderer` 的 `renderFirstPerson`、`renderArm` 与 `renderItemInHand` 方法头部；
   - 当本地玩家处于 Wings: AC 飞行状态（通过反射调用 `ClientEventHandler.isLocalPlayerFlying()`）且主手或副手持有 TaCZ 枪械（`IGun.getIGunOrNull`）或 TaCZ 工作台物品时取消 Punchy 渲染，由 TaCZ 独占第一人称渲染路径，避免重复手臂/物品层。
2. [WeaponMasterItemInHandTaczMixin.java](src/main/java/local/plaincraftwingstaczpunchy/mixin/WeaponMasterItemInHandTaczMixin.java)
   - 注入原版 `ItemInHandLayer.renderArmWithItem` 头部；
   - 当本地玩家处于第一人称视角且持有 TaCZ 工作台（`tacz:gun_smith_table`、`workbench_a`、`workbench_b`、`workbench_c`）时取消该层渲染，防止 WeaponMaster 复用的第三人称手持层在第一人称下叠层显示。

### 二、仓库内未接线的模块（Wings 跨维度飞行恢复，8 个类未激活）

仓库内保留了未在 `fabric.mod.json` 中引用的 [plaincraft-wings-dimension-recovery.mixins.json](src/main/resources/plaincraft-wings-dimension-recovery.mixins.json) 与以下 8 个 Java 类（以及指向 `plaincraft-wings-dimension-recovery` 的 [deploy.ps1](deploy.ps1)）：

| 类别 | 类名 | 代码职责（当前未挂载运行） |
| --- | --- | --- |
| **状态 / 物理规划** | `ClientFlightRecoveryState` | 追踪客户端玩家/连接/维度切换，标记跨维度首次起飞恢复状态 |
| **状态 / 同步辅助** | `ServerFlightRecoveryState` | 记录服务端玩家维度切换标记，并构建包含持有者与附近观察者的 `PlayerSet` |
| **状态 / 物理规划** | `TakeoffImpulse` | 计算地面起飞抬升速度与气动飞行模型跨维度恢复冲量 |
| **Mixin（客户端）** | `ClientEventHandlerTransferMixin` | 在 `ClientEventHandler.onEntityLoad` 观察本地玩家维度变化 |
| **Mixin（Accessor）** | `FlightCapabilityAccessor` | 暴露 `FlightCapability.equipmentManaged` 与 `synchronizeEquippedWings` |
| **Mixin（双端）** | `FlightCapabilityWingSyncMixin` | 维度传送后标记恢复状态，并在更换翅膀类型时同步给持有者与附近观察者 |
| **Mixin（双端）** | `ServerboundControlFlyingHandlerMixin` | 接管服务端起飞控制包：同步装备翅膀、临时释放残留原版飞行标记、重武装飞行态并同步拒绝状态 |
| **Mixin（客户端）** | `WingsAcClientTakeoffMixin` | 起飞按键时释放残留 `TwilightTeleport` 镜头输入锁、同步本地翅膀装备并发送恢复起飞冲量 |

> 注：以上 8 个类均依赖 `libs/WingsAC-compile.jar` 与 `libs/PuzzlesLib-v21.1.52-1.21.1-Fabric.jar` 参与编译，但由于 [fabric.mod.json](src/main/resources/fabric.mod.json) 未引用 `plaincraft-wings-dimension-recovery.mixins.json`，打包后它们在游戏内**不会生效**。

## 模组信息与依赖

| 项目 | 值 |
| --- | --- |
| **Mod ID** | `plaincraft_wings_tacz_punchy_render_compat` |
| **Mod 名称** | `PlainCraft Wings TACZ Punchy Render Compat` |
| **当前版本** | `0.1.0-local` |
| **运行环境** | `client`（在 `fabric.mod.json` 中声明） |
| **维护状态** | `⚠️ 归档 / 当前整合包未启用` |
| **强制依赖（来自 `fabric.mod.json`）** | `fabricloader >= 0.16.10`、`minecraft = 1.21.1`、`java >= 21`、`wings_ac >= 0.1.0-alpha.6`、`punchy = 2.7d`、`tacz *` |
| **元数据定义** | [fabric.mod.json](src/main/resources/fabric.mod.json) |

## 构建说明

本工程使用 **Gradle + Fabric Loom（Official Mojang Mappings）** 与 **JDK 21** 构建，编译依赖已随仓库存放在 `libs/`（`WingsAC-compile.jar` 与 `PuzzlesLib-v21.1.52-1.21.1-Fabric.jar`）：

```powershell
.\gradlew build
```

构建产物输出至 `build/libs/plaincraft-wings-tacz-punchy-render-compat-0.1.0-local.jar`。

> 注：仓库内的 [deploy.ps1](deploy.ps1) 为早期独立部署脚本（指向旧产物名 `plaincraft-wings-dimension-recovery-*.jar` 及本地环境路径），与当前 `gradle.properties` 中的 `archives_base_name=plaincraft-wings-tacz-punchy-render-compat` 不匹配，仅供参考。

## 目录结构

```text
plaincraft-wings-tacz-punchy-render-compat/
├── .github/
│   ├── ISSUE_TEMPLATE/
│   │   ├── bug_report.md
│   │   └── feature_request.md
│   └── PULL_REQUEST_TEMPLATE.md
├── libs/
│   ├── PuzzlesLib-v21.1.52-1.21.1-Fabric.jar
│   └── WingsAC-compile.jar
├── src/main/
│   ├── java/local/
│   │   ├── plaincraftwingstaczpunchy/mixin/       # [已接线] TaCZ + Punchy 渲染防重层 Mixin
│   │   │   ├── PunchyArmRendererTaczMixin.java
│   │   │   └── WeaponMasterItemInHandTaczMixin.java
│   │   └── plaincraft/wingsdimensionrecovery/     # [未接线] Wings 跨维度恢复（8 个类）
│   │       ├── ClientFlightRecoveryState.java
│   │       ├── ServerFlightRecoveryState.java
│   │       ├── TakeoffImpulse.java
│   │       └── mixin/
│   │           ├── ClientEventHandlerTransferMixin.java
│   │           ├── FlightCapabilityAccessor.java
│   │           ├── FlightCapabilityWingSyncMixin.java
│   │           ├── ServerboundControlFlyingHandlerMixin.java
│   │           └── WingsAcClientTakeoffMixin.java
│   └── resources/
│       ├── fabric.mod.json
│       ├── plaincraft-wings-dimension-recovery.mixins.json      # 未在 fabric.mod.json 中注册
│       └── plaincraft-wings-tacz-punchy-render-compat.mixins.json
├── .gitignore
├── build.gradle
├── deploy.ps1
├── gradle.properties
└── settings.gradle
```

## 许可证

本仓库源码与构建配置中未包含 `LICENSE` 文件，[fabric.mod.json](src/main/resources/fabric.mod.json) 亦未声明 `license` 字段（**未声明**），仅限 PlainCraft /「云游四海」整合包归档参考。
---

## 🧩 云游四海生态

本项目属于 **[云游四海（PlainCraft）](https://github.com/My-World-Traveling-the-World)** Minecraft 1.21.1 Fabric 开源模组生态：

- 🌏 **[云游四海组织主页](https://github.com/My-World-Traveling-the-World)** — 全生态 44 个公开模组/组件索引与世界生成架构总览
- 🔌 **[PlainCraft-Worldgen-API](https://github.com/My-World-Traveling-the-World/PlainCraft-Worldgen-API)** — 公共世界生成与负载协同前置契约（`roadweaver_api`）
- 🌊 **[Streams-Reflowing](https://github.com/My-World-Traveling-the-World/Streams-Reflowing)** → 🏯 **[PlainCraft-Great-Wall](https://github.com/My-World-Traveling-the-World/PlainCraft-Great-Wall)** → 🛤️ **[Roadweaver-Remastered](https://github.com/My-World-Traveling-the-World/Roadweaver-Remastered)** — 主世界严格串行生成核心三部曲
