# 修改报告：PIDS 配置「退出即恢复默认」修复 + 删除「显示屏（出入口、墙上）」

> 提交范围：`common` 模块（Fabric / Forge 共用）
> 改动统计：19 个文件，+179 / −651（另有本报告 1 个新文件）
> 状态：代码已改完，静态检查（残留引用 / JSON 合法性 / 括号结构）全部通过；按你的要求**未在本地构建**，由 CI 编译

---

## 一、PIDS 设置退出配置界面后全部变回默认

### 1.1 现象

手持 MTR 刷子右键 PIDS（含吊板/单面变体）打开配置界面，把「实时到站」「仅显示首末班车」、
广告类别/广告、屏蔽站台、显示页都设好，点完成/关掉界面，屏幕上又回到默认样式；再打开配置界面，
勾选项和广告选择全部复位。

### 1.2 根因（已定位到具体代码行）

配置的往返链路本身是通的（客户端 → 自定义 C2S 包 → 服务端方块实体 → NBT 落盘），
问题出在**服务端落值那一步把玩家的选择扔掉了**：

1. `common/src/main/java/younin/use/packet/UsePackets.java`（旧版第 75 行）
   服务端收到配置包后写的是
   `tile.setData(messages, hideArrival, platformIds, displayPage, true, false);`
   —— 两个开关被**硬编码**成 `useRealTime = true`、`onlyFirstLastTrain = false`。
   于是不管界面里勾了什么，服务端一律按默认值保存并广播回客户端。

2. 同一个 6 参重载 `BlockPidsBj.TileEntityBlockPidsBj#setData`（旧版第 456 行）只把
   `messages[0]` 重写成「开关标记」，**从不解析** `messages[1]` 里的广告标记，
   紧接着调用的 `syncFlagMarker()`（旧版第 428 行）反而用服务端上的旧值
   （`categories / categoryIndex / advertisementIndex`）把 `messages[1]` 覆盖掉。
   广告选择就这样在落盘前被抹掉了。

3. MTR 的 `TileEntityPIDS` 里 `syncData()` 只做
   `((ServerLevel) level).getChunkSource().blockChanged(pos)`（见
   `test\Yomis-Minecraft-Transit-Railway-1.20.1\common\src\main\java\mtr\mappings\BlockEntityClientSerializableMapper.java`），
   并不保证把新的方块实体 NBT 推给客户端；旧实现完全依赖这条广播，玩家本机也不一定能收到权威值。

一句话：**广告选择靠「藏进 messages 的隐藏标记」传递，但服务端既不解析它、还用旧值覆盖它；
两个开关则被写死成默认值。** 所以「无论广告还是其它选项」都会复位。

### 1.3 修法

**协议改成显式字段，不再靠隐藏标记猜。** 自定义包 `use:update_pids_config` 的负载从
`pos + messages[] + hideArrival[] + platformIds[] + displayPage` 扩展为：

```
pos, messages[], hideArrival[], platformIds[], displayPage,
useRealTime, onlyFirstLastTrain,
categoryIds[], categoryIndex, advertisementIndex
```

| 文件 | 改动 |
| --- | --- |
| `common/.../packet/UsePackets.java` | 重写（133 → 145 行）。新增 `record PidsConfig` 统一负责读写整个负载；`sendPidsConfig(...)` 参数补全 5 个字段；`onPidsConfigC2S` 不再硬编码开关，改为调用 `tile.applyConfig(..., pushToClients = true)`，落值后**主动回包**给同维度所有玩家；`onPidsConfigS2C` 用同一套字段刷新本地（`pushToClients = false`）。 |
| `common/.../block/BlockPidsBj.java` | 新增 `applyConfig(...)`（第 233 行起，+36 行）：一次性写 `useRealTime / onlyFirstLastTrain / categories / categoryIndex / advertisementIndex`，下标做 `floorMod` 与 `max(0, …)` 夹取，清掉 `advertisement` 缓存，再交给 MTR 的 `super.setData(...)` 拷贝数组并落盘，最后 `syncFlagMarker()` 回写隐藏标记做旧存档兼容。 |
| `common/.../screen/PidsBjConfigScreen.java` | `sendConfigToServer`（第 200 行起）改为**从方块实体读广告选择**（`getCategories/getCategoryIndex/getAdvertisementIndex`）——广告是子界面直接写回方块实体的，界面里的快照是旧的；客户端先 `applyConfig(..., false)` 即时生效，再发包。另修：`init()` 在从子界面（选站台 / 选广告）返回时会被再次调用，旧代码会把页码输入框重置回构造时的值，现在加 `pageInputInitialised` 只在首次初始化时填值（第 66/121 行）。 |

