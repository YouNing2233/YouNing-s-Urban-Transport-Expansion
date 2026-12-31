package younin.use.block;

/**
 * 列车时刻表（北京、22号线）：贴墙 1×1 方块，行为完全套用 {@link BlockTimetableBj}。
 *
 * <p>唯一区别是贴图版式：渲染器按方块类型选用 22 号线版式（1024×1024、6–22 点 17 行、
 * 最多 10 列、粉蓝配色），见 {@code client/TimetableCanvas22}。
 * 复用同一个方块实体类型（{@code UseBlockEntityTypes.TIMETABLE_BJ}），配置界面与网络包无需改动。</p>
 */
public class BlockTimetableBj22 extends BlockTimetableBj {
}
