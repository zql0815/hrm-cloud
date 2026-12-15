# 豆包（火山方舟 Ark）接入说明

给 hrm-client 员工端接 AI 助手，全部改动都在员工端，admin 端不受影响。

---

## 一、控制台要做的三件事

1. 进火山方舟控制台 → 在线推理 → 找到 `Doubao-Seed-2.0-pro` 那一行
2. 点右边的 `>` 箭头展开 → **接入方式选 `API`（不是 Agent）** → 填接入点名称（比如 `hrm-chat`）→ 点「立即接入 / 创建接入点」
3. 复制两个值：
   - **接入点 ID**：`ep-` 开头的一串
   - **API Key**：左侧「API Key 管理」里创建，一串 uuid

> 注意：`model` 字段填的是 **ep-xxx**，不是 `doubao-seed-2.0-pro` 这种模型名。填错会报 404 / 400。

---

## 二、配置（二选一）

### 方式 A：IDEA 运行配置（推荐，密钥不进 git）

Run → Edit Configurations → hrm-client → Environment variables 里加：

```
DOUBAO_API_KEY=你的key
DOUBAO_MODEL=ep-xxxxxxxx
```

### 方式 B：PowerShell 里启动

```powershell
$env:DOUBAO_API_KEY="你的key"
$env:DOUBAO_MODEL="ep-xxxxxxxx"
java -jar hrm-client.jar
```

配置项在 `hrm-client/src/main/resources/application.yml` 的 `doubao` 节点：

| 配置 | 说明 | 默认 |
|---|---|---|
| `doubao.api-key` | Ark API Key | 空（空则直接兜底） |
| `doubao.model` | 接入点 ID `ep-xxx` | 空 |
| `doubao.endpoint` | 接口地址 | 北京地域 v3 地址 |
| `doubao.timeout-seconds` | 单次超时 | 20 |

---

## 三、验证

启动 hrm-client 后，浏览器直接打开（不用登录）：

```
http://localhost:8080/ai/health
```

返回 `{"configured":true,"model":"ep-xxxx..."}` 就说明配好了；`configured:false` 说明两个变量有一个没读到。

再到员工端首页搜索框问一句「我这个月加了多少班」，能弹出正常回答就通了。

命令行也可以直连测（确认是代码问题还是密钥问题）：

```powershell
curl http://localhost:8080/ai/chat -Method POST -ContentType "application/json" `
  -Headers @{token="登录后拿到的token"} `
  -Body '{"question":"请假流程怎么走"}'
```

---

## 四、报错对照

| reason | 含义 | 怎么办 |
|---|---|---|
| `AI_NOT_CONFIGURED` | 密钥或接入点没配 | 检查两个环境变量 |
| `UPSTREAM_401` | 密钥无效 | API Key 复制错了或已删 |
| `UPSTREAM_404` | 接入点不存在 | `model` 填成模型名了，改 ep-id |
| `UPSTREAM_429` | 限流 / 欠费 | 控制台看额度 |
| `TIMEOUT` | 超过 20 秒 | 网络问题，或调大 `timeout-seconds` |

---

## 五、代码在哪

| 文件 | 作用 |
|---|---|
| `hrm-client/.../controller/AiController.java` | 调 Ark 接口，处理超时/异常，统一返回 `{reply, fallback, reason}` |
| `hrm-client/.../filter/AuthenFilter.java` | `/ai/health` 放行（免登录自检），`/ai/chat` 仍需登录 |
| `static/js/api.js` | `API.aiChat()` / `API.aiHealth()`，自动带 token |
| `static/js/app.js` | 首页搜索框 `askRunText()` → 先本地关键词匹配，识别不了才问豆包 |

设计原则：**AI 挂了不能影响打卡、申请这些主流程**。所以所有异常都返回 `fallback:true`，前端自动退回本地关键词兜底，用户看到的是"没太听懂，试试：打卡、加班…"，不会看到报错。

---

## 六、省 token 的两个习惯

