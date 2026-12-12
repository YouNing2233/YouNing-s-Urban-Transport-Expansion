# 北京高站台门（PSD）— 实施计划与已探明的事实

> 状态：资源层完成，Java 层待写。CI 当前绿（`a33c925`）。

## 已完成（已在 main）

- 物品图标：`assets/use/textures/item/psd_door_beijing.png`、`psd_glass_beijing.png`、`psd_glass_end_beijing.png`
- blockstates：`psd_door_beijing`（air，渲染器绘制）、`psd_glass_beijing`、`psd_glass_end_beijing`、`psd_top_beijing`
- 模型：60 个 `models/block/psd_glass_beijing_*` / `psd_glass_end_beijing_*`，`parent` 指向 `mtr:block/psd_glass_left_base` 等，贴图全部 `mtr:block/psd_glass_*`
- 校验：84 个 JSON 全部通过，blockstate 引用的 model 无缺失

## 已探明的事实（写代码时直接用）

| 事实 | 值 |
|---|---|
| 门基类 | `mtr.block.BlockPSDAPGDoorBase`（状态：`FACING` / `SIDE`(EnumSide) / `HALF` / `END` / `UNLOCKED`） |
| 玻璃基类 | `mtr.block.BlockPSDAPGGlassBase` |
| 玻璃端基类 | `mtr.block.BlockPSDAPGGlassEndBase` |
| 门的 BE | `BlockPSDAPGDoorBase.TileEntityPSDAPGDoorBase`（构造需 `BlockEntityType<?>`） |
| 门渲染 | TJM `RenderTianjinPSDDoor`（6.5 KB）已是 MTR 渲染逻辑的最小副本，改贴图路径即可复用 |
| MTR 自带物品 | `mtr.item.ItemPSDAPGBase(EnumPSDAPGItem, EnumPSDAPGType)` —— **枚举驱动，不能放置自定义方块**，所以必须自写物品 |

## 待写（按顺序）

1. `block/flag/BlockFlagPSDBeijing.java`（空标记接口）
2. `block/BlockPSDDoorBeijing.java`：`extends BlockPSDAPGDoorBase implements BlockFlagPSDBeijing`，`asItem()` 返回 `UseItems.PSD_DOOR_BEIJING_ITEM`，`createBlockEntity` 返回内嵌 `TileEntityPSDDoorBeijing`（用新的 `BlockEntityType`）
3. `block/BlockPSDGlassBeijing.java`、`block/BlockPSDGlassEndBeijing.java`（各 20 行）
4. `item/ItemPSDAPGBeijingBase.java`：**自写放置逻辑**
   - 门：底部 + `above()` 两个方块，写 `FACING`（`ctx.getHorizontalDirection()` 的反向）、`HALF`、`END`、`UNLOCKED=false`、`SIDE`
   - 玻璃 / 玻璃端：单块
5. `render/RenderPSDDoorBeijing.java`：复制 TJM 的 `RenderTianjinPSDDoor`，把 `tjmetro:textures/block/psd_door_tianjin_` → `mtr:textures/block/psd_door_`、`psd_door_end_tianjin_` → `psd_door_end_`、`light_%s.png` → 自备或 `mtr:textures/block/light_%s.png`
6. 注册：`UseItems`（3 方块 + 3 物品 + 北京页）、`UseBlockEntityTypes`（门的 BE 类型）、客户端渲染器注册
7. 后续功能渲染（第二轮）：门顶灯箱（样式 1/样式 2）、玻璃线路图跨块 UV 切片

## 注意

- `BlockPSDAPGDoorBase` 的 `updateShape` 会依据 `SIDE`/`END` 自动处理连排，**放置时状态写错会导致相邻门消失**，必须与 MTR 一致
- 门贴图 4 段：`psd_door_{top,bottom}_{left,right}_1`；玻璃端：`psd_door_end_{top,bottom}_{left,right}_{1,2}`