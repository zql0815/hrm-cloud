package com.hrm.admin.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrm.common.entity.SysWorkCalendar;
import com.hrm.common.mapper.SysWorkCalendarMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Iterator;
import java.util.Map;

/**
 * 启动时从公开节假日接口同步「当年 + 次年」的法定节假日与调休补班，
 * 写入 sys_work_calendar（dept_id = 0，全员生效）。
 *
 * 规则：
 * - 接口返回 holiday = true  → type = 2（法定节假日，休息）
 * - 接口返回 holiday = false → type = 3（调休上班）
 * - 只补充库里不存在的日期，已存在的记录不覆盖（保护 HR / 主管的人工调整）
 * - 接口不可用时静默跳过，由 HolidayBootstrap 的本地预设兜底
 */
@Slf4j
@Component
@Order(1)
public class HolidaySyncRunner implements CommandLineRunner {

    private static final String API = "https://timor.tech/api/holiday/year/";
    private static final long GLOBAL_DEPT_ID = 0L;

    private final SysWorkCalendarMapper mapper;
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    public HolidaySyncRunner(SysWorkCalendarMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void run(String... args) {
        int year = LocalDate.now().getYear();
        sync(year);
        sync(year + 1);
    }

    private void sync(int year) {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(API + year))
                    .timeout(Duration.ofSeconds(6))
                    .header("User-Agent", "Mozilla/5.0")
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                log.warn("[HolidaySync] {} http status {}", year, res.statusCode());
                return;
            }
            JsonNode root = json.readTree(res.body());
            JsonNode holiday = root.get("holiday");
            if (holiday == null || !holiday.isObject()) {
                log.warn("[HolidaySync] {} 返回体里没有 holiday 节点", year);
                return;
            }

            int inserted = 0, skipped = 0;
            Iterator<Map.Entry<String, JsonNode>> it = holiday.fields();
            while (it.hasNext()) {
                Map.Entry<String, JsonNode> entry = it.next();
                JsonNode node = entry.getValue();
                String dateText = node.hasNonNull("date") ? node.get("date").asText() : null;
                if (dateText == null || dateText.length() < 10) continue;

                LocalDate date;
                try {
                    date = LocalDate.parse(dateText.substring(0, 10));
                } catch (Exception e) {
                    continue;
                }
                boolean isHoliday = node.has("holiday") && node.get("holiday").asBoolean();
                String name = node.hasNonNull("name") ? node.get("name").asText() : "";
                int type = isHoliday ? 2 : 3;

                SysWorkCalendar exists = mapper.selectByDateAndDept(date, GLOBAL_DEPT_ID);
                if (exists != null) {
                    skipped++;
                    continue;
                }

                SysWorkCalendar cal = new SysWorkCalendar();
                cal.setCalendarDate(date);
                cal.setType(type);
                cal.setDeptId(GLOBAL_DEPT_ID);
                cal.setRemark(name);
                mapper.insert(cal);
                inserted++;
            }
            log.info("[HolidaySync] {} 完成：新增 {} 条，跳过（已存在）{} 条", year, inserted, skipped);
        } catch (Exception ex) {
            log.warn("[HolidaySync] {} 同步失败（不影响启动）：{}", year, ex.toString());
        }
    }
}