保留的兼容路径：
- `setData(...)` 4 参重载与 `readFlagMarker/readAdMarker` 未删，旧存档里只有 messages 标记、
  或其它途径（如 MTR 原生 PIDS 包）写入时仍能还原；
- `writeCompoundTag/readCompoundTag` 里的显式 NBT 键优先于标记，不会互相打架；
- 客户端渲染侧 `RenderPidsBj.resolveAdvertisement()` 本来就是按 `categories + 下标` 惰性解析的，
  `advertisement = null` 即失效，因此服务端回包后画面会立刻刷新，无需重启。

### 1.4 建议的验证步骤

1. 单人：PIDS 设「实时到站＝关」「仅首末班＝开」，选一个广告类别与广告，屏蔽某站台，页码改 2 → 关闭界面
   → 画面立刻变化；重开配置界面，四项都还是新值。
2. `Esc` 退出世界再进（或 `/reload`）：配置仍在（验证 `writeCompoundTag/readCompoundTag`）。
3. 专用服务器 + 两个客户端：A 改配置，B 屏幕同步变化；B 重启客户端后仍是新配置。

---

## 二、删除「显示屏（出入口、墙上）」

### 2.1 删除的代码（4 个文件）

- `common/src/main/java/younin/use/block/BlockDisplayWall.java`（141 行）
- `common/src/main/java/younin/use/client/DisplayWallScreen.java`（104 行）
- `common/src/main/java/younin/use/client/DisplayWallTextures.java`（102 行）
- `common/src/main/java/younin/use/render/RenderDisplayWall.java`（102 行）

### 2.2 删除的资源（5 个）

`assets/use/blockstates/display_wall.json`、`assets/use/models/block/display_wall.json`、
`assets/use/models/item/display_wall.json`、`assets/use/textures/block/display_wall.png`、
`assets/use/textures/item/display_wall.png`

### 2.3 清理的注册点与翻译

| 文件 | 改动 |
| --- | --- |
| `UseItems.java` | 删掉 `DISPLAY_WALL` / `DISPLAY_WALL_ITEM` 两个注册项；「北京地铁」创造模式标签页与兜底的原版「工具与实用物品」页里同步移除该项（−19/+2 行）。 |
| `UseBlockEntityTypes.java` | 删掉 `display_wall` 方块实体注册与 `BlockDisplayWall` 导入（−6 行）。 |
| `UseClient.java` | 删掉 `RenderDisplayWall` 渲染器注册（−2 行）。 |
| `packet/IPacket.java` | 删掉 `PACKET_UPDATE_DISPLAY_CONFIG` 通道常量。 |
| `UsePackets.java` | 删掉 `sendDisplayConfig`、`onDisplayConfigC2S/S2C` 三处显示屏同步代码与接收器注册。 |
| `assets/use/lang/zh_cn.json` / `en_us.json` | 删掉 `block.use.display_wall`、`gui.use.display_wall` 两条翻译。 |
| `docs/TODO-display-wall.md` | 该文件是显示屏功能的开发进度清单，功能已删除，整份移除（需要时可从 git 历史恢复）。 |

### 2.4 检查结果

- 全仓 `*.java` / `*.json` 搜索 `DisplayWall|display_wall|DISPLAY_WALL|PACKET_UPDATE_DISPLAY_CONFIG`：
  **0 处残留**；
- `en_us.json` / `zh_cn.json` 用 `ConvertFrom-Json` 校验：**均合法**；
- 7 个改动过的 `.java` 文件做括号/引号平衡与花括号闭合检查：**全部通过**；
- 按你的要求不跑 `gradlew`，编译交给 CI。

### 2.5 需要知道的副作用

旧存档里已经放置的 `display_wall` 方块在新版本会变成「未知方块」——进世界时被清成空气并可能在日志里
留一条缺失注册名的警告。这是删除注册项的必然结果；如果想保留旧存档里的显示屏，需要保留方块+方块实体注册
只删配方/物品，请告诉我，我改成「隐藏但仍可加载」的方案。

---

## 三、下一步

代码已经改完、静态检查通过，剩下的由你推送后 CI 编译验证。进游戏时按 §1.4 的三条走一遍即可
（单人改设置 → 重开界面仍保留；退世界再进仍保留；双客户端 A 改 B 同步、B 重启后仍保留）。
