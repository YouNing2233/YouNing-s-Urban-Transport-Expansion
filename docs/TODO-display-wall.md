# 显示屏（出入口、墙上）实现进度

## 已确认参数
- 尺寸 2 格长 × 0.5 格高（256×64 px，1 格=128 px）
- 背景 #33363A、2 px 黑边 #000000、白字、字号 18 px（条高 28%）
- 默认文字「欢迎乘坐北京地铁」，从下往上滚，12 秒/行
- 刷子右键开配置界面（文字 / 文字色 / 背景色，MTR ColorPicker）
- 服务端同步参考 TJM：IPacket → C2S → server.execute → setChanged(); syncData();

## 已完成
- lock/BlockDisplayWall.java：方块 + Tile（text/textColor/bgColor、NBT save/load、setData 里 setChanged()+syncData()）
- client/DisplayWallTextures.java：一行文字烘焙成 256×64 透明贴图 + 缓存
- 渲染预览：C:\Users\lingxii\Downloads\显示屏_竖向滚动演示.html、显示屏_字号对比.png

## 待做
1. ender/RenderDisplayWall.java：底色 quad + 黑边，再按 (t mod 12s)/12s 平移两张 256×64 文字图并裁剪
2. UseBlockEntityTypes 注册 display_wall；UseItems 注册方块+物品；客户端注册渲染器
3. blockstate / 模型 / 物品图标 / lang（lock.use.display_wall、use.config.*）
4. PidsBjConfigScreen 改造为通用配置界面 + 新增 PACKET_UPDATE_DISPLAY_CONFIG
5. PIDS 配置改走同一套服务端同步
6. CI 双绿 → 装两个实例 → 归档
