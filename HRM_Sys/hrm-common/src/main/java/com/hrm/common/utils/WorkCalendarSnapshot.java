package com.hrm.common.utils;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.hrm.common.entity.SysWorkCalendar;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 工作日历发布快照的序列化工具。
 * 用固定字段顺序输出紧凑 JSON，便于"当前数据 vs 上次发布"直接做字符串比对判断是否有未发布改动。
 */
public final class WorkCalendarSnapshot {

    private WorkCalendarSnapshot() {
    }

    public static String toJson(List<SysWorkCalendar> list) {
        JSONArray arr = new JSONArray();
        if (list != null) {
            for (SysWorkCalendar c : list) {
                if (c == null || c.getCalendarDate() == null) {
                    continue;
                }
                JSONObject o = new JSONObject();
                o.set("d", c.getCalendarDate().toString());
                o.set("t", c.getType());
                o.set("dept", c.getDeptId());
                o.set("r", c.getRemark());
                arr.add(o);
            }
        }
        return arr.toString();
    }

    public static List<SysWorkCalendar> fromJson(String json) {
        List<SysWorkCalendar> list = new ArrayList<>();
        if (json == null || json.isBlank()) {
            return list;
        }
        JSONArray arr = JSONUtil.parseArray(json);
        for (Object item : arr) {
            JSONObject o = (JSONObject) item;
            String d = o.getStr("d");
            if (d == null || d.isEmpty()) {
                continue;
            }
            SysWorkCalendar c = new SysWorkCalendar();
            c.setCalendarDate(LocalDate.parse(d));
            c.setCalendarMonth(d.length() >= 7 ? d.substring(0, 7) : d);
            c.setType(o.getInt("t", 1));
            c.setDeptId(o.getLong("dept", 0L));
            c.setRemark(o.getStr("r"));
            list.add(c);
        }
        return list;
    }
}