- `max_tokens=400`、`temperature=0.3` 已经压得很低，回答短、稳，适合 HR 场景
- 上下文只传当前用户的关键字段（姓名/部门/今日打卡/本月加班/待审批数），不要把整个列表塞进去

---

## 四、会话记忆（多轮对话）

没有会话表时，AI 只看得到当前这一句，所以"打开"这种指代它接不上，只能反问"你想打开哪个"。

### 表结构
脚本：`docs/ai_chat_message.sql`

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT | 主键 |
| user_id | BIGINT | 用户 id，会话按用户隔离 |
| session_id | VARCHAR(64) | 会话标识，前端生成；点"新对话"就换一个 |
| role | VARCHAR(16) | `user` 员工问 / `assistant` 助手答 |
| content | TEXT | 消息正文，**已剥离 `[[ACTION:...]]` 动作指令** |
| create_time | DATETIME | 创建时间 |

索引 `idx_user_session (user_id, session_id, id)` 覆盖历史查询。

### 接口
| 接口 | 说明 |
|---|---|
| `POST /ai/chat` | 非流式问答，入参多带 `userId`、`sessionId` |
| `POST /ai/chat/stream` | 流式问答（SSE），同上 |
| `GET /ai/history?userId=&sessionId=` | 拉取这段会话的历史，前端打开对话框时恢复 |

### 行为
1. 每次提问：先 `selectRecent` 取最近 **10 条**历史塞进 messages → 调模型 → 用户消息和助手回答各写一条。
2. 写入长度上限 2000 字，动作指令剥掉后再入库，避免回灌历史时重复触发。
3. 会话表任何异常都只打日志，不影响回答（AI 只是增强）。
4. 前端 `sessionId` 存在 `sessionStorage.hrm_ai_session`，刷新页面同一标签页沿用；点「新对话」换新 id，旧对话仍留在表里。

### 代码位置
| 内容 | 路径 |
|---|---|
| 建表脚本 | `docs/ai_chat_message.sql` |
| 实体 | `hrm-common/.../entity/AiChatMessage.java` |
| Mapper 接口 | `hrm-common/.../mapper/AiChatMessageMapper.java` |
| Mapper XML | `hrm-common/src/main/resources/mappers/AiChatMessageMapper.xml` |
| 会话读写逻辑 | `hrm-client/.../controller/AiController.java`（`loadHistory` / `saveMsg` / `stripAction`） |
| 前端会话标识 | `static/js/api.js`（`aiSessionId` / `aiHistory`） |
| 前端恢复历史 | `static/js/app.js`（`loadAiHistory` / `clearAi`） |

## 五、历史会话

| 接口 | 说明 |
| --- | --- |
| `GET /ai/sessions?userId=&limit=` | 我的会话列表，每段一行：`sessionId`、标题（首条提问）、消息数、最后时间 |
| `GET /ai/history?userId=&sessionId=` | 取某段会话的消息 |
| `POST /ai/session/delete` | 删一段会话（body: userId、sessionId） |

对话框头部「历史」按钮打开列表：点一行就切到那段对话，继续问会接上它的上下文；右侧 × 删除。
`sessionId` 存在 `sessionStorage.hrm_ai_session`，「新对话」等于换一个 id，旧会话仍留在 `ai_chat_message` 里随时可回看。
## 六、长期记忆（称呼、习惯）

| 接口 | 说明 |
| --- | --- |
| `GET /ai/memory?userId=` | 我记住的事 |
| `POST /ai/memory` | 记一条（body: userId、content），同样的话不重复记；新的「叫我 X」会顶掉旧的称呼 |
| `POST /ai/memory/delete` | 忘掉一条（body: userId、id） |

表 `ai_user_memory`（脚本 `docs/ai_user_memory.sql`）。用法：对话里说「以后叫我牛大哥」，模型先回「好，记住了」，
再吐 `[[ACTION:{"remember":"叫我牛大哥"}]]`，前端落库；之后每次问答上下文都会带 `【关于我】叫我牛大哥`，回答必须按它称呼。