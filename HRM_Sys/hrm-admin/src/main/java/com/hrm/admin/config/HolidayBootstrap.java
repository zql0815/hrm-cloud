package com.hrm.admin.config;

import com.hrm.common.config.HolidayPreset;
import com.hrm.common.entity.SysWorkCalendar;
import com.hrm.common.mapper.SysWorkCalendarMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
public class HolidayBootstrap implements CommandLineRunner {

    private final SysWorkCalendarMapper mapper;

    public HolidayBootstrap(SysWorkCalendarMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void run(String... args) {
        int year = LocalDate.now().getYear();
        loadYear(year);
        loadYear(year + 1);
    }

    private void loadYear(int year) {
        List<HolidayPreset.Entry> entries = HolidayPreset.getYear(year);
        if (entries.isEmpty()) {
            log.info("[HolidayBootstrap] No preset for year {}", year);
            return;
        }
        int inserted = 0, updated = 0, skipped = 0;
        for (HolidayPreset.Entry e : entries) {
            SysWorkCalendar existing = mapper.selectByDateAndDept(e.date, e.deptId);
            if (existing != null) {
                if (existing.getType() == HolidayPreset.TYPE_ADJUST_WORK) {
                    skipped++;
                    continue;
                }
                existing.setType(e.type);
                existing.setRemark(e.remark);
                mapper.update(existing);
                updated++;
            } else {
                SysWorkCalendar cal = new SysWorkCalendar();
                cal.setCalendarDate(e.date);
                cal.setType(e.type);
                cal.setDeptId(e.deptId);
                cal.setRemark(e.remark);
                mapper.insert(cal);
                inserted++;
            }
        }
        log.info("[HolidayBootstrap] {} holidays loaded: inserted={}, updated={}, skipped(madeup)={}, total={}",
                year, inserted, updated, skipped, entries.size());
    }
}