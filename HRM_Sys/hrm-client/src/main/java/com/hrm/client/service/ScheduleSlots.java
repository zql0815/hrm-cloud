package com.hrm.client.service;

import com.hrm.common.entity.SysSchedule;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 按排班自身的上下班时间，推导一天四次卡的可打卡窗口。
 *
 * 四次卡槽位顺序固定：IN1 上班 → OUT1 午休下班 → IN2 午休返岗 → OUT2 下班。
 * 窗口不再写死朝九晚六，而是围绕排班的 startTime / lunchStart / lunchEnd / endTime 生成；
 * 排班没配截止时间时，用默认宽限补一个截止点。字段缺失时回退到默认朝九晚六窗口。
 */
public final class ScheduleSlots {

    /** 上班/返岗卡可提前多少分钟开始 */
    private static final int PRE_MIN = 10;
    /** 午休下班 / 返岗 / 下班卡，截止时间相对标准时间的宽限分钟 */
    private static final int GRACE_MIN = 30;

    public static final LocalTime DEF_START = LocalTime.of(9, 0);
    public static final LocalTime DEF_END = LocalTime.of(18, 0);
    public static final LocalTime DEF_LUNCH_START = LocalTime.of(12, 0);
    public static final LocalTime DEF_LUNCH_END = LocalTime.of(13, 30);

    private ScheduleSlots() {}

    public static final class Slot {
        public String key;
        public String label;
        /** 该段的标准打卡时间（上班=排班开始 / 午休下班=午休开始 / 返岗=午休结束 / 下班=排班结束），补卡时间取它 */
        public LocalTime at;
        public LocalTime start;
        public LocalTime end;

        public Slot(String key, String label, LocalTime at, LocalTime start, LocalTime end) {
            this.key = key;
            this.label = label;
            this.at = at;
            this.start = start;
            this.end = end;
        }
    }

    private static LocalTime nz(LocalTime v, LocalTime def) {
        return v != null ? v : def;
    }

    /** 按排班推导四个槽位；schedule 为 null 时返回默认朝九晚六窗口。 */
    public static List<Slot> resolve(SysSchedule s) {
        LocalTime start = s != null ? nz(s.getStartTime(), DEF_START) : DEF_START;
        LocalTime end = s != null ? nz(s.getEndTime(), DEF_END) : DEF_END;
        LocalTime lunchStart = s != null ? nz(s.getLunchStart(), DEF_LUNCH_START) : DEF_LUNCH_START;
        LocalTime lunchEnd = s != null ? nz(s.getLunchEnd(), DEF_LUNCH_END) : DEF_LUNCH_END;

        LocalTime in1End = (s != null && s.getClockInDeadline() != null)
                ? s.getClockInDeadline() : start.plusMinutes(GRACE_MIN);
        LocalTime out2End = (s != null && s.getClockOutDeadline() != null)
                ? s.getClockOutDeadline() : end.plusMinutes(GRACE_MIN);

        List<Slot> slots = new ArrayList<>();
        slots.add(new Slot("IN1", "上班卡", start, start.minusMinutes(PRE_MIN), in1End));
        slots.add(new Slot("OUT1", "午休下班卡", lunchStart, lunchStart, lunchStart.plusMinutes(GRACE_MIN)));
        slots.add(new Slot("IN2", "午休返岗卡", lunchEnd, lunchEnd.minusMinutes(PRE_MIN), lunchEnd.plusMinutes(GRACE_MIN)));
        slots.add(new Slot("OUT2", "下班卡", end, end, out2End));
        return slots;
    }

    /**
     * 当天的下班打卡窗口是否还没结束（截止取 OUT2：配了下班截止用截止，否则下班时间后留 30 分钟宽限）。
     * 只对“今天”返回 true；历史日期已到期，按缺卡/早退正常结算。
     * 窗口未结束时最后一张 OUT 通常是午休下班卡，不能提前当成早退或缺下班。
     */
    public static boolean beforeEveningDeadline(LocalDate date, SysSchedule s) {
        if (date == null || !date.equals(LocalDate.now())) {
            return false;
        }
        LocalTime deadline = DEF_END.plusMinutes(GRACE_MIN);
        for (Slot slot : resolve(s)) {
            if ("OUT2".equals(slot.key)) {
                deadline = slot.end;
                break;
            }
        }
        return LocalTime.now().isBefore(deadline);
    }

    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");

    /** 下发给前端的槽位视图：时间转成 HH:mm 字符串，结构与前端槽位模板对齐。 */
    public static List<Map<String, Object>> slotsView(SysSchedule s) {
        List<Map<String, Object>> view = new ArrayList<>();
        for (Slot slot : resolve(s)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("key", slot.key);
            m.put("label", slot.label);
            m.put("atText", slot.at.format(HHMM));
            m.put("startText", slot.start.format(HHMM));
            m.put("endText", slot.end.format(HHMM));
            view.add(m);
        }
        return view;
    }
}
