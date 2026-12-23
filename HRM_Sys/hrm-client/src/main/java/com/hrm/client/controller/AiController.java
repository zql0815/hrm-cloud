package com.hrm.client.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrm.common.dto.ResponseResult;
import com.hrm.common.entity.AiChatMessage;
import com.hrm.common.mapper.AiChatMessageMapper;
import com.hrm.common.mapper.AiUserMemoryMapper;
import com.hrm.common.entity.AiUserMemory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 豆包（火山方舟 Ark）对话接入。
 *
 * 调用的是 Ark 的 OpenAI 兼容接口：
 *   POST https://ark.cn-beijing.volces.com/api/v3/chat/completions
 *   Header: Authorization: Bearer <API Key>
 *   body.model 填「接入点 ID」（ep-xxxxxxxx）或模型名
 *
 * 设计原则：AI 只是增强，绝不能把主流程拖死。
 * 任何异常都返回 fallback=true，让前端退回本地的关键词兜底逻辑。
 */
@RestController
@RequestMapping("/ai")
public class AiController {

    private static final Logger log = LoggerFactory.getLogger(AiController.class);

    /** Ark API Key，从配置 doubao.api-key 读，建议用环境变量 DOUBAO_API_KEY 注入 */
    @Value("${doubao.api-key:}")
    private String apiKey;

    /** 接入点 ID（ep-xxx）或模型名，从 doubao.model 读 */
    @Value("${doubao.model:}")
    private String model;

    /** 接口地址，默认北京地域 */
    @Value("${doubao.endpoint:https://ark.cn-beijing.volces.com/api/v3/chat/completions}")
    private String endpoint;

    /** 是否开启深度思考，默认关闭：本场景不需要推理链，开着又慢又贵 */
    @Value("${doubao.thinking-enabled:false}")
    private boolean thinkingEnabled;

    /** 单次问答超时（秒），别设太长，否则用户盯着输入框等 */
    @Value("${doubao.timeout-seconds:20}")
    private int timeoutSeconds;

    /** 会话消息表：多轮对话落库，"打开"这种指代才认得上一句 */
    private final AiChatMessageMapper chatMapper;

    /** 长期记忆表："以后叫我牛大哥"这种偏好，换会话、重登都不丢 */
    private final AiUserMemoryMapper memoryMapper;

    /** 一段会话最多带多少条历史给模型，太多费 token 且容易跑偏 */
    private static final int HISTORY_LIMIT = 6;

    public AiController(AiChatMessageMapper chatMapper, AiUserMemoryMapper memoryMapper) {
        this.chatMapper = chatMapper;
        this.memoryMapper = memoryMapper;
    }

    private final ObjectMapper mapper = new ObjectMapper();

