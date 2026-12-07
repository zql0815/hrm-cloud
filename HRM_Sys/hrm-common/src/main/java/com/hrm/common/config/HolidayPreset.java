package com.hrm.common.config;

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
        public Entry(int y, int m, int d, int t, String r) {
            this.date = LocalDate.of(y, m, d);
            this.type = t;
            this.remark = r;
            this.deptId = 0L;
        }
    }

    public static List<Entry> getYear(int year) {
        List<Entry> list = new ArrayList<>();
        if (year == 2026) {
            list.add(new Entry(2026,1,1,2,"New Year"));
            list.add(new Entry(2026,1,2,2,"New Year"));
            list.add(new Entry(2026,1,3,2,"New Year"));
            list.add(new Entry(2026,1,4,3,"New Year makeup"));
            list.add(new Entry(2026,2,14,3,"Spring Festival makeup"));
            list.add(new Entry(2026,2,15,2,"Spring Festival Eve"));
            list.add(new Entry(2026,2,16,2,"Spring Festival"));
            list.add(new Entry(2026,2,17,2,"Spring Festival"));
            list.add(new Entry(2026,2,18,2,"Spring Festival"));
            list.add(new Entry(2026,2,19,2,"Spring Festival"));
            list.add(new Entry(2026,2,20,2,"Spring Festival"));
            list.add(new Entry(2026,2,21,2,"Spring Festival"));
            list.add(new Entry(2026,2,22,2,"Spring Festival"));
            list.add(new Entry(2026,2,23,2,"Spring Festival"));
            list.add(new Entry(2026,2,28,3,"Spring Festival makeup"));
            list.add(new Entry(2026,4,4,2,"Qingming Festival"));
            list.add(new Entry(2026,4,5,2,"Qingming Festival"));
            list.add(new Entry(2026,4,6,2,"Qingming Festival"));
            list.add(new Entry(2026,5,1,2,"Labor Day"));
            list.add(new Entry(2026,5,2,2,"Labor Day"));
            list.add(new Entry(2026,5,3,2,"Labor Day"));
            list.add(new Entry(2026,5,4,2,"Labor Day"));
            list.add(new Entry(2026,5,5,2,"Labor Day"));
            list.add(new Entry(2026,5,9,3,"Labor Day makeup"));
            list.add(new Entry(2026,6,19,2,"Dragon Boat Festival"));
            list.add(new Entry(2026,6,20,2,"Dragon Boat Festival"));
            list.add(new Entry(2026,6,21,2,"Dragon Boat Festival"));
            list.add(new Entry(2026,9,20,3,"National Day makeup"));
            list.add(new Entry(2026,9,25,2,"Mid-Autumn Festival"));
            list.add(new Entry(2026,9,26,2,"Mid-Autumn Festival"));
            list.add(new Entry(2026,9,27,2,"Mid-Autumn Festival"));
            list.add(new Entry(2026,10,1,2,"National Day"));
            list.add(new Entry(2026,10,2,2,"National Day"));
            list.add(new Entry(2026,10,3,2,"National Day"));
            list.add(new Entry(2026,10,4,2,"National Day"));
            list.add(new Entry(2026,10,5,2,"National Day"));
            list.add(new Entry(2026,10,6,2,"National Day"));
            list.add(new Entry(2026,10,7,2,"National Day"));
            list.add(new Entry(2026,10,10,3,"National Day makeup"));
        }
        return list;
    }
}