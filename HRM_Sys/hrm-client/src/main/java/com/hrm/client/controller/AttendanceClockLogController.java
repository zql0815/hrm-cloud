package com.hrm.client.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import com.hrm.client.service.AttendanceService;
import com.hrm.client.service.AttendanceClockLogService;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.AttendanceClockLog;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/attendanceClockLog")
public class AttendanceClockLogController {
    private final AttendanceClockLogService attendanceClockLogService;
    private final AttendanceService attendanceService;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AttendanceClockLogController(AttendanceClockLogService attendanceClockLogService, JdbcTemplate jdbcTemplate,AttendanceService attendanceService) {
        this.attendanceClockLogService = attendanceClockLogService;
        this.jdbcTemplate = jdbcTemplate;
        this.attendanceService = attendanceService;
    }

    @PostMapping("/clock")
    public ResponseResult<Void> clock(@RequestBody AttendanceClockLog attendanceClockLog, HttpServletRequest request) {
        String loc = attendanceClockLog.getLocation();
        System.out.println("========== 打卡请求 ==========");
        System.out.println("userId=" + attendanceClockLog.getUserId());
        System.out.println("前端传来的location: [" + loc + "]");
        if (loc == null || loc.trim().isEmpty()) {
            String ip = request.getRemoteAddr();
            System.out.println("[IP] request.getRemoteAddr()=" + ip);
            boolean isLocalhost = ip == null || ip.isEmpty()
                    || ip.equals("::1") || ip.equals("0:0:0:0:0:0:0:1")
                    || ip.startsWith("127.") || ip.startsWith("192.168.") || ip.startsWith("10.");
            if (isLocalhost) {
                loc = "本机";
            } else {
                String ipLoc = resolveLocationByIp(ip);
                loc = ipLoc != null ? ipLoc : loc;
            }
            attendanceClockLog.setLocation(loc);
            System.out.println("[兜底] => " + loc);
        }
        System.out.println("最终存入: [" + attendanceClockLog.getLocation() + "]");
        System.out.println("===============================");
        attendanceClockLogService.clockIn(attendanceClockLog);
        return ResponseResult.success(null);
    }

    private String resolveLocationByIp(String ip) {
        String apiUrl = "http://ip-api.com/json/" + (ip == null ? "" : ip) + "?lang=zh-CN&fields=status,country,regionName,city,district";
        System.out.println("[IP定位] 请求URL: " + apiUrl);
        try {
            URL url = new URL(apiUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");
            int code = conn.getResponseCode();
            System.out.println("[IP定位] HTTP状态码: " + code);
            if (code != 200) { System.out.println("[IP定位] HTTP失败"); return null; }
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            String body = sb.toString();
            System.out.println("[IP定位] 原始响应: " + body);
            JsonNode node = objectMapper.readTree(body);
            if ("success".equals(node.path("status").asText())) {
                StringBuilder result = new StringBuilder();
                String country = node.path("country").asText("");
                String region = node.path("regionName").asText("");
                String city = node.path("city").asText("");
                String district = node.path("district").asText("");
                if (!country.isEmpty()) result.append(country);
                if (!region.isEmpty()) result.append(region);
                if (!city.isEmpty()) result.append(city);
                if (!district.isEmpty()) result.append(district);
                System.out.println("[IP定位] 解析结果: " + result);
                return result.length() > 0 ? result.toString() : null;
            } else {
                System.out.println("[IP定位] status不是success: " + node.path("status").asText());
            }
        } catch (Exception e) {
            System.out.println("[IP定位] 异常!!!!: " + e.getClass().getSimpleName() + " - " + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    @PostMapping
    public ResponseResult<Void> add(@RequestBody AttendanceClockLog attendanceClockLog) {
        //attendanceClockLogService.insert(attendanceClockLog);
        LocalDate clockDate = attendanceClockLog.getClockTime() != null
                ? attendanceClockLog.getClockTime().toLocalDate()
                : LocalDate.now();
        if (attendanceClockLog.getUserId() != null) {
            attendanceService.recalcForUserAndDate(attendanceClockLog.getUserId(), clockDate);
        }
        return ResponseResult.success(null);
    }


    /**
     * 查询某用户某天的打卡记录
     * GET /attendanceClockLog/list?userId=1&date=2026-11-27
     */
    @GetMapping("/list")
    public ResponseResult<List<AttendanceClockLog>> list(@RequestParam Long userId,
                                                          @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        LocalDateTime startTime = date.atStartOfDay();
        LocalDateTime endTime = date.plusDays(1).atStartOfDay();
        return ResponseResult.success(attendanceClockLogService.selectByUserAndDate(userId, startTime, endTime));
    }


    @GetMapping("/cleanToday")
    public ResponseResult<Void> cleanToday(@RequestParam Long userId,
                                           @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();
        jdbcTemplate.update(
                "DELETE FROM attendance_clock_log WHERE user_id = ? AND clock_time BETWEEN ? AND ?",
                userId, start, end);
        jdbcTemplate.update(
                "DELETE FROM attendance WHERE user_id = ? AND clock_date = ?",
                userId, date);
        return ResponseResult.success(null);
    }
}