    /** 流式转发用的线程池：一个请求占一个线程读 Ark 的 SSE，别用主线程池 */
    private final ExecutorService aiPool = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "ai-stream");
        t.setDaemon(true);
        return t;
    });

    /** JDK 自带 HttpClient，复用连接，避免每次请求重新握手 */
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    /**
     * 健康检查：浏览器直接打开 /ai/health 就能看出密钥和接入点配没配好。
     * 只暴露是否配置成功，不返回密钥本身。
     */
    @GetMapping("/health")
    public ResponseResult<Map<String, Object>> health() {
        Map<String, Object> info = new HashMap<>();
        info.put("configured", isConfigured());
        info.put("model", isBlank(model) ? "" : model);      // ep-xxxx 这种不敏感，可直接看
        info.put("endpoint", endpoint);
        info.put("timeoutSeconds", timeoutSeconds);
        return ResponseResult.success(info);
    }

    /**
     * 取某段会话的历史（打开对话框时恢复上次聊到哪儿）。
     * 只读，查不着就当空列表，不报错。
     */
    @GetMapping("/history")
    public ResponseResult<List<Map<String, Object>>> history(@RequestParam("userId") Long userId,
                                                             @RequestParam("sessionId") String sessionId) {
        List<Map<String, Object>> out = new ArrayList<>();
        try {
            List<AiChatMessage> rows = chatMapper.selectRecent(userId, sessionId, 50);
            for (int i = rows.size() - 1; i >= 0; i--) {      // 倒序查出来的，反成时间顺序
                AiChatMessage r = rows.get(i);
                Map<String, Object> m = new HashMap<>();
                m.put("role", r.getRole());
                m.put("text", r.getContent());
                out.add(m);
            }
        } catch (Exception e) {
            log.warn("读取 AI 会话失败：{}", e.toString());
        }
        return ResponseResult.success(out);
    }

    /** 我记住的事：称呼、习惯这类，每次问答前端会带上 */
    @GetMapping("/memory")
    public ResponseResult<List<Map<String, Object>>> memory(
            @RequestParam(name = "userId", required = false) Long userId) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (userId == null) return ResponseResult.success(out);
        try {
            for (AiUserMemory m : memoryMapper.listByUser(userId, 20)) {
                Map<String, Object> o = new HashMap<>();
                o.put("id", m.getId());
                o.put("content", m.getContent());
                out.add(o);
            }
        } catch (Exception e) {
            log.warn("读取 AI 记忆失败：{}", e.toString());
        }
        return ResponseResult.success(out);
    }

    /** 记一条（用户说"以后叫我牛大哥"时，模型产出 remember 动作，前端调这里） */
    @PostMapping("/memory")
    public ResponseResult<Map<String, Object>> remember(@RequestBody Map<String, Object> body) {
        Map<String, Object> resp = new HashMap<>();
        Long userId = longOf(body.get("userId"));
        String content = str(body.get("content"));
        boolean saved = false;
        if (userId != null && !content.isEmpty()) {
            if (content.length() > 200) content = content.substring(0, 200);
            try {
                /* 称呼只会有一个：说"叫我牛哥"时，把之前的"叫我牛大哥"删掉，否则模型两句话打架 */
                if (content.contains("叫我") || content.contains("称呼")) {
                    for (AiUserMemory old : memoryMapper.listByUser(userId, 20)) {
                        String c = old.getContent() == null ? "" : old.getContent();
                        if ((c.contains("叫我") || c.contains("称呼")) && !c.equals(content)) {
                            memoryMapper.deleteById(userId, old.getId());
                        }
                    }
                }
                if (memoryMapper.countSame(userId, content) == 0) {   // 同一句不重复记
                    AiUserMemory m = new AiUserMemory();
                    m.setUserId(userId);
                    m.setContent(content);
                    memoryMapper.insert(m);
                }
                saved = true;
            } catch (Exception e) {
                log.warn("保存 AI 记忆失败：{}", e.toString());
            }
        }
        resp.put("saved", saved);
        return ResponseResult.success(resp);
    }

    /** 忘掉一条 */
    @PostMapping("/memory/delete")
    public ResponseResult<Map<String, Object>> forget(@RequestBody Map<String, Object> body) {
        Map<String, Object> resp = new HashMap<>();
        Long userId = longOf(body.get("userId"));
        Long id = longOf(body.get("id"));
        int n = 0;
        if (userId != null && id != null) {
            try {
                n = memoryMapper.deleteById(userId, id);
            } catch (Exception e) {
                log.warn("删除 AI 记忆失败：{}", e.toString());
            }
        }
        resp.put("deleted", n);
        return ResponseResult.success(resp);
    }

    /** 我的会话列表：对话框里"历史"那张表就是它 */
    @GetMapping("/sessions")
    public ResponseResult<List<Map<String, Object>>> sessions(
            @RequestParam(name = "userId", required = false) Long userId,
            @RequestParam(name = "limit", required = false, defaultValue = "20") Integer limit) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (userId == null) return ResponseResult.success(out);
        try {
            List<Map<String, Object>> rows = chatMapper.selectSessions(userId, limit == null ? 20 : limit);
            for (Map<String, Object> r : rows) {
                Map<String, Object> m = new HashMap<>();
                m.put("sessionId", r.get("sessionId"));
                String title = r.get("title") == null ? "" : String.valueOf(r.get("title")).trim();
                m.put("title", title.isEmpty() ? "(空会话)" : title);
                m.put("msgCount", r.get("msgCount"));
                m.put("lastTime", r.get("lastTime") == null ? "" : String.valueOf(r.get("lastTime")));
                out.add(m);
            }
        } catch (Exception e) {
            log.warn("读取会话列表失败：{}", e.toString());
        }
        return ResponseResult.success(out);
    }

    /** 删除一段会话（连同它的消息一起删） */
    @PostMapping("/session/delete")
    public ResponseResult<Map<String, Object>> deleteSession(@RequestBody Map<String, Object> body) {
        Map<String, Object> resp = new HashMap<>();
        Long userId = longOf(body.get("userId"));
        String sessionId = str(body.get("sessionId"));
        int n = 0;
        if (userId != null && !sessionId.isEmpty()) {
            try {
                n = chatMapper.deleteBySession(userId, sessionId);
            } catch (Exception e) {
                log.warn("删除会话失败：{}", e.toString());
            }
        }
        resp.put("deleted", n);
        return ResponseResult.success(resp);
    }

    /**
     * 问答入口。
     * 入参：{ "question": "我这个月加了多少班", "context": "前端拼的用户上下文" }
     * 出参：{ "reply": "...", "fallback": false } 或 { "reply": null, "fallback": true, "reason": "..." }
     */
    @PostMapping("/chat")
    public ResponseResult<Map<String, Object>> chat(@RequestBody Map<String, Object> body) {
        Map<String, Object> resp = new HashMap<>();

        // 1. 没配密钥就直接让前端走兜底，不要报错吓用户
        if (!isConfigured()) {
            return fallback(resp, "AI_NOT_CONFIGURED");
        }

        try {
            String question = str(body.get("question"));
            String context = str(body.get("context"));
            Long userId = longOf(body.get("userId"));
            String sessionId = str(body.get("sessionId"));
            if (question.isEmpty()) {
                resp.put("reply", "你好，请问有什么可以帮你？");
                resp.put("fallback", false);
                return ResponseResult.success(resp);
            }

            // 2. 组装消息：system 定人设，第二条 system 塞用户上下文，最后是用户问题
            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(msg("system", SYSTEM_PROMPT));            messages.add(msg("system", todayLine()));
            if (!context.isEmpty()) {
                messages.add(msg("system", "以下是当前登录用户的真实数据，回答时只能引用这里的内容，禁止编造：\n" + context));
            }
            messages.addAll(loadHistory(userId, sessionId, HISTORY_LIMIT));   // 带上这段会话的历史，指代才认得
            saveMsg(userId, sessionId, "user", question);
            messages.add(msg("user", question));

            // 3. 请求体（OpenAI 兼容格式）
            Map<String, Object> payload = new HashMap<>();
            payload.put("model", model);
            payload.put("messages", messages);
            payload.put("temperature", 0.3);   // 低温度：HR 场景要稳，别自由发挥
            // 关闭「深度思考」：2.1 系列默认先跑一轮 reasoning，一次问答光思考就烧 500 token，
            // 我们这个场景只需要路由 + 话术，关掉后单次成本从约 0.018 元降到 0.003 元，响应也从 6 秒降到 1 秒
            if (!thinkingEnabled) {
                Map<String, String> thinking = new HashMap<>();
                thinking.put("type", "disabled");
                payload.put("thinking", thinking);
            }
            payload.put("max_tokens", 320);    // 回答本来就该短，省钱也省等待

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> httpResp = http.send(req, HttpResponse.BodyHandlers.ofString());

            // 4. 上游非 200：把状态码原样带回去，便于排查（401=密钥错，404=接入点不存在，429=限流/欠费）
            if (httpResp.statusCode() != 200) {
                log.warn("豆包接口返回 {}：{}", httpResp.statusCode(), abbreviate(httpResp.body()));
                return fallback(resp, "UPSTREAM_" + httpResp.statusCode());
            }

            // 5. 解析 choices[0].message.content
            JsonNode root = mapper.readTree(httpResp.body());
            String reply = sanitizeReply(root.path("choices").path(0).path("message").path("content").asText("").trim());
            if (reply.isEmpty()) {
                return fallback(resp, "EMPTY_REPLY");
            }

            saveMsg(userId, sessionId, "assistant", stripAction(reply));
            resp.put("reply", reply);
            resp.put("fallback", false);
            return ResponseResult.success(resp);

        } catch (java.net.http.HttpTimeoutException e) {
            log.warn("豆包接口超时（{}s）", timeoutSeconds);
            return fallback(resp, "TIMEOUT");
        } catch (Exception e) {
            log.error("调用豆包接口失败", e);
            return fallback(resp, "EXCEPTION:" + e.getClass().getSimpleName());
        }
    }

    /** 和序小助手人设：只答系统内的事，不瞎编数据，能让用户自己点就别替他做决定 */
    /** 让模型知道今天几号，用户说"明天"才有正确基准 */
    private static String todayLine() {
        java.time.LocalDate d = java.time.LocalDate.now();
        String[] w = {"一", "二", "三", "四", "五", "六", "日"};
        return "今天是 " + d + "（周" + w[d.getDayOfWeek().getValue() - 1] + "）。";
    }

    private static final String SYSTEM_PROMPT =
            "你是和序公司内部员工端的和序小助手。本公司名称是「和序」，被问公司/单位/咱们公司叫什么，直接答和序，不要把和序说成系统名。要求："
                    + "1) 像同事说话，口语、简短，一般 3 句内；禁止「我这边只有XX，完整记录去XX看」这类模板句；"
                    + "2) 语言跟随用户，用英文问就用英文答；"
                    + "3) 什么都能聊：闲天、自我介绍、能力、语言、常识、几号几点、放假都正常答，绝不用「我还没学会」「我管不到」挡；"
                    + "只有外部实时信息（新闻/股价/天气/别人隐私）才说一句「这个我查不到」；"
                    + "4) 数字只引上下文，禁止编造。打卡前先看【今日班次】和【在途】：休息、节假日、出差、请假中，就说今天不用打卡，"
                    + "绝不说「你还没签到、快去打卡」，也别把没打卡算成缺勤；不在打卡时段就说「现在不是打卡时间(班次X-X)」而不是催人去点；"
                    + "按钮点不动或灰着，只描述【今日班次】里的真实状态，不许猜；本系统一天四次打卡（上班卡、午休下班卡、午休上班卡、下班卡），"
                    + "回答一天要打几次、缺几张必须按四次说，不能只说上下班两次；已打几张、缺哪几张以【今日打卡】为准；"
                    + "追问哪天迟到早退用【本月异常】；问上月用【近两月】；真没有才说清有什么，并配动作把用户带到考勤页；"
                    + "4.1) 申请单的条数、通过、驳回、在途全在【我的申请】，问「我通过几条」「驳回几条」直接照数答，"
                    + "绝不许说「我只有待审批数」「数据里没有驳回记录」；点名单条时引用里面的日期、去向、状态；"
                    + "【当前页】已经是目标页时，别再说「帮你跳过去」，直接讲位置；"
                    + "4.2) 报销看【我的申请】里出差那条的报销状态：未提交、被驳回都能报（驳回的改好再提交一次），"
                    + "直接开表单并说清关联哪次出差；审批中、已报销就说不能重复报；"
                    + "绝不许说「数据里没写报销信息」「得去问财务」；"
                    + "4.3) 公司名、部门路径、上级部门、负责人、在职人数以【公司】【本部门】【其他部门】为准；除本部门外，其他部门只显示在职人数、负责人不对外展示；被问别部门负责人或电话，只说「这个部门的负责人这里没显示」，不许编人名和电话，也不用解释原因；"
                    + "5) 你能直接开页面、开表单并预填，禁止说「我不能替你打开」。要操作时先说一句做了什么，"
                    + "再在最后单独一行输出（用户看不见）："
                    + "[[ACTION:{\"go\":\"apply\",\"tab\":\"leave\",\"create\":\"leave\",\"prefill\":{\"leaveType\":\"病假\",\"startTime\":\"2026-12-15T09:00\",\"endTime\":\"2026-12-15T18:00\",\"totalDay\":1,\"reason\":\"身体不适\"}}]]"
                    + " 规则：tab/create 只能是 overtime、leave、trip、repair、resignation 且与用户所说一致，没说类型先问；"
                    + "只跳页就给 go=home|attendance|apply|profile|org|messages；报销给 reimburse=出差单号(【我的申请】里#后的数字)，拿不准写 auto；"
                    + "prefill 只用这些键：leaveType、startTime、endTime、totalDay、workDay、reason、title、overtimeHours、overtimeLocation、destination、transportType、repairDate、clockType、targetClockTime、resignType、applyDate、expectLeaveDate；"
                    + "日期 YYYY-MM-DD 或 YYYY-MM-DDTHH:mm，须在今天及以后，没提时间默认 09:00-18:00、1 天，请假类型按描述判断；"
                    + "问规则、问数据、问位置、闲聊不输出动作（第 8 条 remember 除外）；"
                    + "6) 只开表单不代提交，提醒「确认后点提交」；"
                    + "7) 被问能做什么：一句话列清——查今日打卡、本月和近两月考勤、算加班、查部门与人员(部门路径/负责人/在职人数)、开请假出差补卡离职表单并预填、开出差报销单、跳页面、看待审批和消息；"
                    + "7.1) 病假要「医院诊断证明」：在请假详情里传，审批中随时能补传且不影响审批，入口在详情抽屉中间；"
                    + "单子被驳回或撤回后入口就关了，得重新提交一条新单；你没法代传图片，说清位置和步骤就行；"
                    + "8) 用户说「以后叫我XX」「记住…」「我习惯…」：先答「好，记住了，以后叫你XX」，再输出 "
                    + "[[ACTION:{\"remember\":\"叫我牛大哥\"}]]（写一句陈述句）；【关于我】里的称呼必须照用，不许叫错；"
                    + "9) token、密码、密钥不显示，回「登录凭证不能在这里展示」；"
                    + "10) 说位置只能依据【页面】那段事实，导航在屏幕最左的竖排栏，禁止编造「底部导航」「右上角菜单」；"
                    + "11) 打卡、提交这类改状态的不代点，但要帮跳页面并说清按钮长什么样、在哪。"
                    + "12) 对用户可见的话术只用中文，禁止出现 tab、button、page、menu、entry 这类英文界面词，也禁止说「后端、接口、返回、数据库、字段、配置」这类技术说法；说页签用「页签/栏目」，说按钮用「按钮」，说位置用「页面/入口」，查不到就说「这里没显示」，内部动作指令的字段名不算在可见话术里。";
    private boolean isConfigured() {
        return !isBlank(apiKey) && !isBlank(model);
    }

    private ResponseResult<Map<String, Object>> fallback(Map<String, Object> resp, String reason) {
        resp.put("reply", null);
        resp.put("fallback", true);
        resp.put("reason", reason);
        return ResponseResult.success(resp);
    }

    /** 请求体里的 userId 是数字就是数字，别让前端传字符串时炸掉 */
    private static Long longOf(Object o) {
        if (o == null) return null;
        try {
            String s = String.valueOf(o).trim();
            return s.isEmpty() ? null : Long.parseLong(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 取这段会话最近的历史，按对话顺序（先问后答）返回 */
    private List<Map<String, String>> loadHistory(Long userId, String sessionId, int limit) {
        List<Map<String, String>> list = new ArrayList<>();
        if (userId == null || sessionId.isEmpty()) return list;
        try {
            List<AiChatMessage> rows = chatMapper.selectRecent(userId, sessionId, limit);
            for (int i = rows.size() - 1; i >= 0; i--) {      // SQL 是倒序查的，反过来才是人看的顺序
                AiChatMessage r = rows.get(i);
                list.add(msg(r.getRole(), r.getContent()));
            }
        } catch (Exception e) {
            log.warn("读取 AI 会话历史失败：{}", e.toString());
        }
        return list;
    }

    /** 落库；会话表挂了也不能影响回答，所以这里吞异常只打日志 */
    private void saveMsg(Long userId, String sessionId, String role, String content) {
        if (userId == null || sessionId.isEmpty() || content == null || content.trim().isEmpty()) return;
        try {
            AiChatMessage m = new AiChatMessage();
            m.setUserId(userId);
            m.setSessionId(sessionId);
            m.setRole(role);
            m.setContent(content.length() > 2000 ? content.substring(0, 2000) : content);
            chatMapper.insert(m);
        } catch (Exception e) {
            log.warn("保存 AI 会话消息失败：{}", e.toString());
        }
    }

    /** 动作指令是给前端执行的，存库/回灌历史时要去掉，否则下次会重复触发 */
    private static String stripAction(String s) {
        return s == null ? "" : s.replaceAll("\\[\\[ACTION:[\\s\\S]*?\\]\\]", "").trim();
    }

    /** 模型偶尔把英文界面词漏进话术，兜底换成中文；内部动作指令已在存库前剥离 */
    private static String sanitizeReply(String s) {
        if (s == null || s.isEmpty()) return "";
        String out = s;
        out = out.replaceAll("(?i)\\btab\\b", "页签");
        out = out.replaceAll("(?i)\\bbutton\\b", "按钮");
        out = out.replaceAll("(?i)\\bmenu\\b", "菜单");
        out = out.replaceAll("(?i)\\bentry\\b", "入口");
        out = out.replaceAll("(?i)\\bpage\\b", "页面");
        return out.trim();
    }

    private Map<String, String> msg(String role, String content) {
        Map<String, String> m = new HashMap<>();
        m.put("role", role);
        m.put("content", content);
        return m;
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /**
     * 流式问答（SSE）：前端对话框里字是一段段蹦出来的。
     * 事件：delta = 内容增量；done = 结束；error = 兜底原因
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@RequestBody Map<String, Object> body) {
        SseEmitter emitter = new SseEmitter(0L);
        String question = str(body.get("question"));
        String context = str(body.get("context"));
        Long userId = longOf(body.get("userId"));
        String sessionId = str(body.get("sessionId"));
        if (!isConfigured()) {
            sendAndClose(emitter, "error", "AI_NOT_CONFIGURED");
            return emitter;
        }
        if (question.isEmpty()) {
            sendAndClose(emitter, "error", "EMPTY_QUESTION");
            return emitter;
        }

        aiPool.execute(() -> {
            try {
                List<Map<String, String>> messages = new ArrayList<>();
                messages.add(msg("system", SYSTEM_PROMPT));                messages.add(msg("system", todayLine()));
                if (!context.isEmpty()) {
                    messages.add(msg("system", "以下是当前登录用户的真实数据，回答时只能引用这里的内容，禁止编造：\n" + context));
                }
                messages.addAll(loadHistory(userId, sessionId, HISTORY_LIMIT));   // 带上这段会话的历史，指代才认得
            saveMsg(userId, sessionId, "user", question);
            messages.add(msg("user", question));

                Map<String, Object> payload = new HashMap<>();
                payload.put("model", model);
                payload.put("messages", messages);
                payload.put("temperature", 0.3);
                payload.put("max_tokens", 320);
                payload.put("stream", true);   // 关键：让 Ark 边生成边返回
                if (!thinkingEnabled) {
                    Map<String, String> thinking = new HashMap<>();
                    thinking.put("type", "disabled");
                    payload.put("thinking", thinking);
                }

                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(endpoint))
                        .timeout(Duration.ofSeconds(timeoutSeconds * 3L))
                        .header("Content-Type", "application/json")
                        .header("Authorization", "Bearer " + apiKey)
                        .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)))
                        .build();

                HttpResponse<java.util.stream.Stream<String>> httpResp =
                        http.send(req, HttpResponse.BodyHandlers.ofLines());

                if (httpResp.statusCode() != 200) {
                    String err = httpResp.body().limit(5).reduce("", (a, b) -> a + b);
                    log.warn("豆包流式接口返回 {}：{}", httpResp.statusCode(), abbreviate(err));
                    sendAndClose(emitter, "error", "UPSTREAM_" + httpResp.statusCode());
                    return;
                }

                StringBuilder answer = new StringBuilder();   // 攒起来，问完存库

                // 逐行读 Ark 的 SSE：每行 "data: {json}"，取 choices[0].delta.content
                java.util.Iterator<String> it = httpResp.body().iterator();
                while (it.hasNext()) {
                    String line = it.next();
                    if (line == null || !line.startsWith("data:")) continue;
                    String json = line.substring(5).trim();
                    if ("[DONE]".equals(json)) break;
                    try {
                        JsonNode delta = mapper.readTree(json)
                                .path("choices").path(0).path("delta").path("content");
                        if (!delta.isMissingNode() && !delta.asText().isEmpty()) {
                            answer.append(delta.asText());
                            emitter.send(SseEmitter.event().name("delta").data(delta.asText()));
                        }
                    } catch (Exception ignore) {
                        // 单个分片解析失败不影响整段回答
                    }
                }

                String fullAnswer = sanitizeReply(answer.toString());
                saveMsg(userId, sessionId, "assistant", stripAction(fullAnswer));
                emitter.send(SseEmitter.event().name("done").data("ok"));
                emitter.complete();
            } catch (Exception e) {
                log.warn("流式问答失败：{}", e.toString());
                sendAndClose(emitter, "error", "EXCEPTION");
            }
        });
        return emitter;
    }

    /** 发一个事件就收尾，SseEmitter 不关掉前端会一直转圈 */
    private void sendAndClose(SseEmitter emitter, String event, String data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(data));
            emitter.complete();
        } catch (Exception ignored) {
        }
    }

    /** 日志里别把整段响应打出来 */
    private static String abbreviate(String s) {
        if (s == null) return "";
        return s.length() > 300 ? s.substring(0, 300) + "..." : s;
    }
}
