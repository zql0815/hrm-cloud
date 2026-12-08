package com.hrm.common.config;

import cn.hutool.core.date.ChineseDate;
import cn.hutool.core.date.chinese.SolarTerms;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class HolidayPreset {
    public static final int TYPE_HOLIDAY = 2;
    public static final int TYPE_ADJUST_WORK = 3;

    public static class Entry {
        public final LocalDate date;
        public final int type;
        public final String remark;
        public final long deptId;

        public Entry(LocalDate d, int t, String r) {
            this.date = d;
            this.type = t;
            this.remark = r;
            this.deptId = 0L;
        }

        public Entry(int y, int m, int d, int t, String r) {
            this.date = LocalDate.of(y, m, d);
            this.type = t;
            this.remark = r;
            this.deptId = 0L;
        }
    }

    public static List<Entry> getYear(int year) {
        List<Entry> list = new ArrayList<>();
        addFixed(list, year);
        addSpringFestival(list, year);
        add3DayFestival(list, year, FestivalEntry.DRAGON_BOAT);
        add3DayFestival(list, year, FestivalEntry.MID_AUTUMN);
        addQingming(list, year);
        dedupe(list);
        return list;
    }

    private static void addFixed(List<Entry> list, int year) {
        for (int d = 1; d <= 3; d++) list.add(new Entry(year, 1, d, TYPE_HOLIDAY, "元旦"));
        for (int d = 1; d <= 5; d++) list.add(new Entry(year, 5, d, TYPE_HOLIDAY, "劳动节"));
        for (int d = 1; d <= 7; d++) list.add(new Entry(year, 10, d, TYPE_HOLIDAY, "国庆节"));
    }

    private static void addSpringFestival(List<Entry> list, int year) {
        ChineseDate firstDay = new ChineseDate(year, 1, 1);
        LocalDate l1 = LocalDate.of(firstDay.getGregorianYear(), firstDay.getGregorianMonthBase1(), firstDay.getGregorianDay());
        list.add(new Entry(l1.minusDays(1), TYPE_HOLIDAY, "除夕"));
        for (int i = 0; i < 7; i++) list.add(new Entry(l1.plusDays(i), TYPE_HOLIDAY, "春节"));
    }

    private enum FestivalEntry {
        DRAGON_BOAT(5, 5, "端午节"),
        MID_AUTUMN(8, 15, "中秋节");

        final int lunarMonth;
        final int lunarDay;
        final String name;

        FestivalEntry(int m, int d, String n) {
            this.lunarMonth = m;
            this.lunarDay = d;
            this.name = n;
        }
    }

    private static void add3DayFestival(List<Entry> list, int year, FestivalEntry fe) {
        ChineseDate cd = new ChineseDate(year, fe.lunarMonth, fe.lunarDay);
        LocalDate center = LocalDate.of(cd.getGregorianYear(), cd.getGregorianMonthBase1(), cd.getGregorianDay());
        add3DayWrap(list, center, fe.name);
    }

    private static void addQingming(List<Entry> list, int year) {
        LocalDate center = null;
        for (int d = 1; d <= 10; d++) {
            LocalDate candidate = LocalDate.of(year, 4, d);
            if ("清明".equals(SolarTerms.getTerm(candidate))) {
                center = candidate;
                break;
            }
        }
        if (center == null) center = LocalDate.of(year, 4, 5);
        add3DayWrap(list, center, "清明节");
    }

    private static void add3DayWrap(List<Entry> list, LocalDate center, String name) {
        java.time.DayOfWeek dow = center.getDayOfWeek();
        LocalDate d1, d2, d3;
        switch (dow) {
            case SATURDAY:
                d1 = center.minusDays(1);
                d2 = center;
                d3 = center.plusDays(1);
                break;
            case SUNDAY:
                d1 = center.minusDays(2);
                d2 = center.minusDays(1);
                d3 = center;
                break;
            case MONDAY:
                d1 = center.minusDays(2);
                d2 = center.minusDays(1);
                d3 = center;
                break;
            case FRIDAY:
                d1 = center;
                d2 = center.plusDays(1);
                d3 = center.plusDays(2);
                break;
            default:
                d1 = center.minusDays(1);
                d2 = center;
                d3 = center.plusDays(1);
                break;
        }
        list.add(new Entry(d1, TYPE_HOLIDAY, name));
        list.add(new Entry(d2, TYPE_HOLIDAY, name));
        list.add(new Entry(d3, TYPE_HOLIDAY, name));
    }

    private static void dedupe(List<Entry> list) {
        java.util.Set<LocalDate> seen = new java.util.HashSet<>();
        List<Entry> result = new ArrayList<>();
        for (Entry e : list) {
            if (seen.add(e.date)) result.add(e);
        }
        list.clear();
        list.addAll(result);
    }
}