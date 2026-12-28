/* =====================================================================
   和序 Hrmony · 员工门户应用脚本
   技术栈：Vue 3（全局构建）+ axios + 原生 CSS
   数据来源：hrm-client 现有接口（见 js/api.js）
   边界：只读「我」的数据 —— 不含全员名册、公司编制、他人申请
   ===================================================================== */
(function () {
    'use strict';

    var API = window.API;

    /* ---------------- 小工具 ---------------- */
    function pad(n) { return n < 10 ? '0' + n : '' + n; }
    function ymd(d) { return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()); }
    function ymdHm(d) { return ymd(d) + 'T' + pad(d.getHours()) + ':' + pad(d.getMinutes()); }
    function ymdHms(d) { return ymdHm(d) + ':' + pad(d.getSeconds()); }
    function hm(d) { return pad(d.getHours()) + ':' + pad(d.getMinutes()); }
    function md(d) { return pad(d.getMonth() + 1) + '-' + pad(d.getDate()); }
    // 把 "HH:mm:ss" 转成当天从 0 点起的分钟数
    function hmToMin(v) {
        if (v === null || v === undefined || v === '') return null;
        var parts = String(v).trim().split(':');
        var h = parseInt(parts[0], 10);
        var m = parseInt(parts[1], 10) || 0;
        if (isNaN(h)) return null;
        return h * 60 + m;
    }

    /* 打卡时间窗（固定配置）——与后端 deduceClockType 的 CLOCK_WINDOWS 保持一致，要改时间两边一起改 */
    var CLOCK_WINDOWS = [
        { key: 'IN1', label: '上午上班', start: '08:50', end: '09:30' },
        { key: 'OUT1', label: '午休下班', start: '12:00', end: '12:30' },
        { key: 'IN2', label: '午休返岗', start: '13:50', end: '14:30' },
        { key: 'OUT2', label: '下午下班', start: '18:00', end: '18:30' }
    ];
    /* 四段卡在文案里的短名（“还差一张下班卡”这种句式比“还差一张下班打卡”顺） */
    var SLOT_SHORT = { IN1: '上班卡', OUT1: '午休下班卡', IN2: '午休上班卡', OUT2: '下班卡' };
    var SLOT_ORDER = ['IN1', 'OUT1', 'IN2', 'OUT2'];

    /* 把一条打卡记录归到四段中的哪一段。
       切分点跟着排班走：IN 以排班午休开始为界（上午/返岗），OUT 以「午休结束~下班」的中点为界。
       标准朝九晚六是 12:00 / 15:45，晚班 14-22 是 18:00 / 20:15，不再写死 12:30 / 16:00 */
    function slotKeyOf(clockType, minutes, schedule) {
        if (minutes === null || minutes === undefined || isNaN(minutes)) return '';
        var s = schedule || {};
        var lunchStartMin = hmToMin(s.lunchStart);
        var lunchEndMin = hmToMin(s.lunchEnd);
        var endMin = hmToMin(s.endTime);
        if (lunchStartMin === null) lunchStartMin = 12 * 60;
        if (lunchEndMin === null) lunchEndMin = 13 * 60 + 30;
        if (endMin === null) endMin = 18 * 60;
        if (endMin < lunchEndMin) endMin = lunchEndMin;
        if (String(clockType).toUpperCase() === 'IN') {
            return minutes < lunchStartMin ? 'IN1' : 'IN2';
        }
        var outSplit = Math.round((lunchEndMin + endMin) / 2);
        return minutes < outSplit ? 'OUT1' : 'OUT2';
    }

    /* 单次请假天数上限，与后端 MAX_LEAVE_DAYS 保持一致 */
    var MAX_LEAVE_DAYS = 30;
    /* 单次出差天数上限，与后端 MAX_TRIP_DAYS 保持一致 */
    var MAX_TRIP_DAYS = 60;

    function toDate(v) {
        if (!v) return null;
        if (v instanceof Date) return isNaN(v.getTime()) ? null : v;
        if (typeof v === 'number') return new Date(v);
        var s = String(v).trim().replace(' ', 'T');
        var d = new Date(s);
        return isNaN(d.getTime()) ? null : d;
    }
    function fmtDT(v) {
        var d = toDate(v);
        return d ? (md(d) + ' ' + hm(d)) : '—';
    }
    function fmtDay(v) {
        var d = toDate(v);
        return d ? (d.getFullYear() + '-' + md(d)) : '—';
    }
    function num(v) {
        var n = parseFloat(v);
        return isNaN(n) ? 0 : n;
    }

    /* ---------------- 状态映射 ----------------
       后端只明确使用 approved，其余值做容错                */
    function statusOf(raw) {
        if (raw === null || raw === undefined || raw === '') {
            return { text: '待审批', tone: 'amber', code: 'pending' };
        }
        var s = String(raw).trim().toLowerCase();
        if (s === 'approved' || s === 'pass' || s === 'passed' || s === '通过' || s === '已通过') {
            return { text: '已通过', tone: 'green', code: 'pass' };
        }
        if (s === 'rejected' || s === 'reject' || s === '驳回' || s === '已驳回') {
            return { text: '已驳回', tone: 'red', code: 'reject' };
        }
        if (s === 'cancelled' || s === 'canceled' || s === '撤回' || s === '已撤回') {
            return { text: '已撤回', tone: 'gray', code: 'cancel' };
        }
        if (s === 'pending' || s === 'auditing' || s === '审批中' || s === '待审批') {
            return { text: '待审批', tone: 'amber', code: 'pending' };
        }
        return { text: String(raw), tone: 'gray', code: 'other' };
    }

    /* ===================================================================== */
    var app = Vue.createApp({
        data: function () {
            return {
                page: 'home',
                userId: null,

                /* 关于我们 */
                aboutCaps: [
                    { t: '组织档案', d: '部门架构、岗位与员工档案统一维护', icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="5" r="2"/><circle cx="5" cy="19" r="2"/><circle cx="19" cy="19" r="2"/><path d="M12 7v4M12 11H7v6M12 11h5v6"/></svg>' },
                    { t: '人事申请', d: '加班、出差、请假、补卡、转正、离职、报销七类申请', icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="5" y="3" width="14" height="18" rx="2"/><path d="M9 8h6M9 12h6M9 16h4"/></svg>' },
                    { t: '审批流转', d: '多级审批模板与节点，待办跟进、结果留痕', icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="6" cy="12" r="2.5"/><circle cx="18" cy="12" r="2.5"/><path d="M8.5 12h7"/></svg>' },
                    { t: '考勤排班', d: '一天四次打卡、排班日历与出勤统计', icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>' },
                    { t: '消息通知', d: '待办提醒与审批结果实时推送，不遗漏', icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 8-3 8h18s-3-1-3-8"/><path d="M10 21a2 2 0 0 0 4 0"/></svg>' },
                    { t: '操作日志', d: '关键操作切面留痕，全程可追溯', icon: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M8 6h13M8 12h13M8 18h13"/><path d="M3 6h.01M3 12h.01M3 18h.01"/></svg>' }
                ],
                aboutMembers: [
                    { name: '薛康', role: '架构设计与全局统筹', tag: 'Java 全栈', desc: '搭整体框架，定模块划分和分工安排，把控整体进度与方向。', avatar: '/img/member-01.jpg' },
                    { name: '陈百年', role: '消息通知与实时推送', tag: 'Java 全栈', desc: '负责待办提醒和审批结果的实时推送，重要消息不遗漏。', avatar: '/img/member-02.jpg?v=2' },
                    { name: '吴君豪', role: '组织档案与后台管理', tag: 'Java 全栈', desc: '维护部门、岗位和员工档案，支撑后台管理各项功能。', avatar: '/img/member-03.jpg' },
                    { name: '曾庆林', role: '人事申请与审批流转', tag: 'Java 全栈', desc: '实现各类申请表单和多级审批流程，跟进待办与结果留痕。', avatar: '/img/member-04.jpg' },
                    { name: '李浩贤', role: '考勤打卡与排班日历', tag: 'Java 全栈', desc: '负责打卡、排班日历和出勤统计相关功能的实现与配合。', avatar: '/img/member-05.jpg' }
                ],
                aboutStack: ['Spring Boot 3', 'MyBatis', 'MySQL 8', 'Vue 3', 'Element Plus', 'JWT', 'SSE 推送', 'AOP 日志', 'Knife4j', 'Maven 多模块'],
                aboutEnv: [
                    { k: '运行环境', v: 'JDK 17 / Maven 3.9' },
                    { k: '模块划分', v: 'common / client / admin' },
                    { k: '数据存储', v: 'MySQL 8' },
                    { k: '登录鉴权', v: 'JWT 令牌' }
                ],

                /* 右下角桌宠：拖过的位置、眼睛跟随、气泡 */
                aiFabPos: null,
                aiGhost: null,
                aiFabDrag: false,
                aiTipOn: false,
                aiTipFlip: false,
                /* 右下角 和序小助手是否显示：默认关掉，界面上不放入口；要用时把 false 改成 true 即恢复 */
                aiVisible: true,
                me: {},

                depts: [], posts: [], deptStat: {},
                overtime: [], trip: [], leave: [], repair: [],

                todayAtt: null,
                schedule: null,
                /* 补卡选中的那一天自己的排班，四段补卡时间按它来，不用今天的班次套历史日期 */
                repairSchedule: null,
                todayLogs: [],
                clockBusy: false,
                monthDays: [],
                monthSummary: {},
                histAtt: [],          /* 近两个月打卡汇总，AI 用来回答"上个月打了几次卡" */
                histLoaded: false,
                aiCalRecords: [],     /* 当前月 + 下个月的工作日历，专门给 AI 算放假（跨月也不瞎猜） */
                aiCalLoaded: false,
                attOpen: false,

                calMonth: (function () {
                    var d = new Date();
                    return d.getFullYear() + '-' + pad(d.getMonth() + 1);
                })(),
                calRecords: [],
                calLoading: false,
                calShifts: {},

                nowTick: Date.now(),

                /* 某一小段钉的那句提示被"稍后"折叠掉了：记下日期+段位，换段或跨天自动失效 */
                clockSnooze: (function () {
                    try { return JSON.parse(localStorage.getItem('hrm_clock_snooze') || 'null'); } catch (e) { return null; }
                })(),

                askText: '', askOpen: false, askLoading: false,

                /* AI 对话框：aiMsgs = [{role:'user'|'ai', text, streaming}] */
                aiOpen: false,
                aiMsgs: [],
                aiInput: '',
                aiBusy: false,
                aiLoaded: false,          // 历史是否已经从库里拉过
                aiSamples: ['我这个月加了多少班', '请假要谁审批', '补卡怎么申请', '上班打卡在哪'],
                aiSessOpen: false,   /* 是否展示历史会话列表 */
                aiSessions: [],      /* 我的会话列表 */
                aiCur: '',           /* 当前正在聊的 sessionId */
                aiMem: [],           /* 长期记住的事，如"叫我牛大哥" */
                aiPos: null,         /* 拖过之后的位置 {x, y}；null = 默认贴右下角 */

                drawer: null,
            certDragOver: false,
                form: {},
                _suppressedRejectIds: JSON.parse((localStorage.getItem('hrm_suppressed_reject_ids') || '[]')),
                submitting: false,

                toasts: [],
                toastSeq: 0,

                applyTab: 'overtime',
                resignation: [],
                regular: [],

                expanded: {},
                activeDept: null,

                /* 待我处理卡片：当前轮播到第几条 */
                pendingIdx: 0,

                /* 入场：introReady=开始播放，introLeaving=遮罩淡出 */
                introReady: false,
                introLeaving: false,
                introIng: true,

                messages: [],
                msgDrawer: false,
                msgTab: 'all',
            /* 二次确认弹层：{title, text, okText, resolve} */
            confirmBox: null,
                msgEventSource: null,
                /* 公告弹窗：noticeQueue 排队，noticePopup 是当前正在展示的那条 */
                noticePopup: null,
                noticeQueue: [],
                noticeCache: {},
                /* 本轮已弹过的公告 id，避免轮询/SSE 重复弹 */
                noticeSeen: {},
                /* 本轮已关闭（我知道了 / 关掉）的公告，列表刷新时不再弹第二次。
                   按当前账号隔离存 sessionStorage，换号不串；boot 里按 userId 加载。 */
                noticeHandled: {},
                noticeDismissed: 0
            };
        },

        computed: {
            /* 桌宠拖到哪就停哪；没拖过就贴右下角 */
            aiFabStyle: function () {
                var p = this.aiFabPos;
                if (!p) return null;
                return { left: p.x + 'px', top: p.y + 'px', right: 'auto', bottom: 'auto' };
            },
            /* 眼珠朝鼠标偏（viewBox 单位） */
            aiGhostStyle: function () {
                var g = this.aiGhost || { x: 0, y: 0 };
                return { transform: 'translate(' + g.x + 'px,' + g.y + 'px)' };
            },
            initials: function () {
                var n = (this.me.realName || this.me.username || '').trim();
                if (!n) return '我';
                if (/[\u4e00-\u9fa5]/.test(n)) return n.charAt(0);
                return n.charAt(0).toUpperCase();
            },
            greeting: function () {
                var h = new Date(this.nowTick).getHours();
                if (h < 6) return '夜深了';
                if (h < 9) return '早上好';
                if (h < 12) return '上午好';
                if (h < 14) return '中午好';
                if (h < 18) return '下午好';
                return '晚上好';
            },
            todayText: function () {
                var d = new Date(this.nowTick);
                var week = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六'];
                return d.getFullYear() + '年' + (d.getMonth() + 1) + '月' + d.getDate() + '日 · ' + week[d.getDay()];
            },
            nowTime: function () { return hm(new Date(this.nowTick)); },
            todayMin: function () {
                var d = new Date(this.nowTick);
                return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + 'T00:00';
            },
            todayMinDate: function () {
                var d = new Date(this.nowTick);
                return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
            },
            // 请假结束时间的最晚可选值：今天 + 30 天，避免选出几千天的离谱申请
            leaveMaxDate: function () {
                var d = new Date(this.nowTick);
                d.setDate(d.getDate() + MAX_LEAVE_DAYS);
                return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + 'T18:00';
            },
            // 出差结束时间的最晚可选值：今天 + 60 天
            tripMaxDate: function () {
                var d = new Date(this.nowTick);
                d.setDate(d.getDate() + MAX_TRIP_DAYS);
                return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + 'T18:00';
            },
            currentClock: function () {
                var d = new Date(this.nowTick);
                return hm(d) + ':' + pad(d.getSeconds());
            },

            // 当前时间落在哪个打卡槽位：IN1=上班 / OUT1=午休下班 / IN2=午休返岗 / OUT2=下班 / closed=非打卡时段
            currentSlot: function () {
                if (!this.schedule) return 'closed';
                var now = new Date(this.nowTick);
                var nowMin = now.getHours() * 60 + now.getMinutes();
                var i, w, s, e;
                var windows = this.slotWindows();
                for (i = 0; i < windows.length; i++) {
                    w = windows[i];
                    s = hmToMin(w.start);
                    e = hmToMin(w.end);
                    if (nowMin >= s && nowMin <= e) return w.key;
                }
                return 'closed';
            },
            // 当前槽位对应的打卡类型：IN / OUT / closed
            currentWindow: function () {
                var s = this.currentSlot;
                if (s === 'IN1' || s === 'IN2') return 'IN';
                if (s === 'OUT1' || s === 'OUT2') return 'OUT';
                return 'closed';
            },
            // 当前窗口对应的槽位是否已打满
            slotDone: function () {
                switch (this.currentSlot) {
                    case 'IN1': return this.clockInCount >= 1;
                    case 'OUT1': return this.clockOutCount >= 1;
                    case 'IN2': return this.clockInCount >= 2;
                    case 'OUT2': return this.clockOutCount >= 2;
                    default: return false;
                }
            },

            /* ---------- 今日打卡 ---------- */
            clockInCount: function () {
                return this.todayLogs.filter(function (l) { return l.clockType === 'IN'; }).length;
            },
            clockOutCount: function () {
                return this.todayLogs.filter(function (l) { return l.clockType === 'OUT'; }).length;
            },
            // 两次上班卡 + 两次下班卡都打满，才算今日四次打卡完成
            clockAllDone: function () {
                return this.clockInCount >= 2 && this.clockOutCount >= 2;
            },
            hasClockedIn: function () {
                return this.todayLogs.some(function (l) { return l.clockType === 'IN'; });
            },
            hasClockedOut: function () {
                return this.todayLogs.some(function (l) { return l.clockType === 'OUT'; });
            },
            lastClockTime: function () {
                if (!this.todayLogs.length) return '';
                return this.todayLogs[this.todayLogs.length - 1].time;
            },
            todayWorkHours: function () {
                if (this.todayAtt && this.todayAtt.workHours !== null && this.todayAtt.workHours !== undefined) {
                    return num(this.todayAtt.workHours).toFixed(1);
                }
                var ins = this.todayLogs.filter(function (l) { return l.clockType === 'IN'; });
                var outs = this.todayLogs.filter(function (l) { return l.clockType === 'OUT'; });
                if (!ins.length) return '0.0';
                var start = ins[0].raw;
                var end = outs.length ? outs[outs.length - 1].raw : new Date(this.nowTick);
                var h = (end - start) / 3600000;
                return (h > 0 ? h : 0).toFixed(1);
            },

            workSpan: function () {
                if (!this.todayLogs.length) return null;
                var ins = this.todayLogs.filter(function (l) { return l.clockType === 'IN'; });
                var outs = this.todayLogs.filter(function (l) { return l.clockType === 'OUT'; });
                if (!ins.length) return null;
                var start = ins[0].raw;
                if (outs.length) {
                    var end = outs[outs.length - 1].raw;
                    var r = this.spanOf(start, end);
                    r.label = hm(start) + '–' + hm(end);
                    return r;
                }
                var r2 = this.spanOf(start, new Date(this.nowTick));
                r2.label = hm(start) + ' 至今';
                return r2;
            },

            otSpan: function () {
                var today = ymd(new Date());
                var ot = this.overtime.filter(function (o) {
                    var sd = toDate(o.startTime);
                    return sd && ymd(sd) === today;
                })[0];
                if (!ot) return null;
                return this.spanOf(toDate(ot.startTime), toDate(ot.endTime));
            },

            nowPercent: function () {
                var d = new Date(this.nowTick);
                var h = d.getHours() + d.getMinutes() / 60;
                return this.clampPercent((h - 8) / 14 * 100);
            },

            scheduleTitle: function () {
                if (this.todayExcused) return this.todayExcuseText;
                if (this.todayOff) return this.todayOffText;
                var doneN = this.clockDoneCount;
                if (doneN >= 4) return '今日 4 次卡已完成';
                var missed = this.missedSlots;
                if (missed.length === 1) return '缺一张' + missed[0].label;
                if (missed.length > 1) return '缺 ' + missed.length + ' 张卡';
                if (!doneN) {
                    var n0 = this.nextOpenSlot;
                    return n0 ? ('下一张：' + n0.label) : '今天还没打卡';
                }
                var next = this.nextOpenSlot;
                return next ? ('已打 ' + doneN + '/4，下一张' + next.label) : ('已打 ' + doneN + '/4 次');
            },
            scheduleSub: function () {
                if (this.todayExcused) return '出差 / 请假期间无需打卡';
                if (this.todayOff) return this.todayOffText + '，无需打卡';
                var missed = this.missedSlots;
                if (missed.length === 1) {
                    return missed[0].startText + '–' + missed[0].endText + ' 已过点，需补卡';
                }
                if (missed.length > 1) {
                    return '还缺' + this.missedLabels + '，已过点需补卡';
                }
                if (!this.todayLogs.length) {
                    var n0 = this.nextOpenSlot;
                    return n0 ? ('下一张 ' + n0.label + ' 在 ' + n0.startText + '–' + n0.endText + ' 打') : '点右侧「考勤详情」去打卡';
                }
                var first = this.todayLogs[0];
                var last = this.todayLogs[this.todayLogs.length - 1];
                return '首次 ' + first.time + ' · 最近 ' + last.time + ' · 共 ' + this.todayLogs.length + ' 次';
            },

            /* ---------- 月份统计 ---------- */
            monthLabel: function () {
                var d = new Date(this.nowTick);
                return d.getFullYear() + ' 年 ' + (d.getMonth() + 1) + ' 月';
            },

            /* ---------- 工作日历（只读） ---------- */
            calLabel: function () {
                if (!this.calMonth) return '';
                var p = this.calMonth.split('-');
                return p[0] + ' 年 ' + Number(p[1]) + ' 月';
            },
            calSummary: function () {
                var s = { work: 0, rest: 0, holiday: 0, adjust: 0 };
                this.calCells.forEach(function (c) {
                    if (c.out) return;
                    if (c.type === 1) s.work++;
                    else if (c.type === 0) s.rest++;
                    else if (c.type === 2) s.holiday++;
                    else if (c.type === 3) s.adjust++;
                });
                return s;
            },
            attendDays: function () {
                return this.monthDays.filter(function (d) { return d.workHours > 0; }).length;
            },
            shouldDays: function () {
                /* 当月 1 号到今天应出勤的工作日：按工作日历算，节假日不算、调休算；
                   日历没配到的日期退回周一到周五 */
                var now = new Date(this.nowTick);
                var y = now.getFullYear(), m = now.getMonth() + 1;
                var lastDay = now.getDate();
                var map = this.calMap;
                var count = 0;
                for (var day = 1; day <= lastDay; day++) {
                    var rec = map[y + '-' + pad(m) + '-' + pad(day)];
                    var type;
                    if (rec && rec.type !== undefined && rec.type !== null) {
                        type = Number(rec.type);
                    } else {
                        var w = new Date(y, m - 1, day).getDay();
                        type = (w === 0 || w === 6) ? 0 : 1;
                    }
                    if (type === 1 || type === 3) count++;
                }
                return count;
            },
            attendPill: function () {
                if (this.attendDays === 0) return '暂无记录';
                var ratio = this.shouldDays ? this.attendDays / this.shouldDays : 0;
                if (ratio >= 0.95) return '全勤';
                if (ratio >= 0.8) return '正常';
                return '有缺勤';
            },
            lateCount: function () {
                return this.monthDays.filter(function (d) { return d.lateMin > 0; }).length;
            },
            earlyCount: function () {
                return this.monthDays.filter(function (d) { return d.earlyMin > 0; }).length;
            },
            avgHours: function () {
                /* 总工时 ÷ 当月 1 号到今天的工作日天数（按工作日历，节假日不算、调休算） */
                var days = this.shouldDays;
                if (!days) return '0.0';
                var s = this.monthDays.reduce(function (x, d) { return x + (d.workHours || 0); }, 0);
                return (s / days).toFixed(1);
            },
            weekHead: function () {
                return ['一', '二', '三', '四', '五', '六', '日'];
            },
            /* 拖过就用绝对定位，没拖过还贴着右下角 */
            aiPanelStyle: function () {
                if (!this.aiPos) return {};
                return { left: this.aiPos.x + 'px', top: this.aiPos.y + 'px', right: 'auto', bottom: 'auto' };
            },
            calMap: function () {
                var map = {};
                (this.calRecords || []).forEach(function (r) {
                    if (!r || !r.calendarDate) return;
                    map[String(r.calendarDate).slice(0, 10)] = r;
                });
                return map;
            },
            calTitle: function () {
                var p = String(this.calMonth || '').split('-');
                if (p.length < 2) return '';
                return p[0] + ' 年 ' + parseInt(p[1], 10) + ' 月';
            },
            calCells: function () {
                var p = String(this.calMonth || '').split('-');
                var y = parseInt(p[0], 10), m = parseInt(p[1], 10);
                if (!y || !m) return [];
                var lead = (new Date(y, m - 1, 1).getDay() + 6) % 7;
                var total = new Date(y, m, 0).getDate();
                var now = new Date(this.nowTick);
                var todayStr = ymd(now);
                var map = this.calMap;
                var shifts = this.calShifts || {};
                var att = {};
                if (this.calMonth === todayStr.slice(0, 7)) {
                    this.monthDays.forEach(function (d) { if (d.day) att[d.day] = d; });
                }
                var cells = [];
                var i, day;
                /* 首行前面补上个月的日期，末尾补下个月的，保证每一行都是满的 */
                var prevTotal = new Date(y, m - 1, 0).getDate();
                for (i = 0; i < lead; i++) {
                    cells.push({
                        day: prevTotal - lead + 1 + i, cls: '', out: true,
                        label: '', tip: '', shift: '', shiftName: '', weekLabel: '',
                        badText: '', tripTag: '', okText: '', today: false
                    });
                }
                for (day = 1; day <= total; day++) {
                    var key = y + '-' + pad(m) + '-' + pad(day);
                    var rec = map[key];
                    var w = new Date(y, m - 1, day).getDay();
                    var type = rec ? rec.type : ((w === 0 || w === 6) ? 0 : 1);
                    var remark = rec && rec.remark ? rec.remark : '';
                    var cls, label, tip;
                    if (type === 2) {
                        cls = 'cal-holiday'; label = remark || '节假日';
                        tip = '法定节假日' + (remark ? ' · ' + remark : '');
                    } else if (type === 3) {
                        cls = 'cal-adjust'; label = '调休上班';
                        tip = '调休上班' + (remark ? ' · ' + remark : '');
                    } else if (type === 0) {
                        /* 公司活动（冬游/年会/团建等）单独用开心的活动色，其余按普通休息 */
                        var actHit = remark && /(冬游|秋游|春游|旅游|出游|团建|年会|晚会|聚餐|拓展|嘉年华|运动会|庆典)/.test(remark);
                        if (actHit) {
                            cls = 'cal-event'; label = remark;
                            tip = '公司活动 · ' + remark;
                        } else {
                            cls = 'cal-rest'; label = remark || '休';
                            tip = '休息' + (remark ? ' · ' + remark : '');
                        }
                    } else {
                        cls = 'cal-work'; label = '';
                        tip = '工作日' + (remark ? ' · ' + remark : '');
                    }
                    var a = att[day];
                    if (a && a.workHours > 0) tip += ' · ' + a.workHours.toFixed(1) + 'h';
                    /* 以后端考勤状态为准：请假/迟到/早退/缺卡 都算异常（淡粉）；出差不算异常 */
                    var rawStatus = a ? (a.backStatus || '') : '';
                    var isTrip = rawStatus === '出差';
                    var badText = '';
                    var tripTag = '';
                    if (rawStatus === '请假') {
                        badText = '请假';
                        tip += ' · 请假' + (a.remark ? '（' + a.remark + '）' : '');
                    } else if (isTrip) {
                        tripTag = '出差';
                        tip += ' · 出差' + (a.remark ? '（' + a.remark + '）' : '');
                    } else if (key > todayStr) {
                        /* 未来日期还没到打卡时间，不展示迟到/早退/缺卡等结果；请假、出差已在上方单独处理 */
                        badText = '';
                    } else {
                        var badParts = [];
                        if (a && a.lateMin > 0) {
                            badParts.push('迟到 ' + a.lateMin + ' 分');
                            tip += ' · 迟到' + a.lateMin + '分';
                        }
                        if (a && a.earlyMin > 0) {
                            badParts.push('早退 ' + a.earlyMin + ' 分');
                            tip += ' · 早退' + a.earlyMin + '分';
                        }
                        if (rawStatus === '缺卡') {
                            badParts.push('缺卡');
                            tip += ' · 缺卡';
                        }
                        if (!badParts.length && rawStatus === '迟到') badParts.push('迟到');
                        if (!badParts.length && rawStatus === '早退') badParts.push('早退');
                        /* 兜底：后端只把上下班卡全缺判为缺卡，只缺一张（如缺下班卡）可能仍是
                           “正常”，仅在备注提示；历史未重算的日子也可能是 0 工时“正常”。
                           对已经过去的工作日补标缺卡；今天不做零工时推断，避免白天误报。 */
                        if (!badParts.length && key < todayStr) {
                            var rmk = a && a.remark ? String(a.remark) : '';
                            var missText = '';
                            if (/下班未打卡|缺下班卡|缺.*下班/.test(rmk)) missText = '缺下班卡';
                            else if (/上班未打卡|缺上班卡|缺.*上班/.test(rmk)) missText = '缺上班卡';
                            else if (/未打卡|缺卡/.test(rmk)) missText = '缺卡';
                            var zeroHoursNormal = !!a
                                && !(a.workHours > 0)
                                && !(a.lateMin > 0) && !(a.earlyMin > 0)
                                && (rawStatus === '正常' || rawStatus === '');
                            if (!missText && zeroHoursNormal) missText = '缺卡';
                            if (missText) {
                                badParts.push(missText);
                                tip += ' · ' + missText;
                            }
                        }
                        if (badParts.length) badText = badParts.join(' ');
                    }
                    /* 正常出勤：有工时、无异常、非出差 */
                    var okText = '';
                    if (a && a.workHours > 0 && !badText && !isTrip) {
                        okText = '正常';
                    }
                    /* 休息日、法定节假日不按缺卡/迟到标异常（后端可能留有汇总记录） */
                    if (type === 0 || type === 2) {
                        badText = '';
                        tripTag = '';
                        okText = '';
                    }
                    /* 班次：直接用后端算好的排班（已结合工作日历判断休息） */
                    var sr = shifts[key];
                    var shift = '', shiftName = '';
                    if (sr) {
                        if (!sr.rest && sr.startTime) {
                            shift = String(sr.startTime).slice(0, 5) + '-' + String(sr.endTime).slice(0, 5);
                            shiftName = sr.scheduleName || '';
                            tip += ' · ' + (sr.scheduleName || '排班') + ' ' + shift;
                        } else if (sr.restLabel) {
                            tip += ' · ' + sr.restLabel;
                        }
                    }
                    /* 未排班：普通工作日却没有班次，且没有请假/出差/缺卡等状态（有考勤异常时优先显示异常） */
                    var unscheduled = false;
                    if (type === 1 && !shift && !shiftName && !badText && !tripTag && !okText) {
                        unscheduled = true;
                        tip += ' · 未排班';
                    }
                    cells.push({
                        day: day,
                        cls: cls,
                        label: label, tip: tip,
                        shift: shift, shiftName: shiftName, tripTag: tripTag,
                        weekLabel: ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][w],
                        badText: badText, okText: okText, unscheduled: unscheduled, today: key === todayStr
                    });
                }
                var trail = (7 - (cells.length % 7)) % 7;
                for (i = 1; i <= trail; i++) {
                    cells.push({
                        day: i, cls: '', out: true,
                        label: '', tip: '', shift: '', shiftName: '', weekLabel: '',
                        badText: '', tripTag: '', okText: '', today: false
                    });
                }
                return cells;
            },
            isCurMonth: function () {
                var now = new Date(this.nowTick);
                return this.calMonth === (now.getFullYear() + '-' + pad(now.getMonth() + 1));
            },
            calStats: function () {
                var work = 0, rest = 0, holiday = 0;
                this.calCells.forEach(function (c) {
                    if (!c.day || c.out) return;
                    if (c.cls === 'cal-holiday') holiday++;
                    else if (c.cls === 'cal-rest') rest++;
                    else work++;
                });
                return { work: work, rest: rest, holiday: holiday };
            },
            attAlerts: function () {
                var out = [];
                this.monthDays.forEach(function (d) {
                    // 请假、出差是正常出勤，不算异常
                    if (d.backStatus === '请假' || d.backStatus === '出差') return;
                    if (d.lateMin > 0) out.push({ date: d.date, text: '迟到 ' + d.lateMin + ' 分钟' });
                    if (d.earlyMin > 0) out.push({ date: d.date, text: '早退 ' + d.earlyMin + ' 分钟' });
                });
                return out;
            },
            overtimeHours: function () {
                var total = 0;
                var now = new Date(this.nowTick);
                var prefix = now.getFullYear() + '-' + pad(now.getMonth() + 1);
                this.overtime.forEach(function (o) {
                    var d = toDate(o.startTime);
                    if (!d) return;
                    if (ymd(d).indexOf(prefix) !== 0) return;
                    total += num(o.overtimeHours);
                });
                return total;
            },
            overtimeHoursText: function () {
                var v = this.overtimeHours;
                var s = v >= 100 ? Math.round(v).toString() : v.toFixed(1);
                return s.replace(/\.0$/, '');
            },
            otPill: function () {
                if (this.overtimeHours === 0) return '本月无加班';
                if (this.overtimeHours >= 30) return '偏多';
                if (this.overtimeHours >= 12) return '适中';
                return '较少';
            },

            /* ---------- 迷你图表 ---------- */
            attendRing: function () {
                var total = Math.max(this.shouldDays, 1);
                var pct = Math.max(0, Math.min(1, this.attendDays / total));
                var R = 20, C = 2 * Math.PI * R;
                var end = (C - C * pct).toFixed(1);
                return '<svg viewBox="0 0 52 52">' +
                    '<circle cx="26" cy="26" r="' + R + '" fill="none" ' +
                    'stroke="rgba(255,255,255,.26)" stroke-width="5"/>' +
                    '<circle cx="26" cy="26" r="' + R + '" fill="none" stroke="#fff" ' +
                    'stroke-width="5" stroke-linecap="round" transform="rotate(-90 26 26)" ' +
                    'stroke-dasharray="' + C.toFixed(1) + '" stroke-dashoffset="' + C.toFixed(1) + '">' +
                    '<animate attributeName="stroke-dashoffset" from="' + C.toFixed(1) + '" to="' + end + '" ' +
                    'dur="0.95s" begin="0.35s" fill="freeze" calcMode="spline" ' +
                    'keyTimes="0;1" keySplines="0.35 0 0.2 1"/>' +
                    '</circle>' +
                    '</svg>';
            },
            otSpark: function () {
                var now = new Date(this.nowTick);
                var today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
                var weeks = [0, 0, 0, 0, 0];
                this.overtime.forEach(function (o) {
                    var d = toDate(o.startTime);
                    if (!d) return;
                    var day = new Date(d.getFullYear(), d.getMonth(), d.getDate());
                    var diff = Math.floor((today - day) / 86400000);
                    if (diff < 0 || diff > 34) return;
                    var idx = 4 - Math.floor(diff / 7);
                    if (idx < 0) idx = 0;
                    weeks[idx] += num(o.overtimeHours);
                });
                return this.sparkBars(weeks);
            },

            /* ---------- 简报 ---------- */
            /* 今天是否被「已通过」的出差 / 请假覆盖：覆盖时不用打卡，也不再提示未打卡 */
            todayExcuse: function () {
                var now = new Date();
                var dayStart = new Date(now.getFullYear(), now.getMonth(), now.getDate(), 0, 0, 0, 0);
                var dayEnd = new Date(dayStart.getTime() + 86400000 - 1000);
                var hit = null;
                this.allApplies().some(function (a) {
                    if (a.st.code !== 'pass') return false;
                    if (a.type !== 'trip' && a.type !== 'leave') return false;
                    var raw = a.raw || {};
                    var s = toDate(raw.startTime);
                    if (!s) return false;
                    var e = toDate(raw.endTime) || s;
                    if (!(e.getTime() >= dayStart.getTime() && s.getTime() <= dayEnd.getTime())) return false;
                    hit = { kind: a.type, raw: raw };
                    return true;
                });
                return hit;
            },
            todayExcused: function () { return !!this.todayExcuse; },
            todayExcuseText: function () {
                var t = this.todayExcuse;
                if (!t) return '';
                if (t.kind === 'trip') {
                    return t.raw && t.raw.destination ? ('今天出差中（' + t.raw.destination + '），不用打卡') : '今天出差中，不用打卡';
                }
                return '今天请假中，不用打卡';
            },

            /* 今天本来就无需打卡的日子：休息日 / 节假日 / 排班休息 / 周末
               （出差、请假由 todayExcuse 单独处理，两者互不覆盖） */
            todayOff: function () {
                var now = new Date(this.nowTick);
                var todayStr = ymd(now);
                var rec = null;
                (this.calRecords || []).some(function (r) {
                    if (r && String(r.calendarDate || '').slice(0, 10) === todayStr) { rec = r; return true; }
                    return false;
                });
                if (rec) {
                    var tp = Number(rec.type);
                    if (tp === 0) return '休息日';
                    if (tp === 2) return '节假日';
                }
                var sh = (this.calShifts || {})[todayStr];
                if (sh && sh.rest) return '排班休息';
                if (!sh && !this.schedule && (now.getDay() === 0 || now.getDay() === 6)) return '周末';
                return '';
            },
            todayOffText: function () {
                return this.todayOff ? ('今天' + this.todayOff + '，不用打卡') : '';
            },

            /* 上班卡的可打时间是否已经过去：过了上午窗（09:30）就补不上了，
               此时只该提示"缺卡、去补卡"，不能再说"现在还没记录"催人去点按钮 */
            clockInMissed: function () {
                var now = new Date(this.nowTick);
                return (now.getHours() * 60 + now.getMinutes()) > hmToMin(this.slotWindows()[0].end);
            },
            /* 文案里用的上班时间，取不到排班就退回默认值 */
            clockStartText: function () {
                var s = this.schedule && this.schedule.startTime ? String(this.schedule.startTime) : '';
                return s ? s.slice(0, 5) : '09:00';
            },
            /* 文案里用的下班时间，同上 */
            clockEndText: function () {
                var e = this.schedule && this.schedule.endTime ? String(this.schedule.endTime) : '';
                return e ? e.slice(0, 5) : '18:00';
            },
            /* 下班卡的可打时间是否已经过去（过了下午窗就补不了，只能走补卡） */
            clockOutMissed: function () {
                var now = new Date(this.nowTick);
                return (now.getHours() * 60 + now.getMinutes()) > hmToMin(this.slotWindows()[3].end);
            },
            /* 今天的四段卡：每段是否已打、是否已过点。一天是四次卡，不是“有 IN 有 OUT”就算齐 */
            clockSlots: function () {
                var logs = this.todayLogs || [];
                var got = {};
                for (var i = 0; i < logs.length; i++) {
                    var k = slotKeyOf(logs[i].clockType, hmToMin(logs[i].time), this.schedule);
                    if (k && !got[k]) got[k] = logs[i];
                }
                var d = new Date(this.nowTick);
                var nowMin = d.getHours() * 60 + d.getMinutes();
                return this.slotWindows().map(function (w) {
                    var hit = got[w.key] || null;
                    var endMin = hmToMin(w.end);
                    return {
                        key: w.key,
                        label: SLOT_SHORT[w.key] || w.label,
                        startText: w.start,
                        endText: w.end,
                        log: hit,
                        done: !!hit,
                        /* 本段窗口已经开了：现在就能打，别等它变成缺卡再催 */
                        started: nowMin >= hmToMin(w.start),
                        /* 本段打卡窗已经过去还没打 → 只能补卡 */
                        missed: !hit && nowMin > endMin,
                        /* 还没到本段结束 → 正常等，不催 */
                        waiting: !hit && nowMin <= endMin
                    };
                });
            },
            clockDoneCount: function () {
                return this.clockSlots.filter(function (s) { return s.done; }).length;
            },
            /* 窗口开着、还没打、也还没过点的那一段：这是"催你去打"的时机，不是"缺卡去补" */
            openingSlot: function () {
                if (this.todayOff || this.todayExcused) return null;
                var now = new Date(this.nowTick);
                var nowMin = now.getHours() * 60 + now.getMinutes();
                var hit = this.clockSlots.filter(function (s) {
                    return !s.done && s.started && !s.missed;
                })[0];
                if (!hit) return null;
                /* 点了"稍后"的这一段就不再催，等它过点自然变成缺卡 */
                if (this.isClockSnoozed(hit)) return null;
                return {
                    key: hit.key,
                    label: hit.label,
                    startText: hit.startText,
                    endText: hit.endText,
                    leftMin: Math.max(0, hmToMin(hit.endText) - nowMin)
                };
            },
            /* 今天已经错过、需要补的卡（休息日 / 请假出差不算） */
            missedSlots: function () {
                if (this.todayOff || this.todayExcused) return [];
                return this.clockSlots.filter(function (s) { return s.missed; });
            },
            missedLabels: function () {
                return this.missedSlots.map(function (s) { return s.label; }).join('、');
            },
            /* 缺卡张数的一句话说法，简报、待办卡片、考勤徽章三处共用，避免各处口径不一 */
            missedText: function () {
                var m = this.missedSlots;
                if (!m.length) return '';
                return m.length === 1 ? ('还差一张' + m[0].label) : ('还差 ' + m.length + ' 张卡');
            },
            /* 下一次要打的卡（四段里第一段还没打的），还没到点也返回，供提示用 */
            nextOpenSlot: function () {
                return this.clockSlots.filter(function (s) { return !s.done; })[0] || null;
            },

            pendingList: function () {
                var list = [];
                /* 能打的先催：窗口开着就提醒去打，过了点才退化成下面的补卡 */
                var opening = this.openingSlot;
                if (opening) {
                    list.push({
                        kind: 'clock-in',
                        mark: '卡', bg: '#E9F0FE', fg: '#2459BF',
                        title: '该打' + opening.label + '了',
                        desc: opening.startText + '–' + opening.endText + ' 现在可以打'
                            + (opening.leftMin > 0 ? ('，还剩 ' + opening.leftMin + ' 分钟') : '，马上截止'),
                        goText: '去打卡',
                        seeText: '稍后'
                    });
                }
                var missed = this.missedSlots;
                if (missed.length) {
                    list.push({
                        kind: 'clock',
                        mark: '卡', bg: '#E9F0FE', fg: '#2459BF',
                        title: '今天' + this.missedText,
                        desc: missed.length === 1
                            ? (missed[0].startText + '–' + missed[0].endText + ' 这一张没打上，已过点，可提交补卡申请')
                            : (this.missedLabels + '都没打上，已过点，可提交补卡申请')
                    });
                }
                var self = this;
                /* 驳回的申请还能不能重新提交：对应的业务时间已经过去就办不了了，
                   留在待办里只会让人反复点。补卡按可补区间算，出差/请假/加班按结束时间算 */
                var rejectStillOpen = function (a) {
                    var dayStart = function () {
                        var d = new Date(); d.setHours(0, 0, 0, 0); return d.getTime();
                    };
                    if (a.type === 'repair') {
                        var tct = toDate(a.raw && a.raw.targetClockTime);
                        if (!tct) return true;
                        return tct.getTime() >= dayStart() - 2 * 86400000;
                    }
                    if (a.type === 'leave') {
                        /* 假一旦开始就没法再批了，与后端「开始时间不能早于今天」对齐 */
                        var ls = toDate(a.raw && a.raw.startTime);
                        if (!ls) return true;
                        return ls.getTime() >= dayStart();
                    }
                    if (a.type === 'trip' || a.type === 'overtime') {
                        var end = toDate(a.raw && a.raw.endTime);
                        if (!end) return true;   /* 取不到时间不误伤 */
                        return end.getTime() >= dayStart();
                    }
                    return true;
                };
                var rejects = this.allApplies().filter(function (a) {
                    return a.st.code === 'reject' && rejectStillOpen(a);
                });
                rejects.forEach(function (a) {
                    list.push({
                        kind: 'reject',
                        type: a.type,
                        raw: a.raw,
                        mark: '驳', bg: '#FDECEC', fg: '#C0392B',
                        title: a.title || '有一条申请被驳回',
                        desc: '可以修改后重新提交'
                    });
                });
                var pending = this.allApplies().filter(function (a) { return a.st.code === 'pending'; });
                if (pending.length) {
                    list.push({
                        kind: 'pending',
                        type: pending[0].type,
                        raw: pending[0].raw,
                        mark: '审', bg: '#FFF3DC', fg: '#B26B00',
                        title: pending.length + ' 条申请正在审批中',
                        desc: '最近一条：' + (pending[0].title || '申请')
                    });
                }
                return list;
            },
            pendingCount: function () { return this.pendingList.length; },
            /* 当前展示的那一条（左右箭头切换的就是它） */
            curPending: function () {
                var n = this.pendingList.length;
                if (!n) return null;
                var i = this.pendingIdx % n;
                if (i < 0) i += n;
                return this.pendingList[i];
            },
            pendingIdxSafe: function () {
                var n = this.pendingList.length;
                if (!n) return 0;
                var i = this.pendingIdx % n;
                return i < 0 ? i + n : i;
            },
            pendingRestText: function () {
                var i = this.pendingIdxSafe;
                return this.pendingList.filter(function (p, idx) { return idx !== i; })
                    .map(function (p) { return p.title; }).join('、');
            },

            /* 简报开头一句。注意模板是「今天<em>{{briefHead}}</em>。」，
               这里返回的必须能直接接在“今天”后面，否则会出现“今天有没有待办事项”这种病句 */
            briefHead: function () {
                var missed = this.missedSlots;
                /* 唯一的待办就是某一张卡时直接点出来，比笼统说"有 1 件事"有用 */
                if (this.openingSlot && this.pendingCount === 1) return '可以打' + this.openingSlot.label + '了';
                if (missed.length && this.pendingCount === 1) return this.missedText;
                if (this.pendingCount > 0) return '有 ' + this.pendingCount + ' 件事需要你处理';
                return '没有待办事项';
            },
            /* 无待办时不上告警色，避免"没有待办事项"也标成橙色；催打卡是提醒不是警告，同样不用告警色 */
            briefCalm: function () {
                return this.pendingCount === 0 || !!this.openingSlot;
            },
            briefTail: function () {
                var parts = [];
                var doneN = this.clockDoneCount;
                var missed = this.missedSlots;
                if (this.todayOff) {
                    parts.push(this.todayOffText);
                } else if (this.todayExcused) {
                    parts.push(this.todayExcuseText);
                } else if (doneN >= 4) {
                    parts.push('今天 4 次卡都打齐了');
                } else if (this.openingSlot) {
                    var op = this.openingSlot;
                    parts.push(op.startText + '–' + op.endText + ' 可以打，'
                        + (op.leftMin > 0 ? ('还剩 ' + op.leftMin + ' 分钟') : '马上截止')
                        + '，过了就只能补卡');
                } else if (missed.length) {
                    parts.push('今天已打 ' + doneN + '/4 次卡，还缺' + this.missedLabels);
                } else if (doneN) {
                    var next = this.nextOpenSlot;
                    parts.push('今天已打 ' + doneN + '/4 次卡'
                        + (next ? '，下一张是' + next.label + '（' + next.startText + '–' + next.endText + '）' : ''));
                } else {
                    parts.push(this.nextOpenSlot
                        ? ('今天还没打卡，第一张是' + this.nextOpenSlot.label + '（' + this.nextOpenSlot.startText + '–' + this.nextOpenSlot.endText + '）')
                        : '今天还没打卡');
                }
                parts.push('本月出勤 ' + this.attendDays + ' 天');
                if (this.overtimeHours > 0) parts.push('累计加班 ' + this.overtimeHoursText + ' 小时');
                var pending = this.allApplies().filter(function (a) { return a.st.code === 'pending'; }).length;
                if (pending) parts.push(pending + ' 条申请在审批中');
                return parts.join('，') + '。';
            },

            /* ---------- 消息中心 ---------- */
            /* 按业务键去重后的消息列表（同一公告/单据的历史重复条只保留一条参与展示与计数） */
            msgUniqueList: function () {
                var self = this;
                var seen = {};
                var out = [];
                this.messages.forEach(function (m) {
                    var k = self.msgKey(m);
                    if (seen[k]) return;
                    seen[k] = 1;
                    out.push(m);
                });
                return out;
            },
            msgNoticeList: function () {
                return this.msgUniqueList.filter(function (m) { return m.bizType === 'NOTICE'; });
            },
            msgApproveList: function () {
                var keys = { OVERTIME: 1, TRIP: 1, LEAVE: 1, CLOCK_REPAIR: 1, TRIP_REIMBURSE: 1, RESIGNATION: 1 };
                return this.msgUniqueList.filter(function (m) { return !!keys[m.bizType]; });
            },
            msgTopNotice: function () {
                var list = this.msgNoticeList;
                if (!list.length) return null;
                /* 取时间最新的一条（不依赖接口返回顺序） */
                return list.slice().sort(function (a, b) {
                    return String(b.createTime || '').localeCompare(String(a.createTime || ''));
                })[0];
            },
            /* 未读数按去重后的列表统计，避免历史重复条把红点撑高、查看后红点不消 */
            msgUnread: function () {
                return this.msgUniqueList.filter(function (m) { return !m.isRead; }).length;
            },
            msgNoticeUnread: function () {
                return this.msgNoticeList.filter(function (m) { return !m.isRead; }).length;
            },
            msgReadCount: function () {
                return this.msgUniqueList.filter(function (m) { return m.isRead; }).length;
            },
            msgFiltered: function () {
                var tab = this.msgTab;
                if (tab === 'approve') {
                    return this.msgApproveList;
                } else if (tab === 'notice') {
                    return this.msgNoticeList;
                }
                return this.msgUniqueList;
            },

            /* 当前公告正文：纯文本自动分段，已是 HTML 就直接用 */
            noticeHtml: function () {
                var p = this.noticePopup;
                if (!p) return '';
                var c = (p.content || '').replace(/\r\n/g, '\n').trim();
                if (!c) return '<p>（这条公告没有正文）</p>';
                if (/<[a-z][\s\S]*>/i.test(c)) return c;
                return c.split(/\n+/).map(function (line) {
                    return '<p>' + line.replace(/&/g, '&amp;').replace(/</g, '&lt;') + '</p>';
                }).join('');
            },
            noticeCount: function () {
                return this.noticeDismissed + (this.noticePopup ? 1 : 0) + this.noticeQueue.length;
            },
            noticeIndex: function () {
                return this.noticeDismissed + 1;
            },

            /* ---------- 申请列表 ---------- */
            applyTabs: function () {
                return [
                    { key: 'overtime', name: '加班', count: this.overtime.length },
                    { key: 'trip', name: '出差', count: this.trip.length },
                    { key: 'leave', name: '请假', count: this.leave.length },
                    { key: 'repair', name: '补卡', count: this.repair.length },
                    { key: 'regular', name: '转正', count: this.regular.length },
                    { key: 'resignation', name: '离职', count: this.resignation.length }
                ];
            },
            applyTabName: function () {
                var t = this.applyTabs.filter(function (x) { return x.key === this.applyTab; }, this);
                return t.length ? t[0].name : '申请';
            },
            currentList: function () {
                var self = this;
                return this.rowsOf(this.applyTab).map(function (r) { return self.decorateRow(r); });
            },
            allApplyCount: function () {
                return this.overtime.length + this.trip.length + this.leave.length + this.repair.length + this.regular.length + this.resignation.length;
            },
            passedCount: function () {
                return this.allApplies().filter(function (a) { return a.st.code === 'pass'; }).length;
            },
            recentApplies: function () {
                var all = this.allApplies().slice(0, 4);
                return all.map(function (a) {
                    return {
                        title: a.title,
                        sub: a.timeText,
                        status: a.st.text,
                        tone: a.st.tone,
                        done: a.st.code === 'pass'
                    };
                });
            },

            /* ---------- 快速办理 ---------- */
            quickEntries: function () {
                return [
                    { key: 'overtime', name: '加班申请', desc: '记录工时', mark: '＋', bg: '#E6F7EC', fg: '#1B8A46' },
                    { key: 'leave', name: '请假申请', desc: '事假 / 年假', mark: '休', bg: '#F0EAFC', fg: '#6A42BC' },
                    { key: 'repair', name: '补卡申请', desc: '漏打补登', mark: '补', bg: '#FDF3E2', fg: '#9C6414' },
                    { key: 'trip', name: '出差申请', desc: '行程与预算', mark: '差', bg: '#E3F2FD', fg: '#1565C0' }
                ];
            },

            /* ---------- 打卡按钮 ---------- */
            clockBtnState: function () {
                if (this.clockAllDone) return 'done';
                var win = this.currentWindow;
                if (win === 'closed') return 'closed';
                if (this.slotDone) return 'filled';
                var sch = this.schedule;
                if (sch) {
                    var slot = this.currentSlot;
                    var nowMin = new Date(this.nowTick).getHours() * 60 + new Date(this.nowTick).getMinutes();
                    var inDead = sch.clockInDeadline ? hmToMin(sch.clockInDeadline) : null;
                    var outDead = sch.clockOutDeadline ? hmToMin(sch.clockOutDeadline) : null;
                    if (slot === 'IN1' && this.clockInCount === 0 && inDead !== null && nowMin > inDead) return 'deadline_in';
                    if (slot === 'OUT2' && this.clockOutCount === 0 && outDead !== null && nowMin > outDead) return 'deadline_out';
                }
                return win === 'OUT' ? 'out' : 'in';
            },
            clockBtnClass: function () {
                return {
                    out: this.clockBtnState === 'out',
                    done: this.clockBtnState === 'done',
                    closed: this.clockBtnState === 'closed' || this.clockBtnState === 'filled',
                    busy: this.clockBusy
                         || this.clockBtnState === 'deadline_in' || this.clockBtnState === 'deadline_out'
                };
            },
            clockBtnText: function () {
                /* 点了之后先给个反馈，别让人以为没点上 */
                if (this.clockBusy) return '打卡中…';
                if (this.clockBtnState === 'done') return '已完成';
                if (this.clockBtnState === 'closed') return this.inPunchOverdue ? '已过打卡时间' : '暂不可打卡';
                if (this.clockBtnState === 'filled') return '该时段已打卡';
                if (this.clockBtnState === 'deadline_in') return '上班卡已截止';
                if (this.clockBtnState === 'deadline_out') return '下班卡已截止';
                if (this.clockBtnState === 'out') return '下班打卡';
                return '上班打卡';
            },
            todayStatusText: function () {
                if (this.missedSlots.length) return this.missedText;
                if (this.clockBtnState === 'done') return '今日 4 次卡已完成';
                if (this.clockBtnState === 'closed') return this.inPunchOverdue ? '已过打卡时间' : '非打卡时段';
                if (this.clockBtnState === 'filled') return '本时段已打卡';
                if (this.clockBtnState === 'deadline_in') return '上班卡已截止，请补卡';
                if (this.clockBtnState === 'deadline_out') return '下班卡已截止，请补卡';
                if (this.clockBtnState === 'out') return '在岗中';
                return '未签到';
            },
            // 是否已经错过了上班/返岗卡的截止时间（用来给出"已过打卡时间"的准确提示）
            inPunchOverdue: function () {
                if (!this.schedule) return false;
                var now = new Date(this.nowTick);
                var nowMin = now.getHours() * 60 + now.getMinutes();
                var w = this.slotWindows();
                // 过了上班窗还没到午休下班窗，或过了返岗窗还没到下班窗
                if (nowMin > hmToMin(w[0].end) && nowMin < hmToMin(w[1].start)) return true;
                if (nowMin > hmToMin(w[2].end) && nowMin < hmToMin(w[3].start)) return true;
                return false;
            },
            // 打卡卡片副标题：四次卡的时间段都要写清楚，不能只写上班和下班的
            clockHintText: function () {
                if (!this.schedule) return '今日无排班';
                return '四次卡 ' + this.slotWindows().map(function (w) { return w.start + '–' + w.end; }).join(' · ');
            },
            /* 打卡卡片正下方那行：按四段说清打了多少、还缺什么 */
            clockStatusLine: function () {
                if (this.todayExcused) return this.todayExcuseText;
                if (this.todayOff) return this.todayOffText;
                var doneN = this.clockDoneCount;
                if (doneN >= 4) return '今天 4 次卡都打齐了';
                var missed = this.missedSlots;
                if (missed.length) {
                    return '今天已打 ' + doneN + '/4 次，还缺' + this.missedLabels + '，已过点需补卡';
                }
                var next = this.nextOpenSlot;
                if (!doneN) {
                    return next
                        ? ('今天还没打卡，第一张是' + next.label + '（' + next.startText + '–' + next.endText + '）')
                        : '今天还没打卡';
                }
                return next
                    ? ('今天已打 ' + doneN + '/4 次，下一张是' + next.label + '（' + next.startText + '–' + next.endText + '）')
                    : ('今天已打 ' + doneN + '/4 次');
            },
            /* 打卡记录小标签上的段名：让 12:00 和 18:00 能一眼分清是午休下班还是下班（见 methods.logSlotLabel） */
            todayStatusTone: function () {
                if (this.missedSlots.length) return 'amber';
                if (this.clockBtnState === 'done') return 'green';
                if (this.clockBtnState === 'closed' || this.clockBtnState === 'filled'
                    || this.clockBtnState === 'deadline_in' || this.clockBtnState === 'deadline_out') return 'gray';
                if (this.clockBtnState === 'out') return 'blue';
                return 'amber';
            },

            /* ---------- 组织架构 ---------- */
            visibleDepts: function () {
                var self = this;
                var out = [];
                var kidsOf = function (id) {
                    return self.depts.filter(function (c) { return String(c.parentId || 0) === String(id); });
                };
                var walk = function (parentId, level) {
                    kidsOf(parentId).forEach(function (d) {
                        var kids = kidsOf(d.id);
                        out.push({
                            id: d.id,
                            deptName: d.deptName,
                            level: level,
                            hasChild: kids.length > 0
                        });
                        if (kids.length && self.expanded[d.id]) walk(d.id, level + 1);
                    });
                };
                walk(0, 0);
                if (!out.length) {
                    self.depts.forEach(function (d) {
                        out.push({ id: d.id, deptName: d.deptName, level: 0, hasChild: false });
                    });
                }
                return out;
            },
            activeDeptName: function () {
                var d = this.deptById(this.activeDept);
                return d ? d.deptName : '';
            },
            activeDeptParent: function () {
                var d = this.deptById(this.activeDept);
                if (!d || !d.parentId) return '—';
                var p = this.deptById(d.parentId);
                return p ? p.deptName : '—';
            },
            /* 当前选中部门的负责人、负责人电话、在职人数 */
            activeDeptStat: function () {
                return this.deptStat[String(this.activeDept)] || {};
            },
            /* 部门路径：总公司 / 人事部 / 行政组 */
            activeDeptPath: function () {
                var path = [];
                var cur = this.deptById(this.activeDept);
                var guard = 0;
                while (cur && guard < 20) {
                    path.unshift(cur.deptName);
                    cur = cur.parentId ? this.deptById(cur.parentId) : null;
                    guard++;
                }
                return path.join(' / ');
            },

            /* ---------- 抽屉 ---------- */
            formPlaceholder: function () {
                var map = {
                    overtime: '例如：版本发布前加班',
                    reedit_overtime: '例如：版本发布前加班',
                    trip: '例如：深圳客户现场支持',
                    reedit_trip: '例如：深圳客户现场支持',
                    leave: '例如：家中有事请假一天',
                    reedit_leave: '例如：家中有事请假一天',
                    repair: '例如：早上忘打卡',
                    reedit_repair: '例如：早上忘打卡'
                };
                return (this.drawer && map[this.drawer.type]) || '给申请起个标题';
            },

            /* ---------- 问一问 ---------- */
            askSamples: function () {
                var s = 'stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" fill="none"';
                return [
                    { icon: '<svg viewBox="0 0 24 24" ' + s + '><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></svg>',                      q: '我今天打卡了吗',           go: 'attendance' },
                    { icon: '<svg viewBox="0 0 24 24" ' + s + '><path d="M12 2s4 5 4 9a4 4 0 0 1-8 0c0-2 1-3 2-4 0 2 1 3 2 3 0-3 0-5 0-8z"/></svg>',    q: '这个月加了多少班',       go: 'apply',  tab: 'overtime' },
                    { icon: '<svg viewBox="0 0 24 24" ' + s + '><path d="M17.8 19.2L16 11l3.5-3.5C21 6 21.5 4 21 3c-1-.5-3 0-4.5 1.5L13 8 4.8 6.2c-.5-.1-.9.1-1.1.5l-.3.5c-.2.5-.1 1 .3 1.3L9 12l-2 3H4l-1 1 3 2 2 3 1-1v-3l3-2 3.5 5.3c.3.4.8.5 1.3.3l.5-.2c.4-.3.6-.7.5-1.2z"/></svg>', q: '我要出差',           go: 'apply',  tab: 'trip' },
                    { icon: '<svg viewBox="0 0 24 24" ' + s + '><rect x="3" y="7" width="18" height="10" rx="2"/><path d="M8 11h8"/></svg>',             q: '帮我补卡',               go: 'apply',  tab: 'repair' },
                    { icon: '<svg viewBox="0 0 24 24" ' + s + '><rect x="6" y="4" width="12" height="18" rx="2"/><path d="M9 4v2h6V4"/><path d="M9 12h6"/><path d="M9 16h4"/></svg>',  q: '我还有哪些申请在审批',   go: 'apply',  tab: 'overtime' },
                    { icon: '<svg viewBox="0 0 24 24" ' + s + '><path d="M3 21h18"/><path d="M5 21V7l7-4 7 4v14"/><path d="M9 9h2M13 9h2M9 13h2M13 13h2"/></svg>',              q: '我的部门和岗位',         go: 'profile' }
                ];
            },
            repairDateRange: function () {
                var pad = function (x) { return x < 10 ? '0' + x : '' + x; };
                var today = new Date();
                var minDate = new Date(today.getTime() - 2 * 86400000);
                var fmt = function (d) {
                    return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
                };
                return {
                    minDate: fmt(minDate),
                    maxDate: fmt(today)
                };
            },
            repairSlots: function () {
                var self = this;
                var pad = function (x) { return x < 10 ? '0' + x : '' + x; };
                /* 四段补卡时间一律按「所补那一天」的排班来：
                   上班=排班开始、午休下班=午休开始、返岗=午休结束、下班=排班结束。
                   晚班 14-22 就是 14:00 / 18:00 / 18:30 / 22:00，不再写死朝九晚六 */
                var sch = self.repairSchedule;
                var hmOf = function (v) {
                    var m = hmToMin(v);
                    return m === null ? '' : pad(Math.floor(m / 60)) + ':' + pad(m % 60);
                };
                var defs = [
                    { key: 'IN1',  label: '上班打卡', type: 'IN',  at: hmOf(sch && sch.startTime) },
                    { key: 'OUT1', label: '午休下班', type: 'OUT', at: hmOf(sch && sch.lunchStart) },
                    { key: 'IN2',  label: '午休上班', type: 'IN',  at: hmOf(sch && sch.lunchEnd) },
                    { key: 'OUT2', label: '下班打卡', type: 'OUT', at: hmOf(sch && sch.endTime) }
                ];
                var dateStr = self.form.repairDate;
                if (!dateStr || !sch) {
                    return defs.map(function (d) {
                        return { label: d.label, timeText: d.at || '—', value: '', disabled: true, clockType: d.type };
                    });
                }
                var todayStr = (function () {
                    var t = new Date();
                    return t.getFullYear() + '-' + pad(t.getMonth() + 1) + '-' + pad(t.getDate());
                })();
                var now = new Date();
                var isToday = dateStr === todayStr;

                return defs.map(function (d) {
                    var value = d.at ? (dateStr + 'T' + d.at) : '';
                    var disabled = !d.at;
                    if (!disabled && isToday) {
                        var slotTime = new Date(dateStr + 'T' + d.at + ':00');
                        if (slotTime.getTime() > now.getTime()) disabled = true;
                    }
                    return {
                        label: d.label,
                        timeText: d.at || '—',
                        value: value,
                        disabled: disabled,
                        clockType: d.type
                    };
                });
            },
            /* 选中那天没排班（休息日）：补卡时段全灰，抽屉里给一句话说明 */
            repairOffDay: function () {
                return !!this.form.repairDate && !this.repairSchedule;
            },
            /* 抽屉副标题：补卡时按当天排班实时生成，其余申请沿用固定文案 */
            drawerSubLine: function () {
                var d = this.drawer;
                if (!d) return '';
                if (d.sub) return d.sub;
                if (d.type === 'repair' || d.type === 'reedit_repair') {
                    if (this.repairOffDay) return '这天你没排班，不用补卡';
                    var times = [];
                    var slots = this.repairSlots || [];
                    for (var i = 0; i < slots.length; i++) {
                        var t = slots[i].timeText;
                        if (t && t !== '—' && times.indexOf(t) < 0) times.push(t);
                    }
                    return times.length ? '四个时段按当天排班：' + times.join(' / ') : '按当天排班取可补时段';
                }
                return '';
            }
        },

        watch: {
            'form.startTime': function (val) {
                if (this.drawer && (this.drawer.type === 'overtime' || this.drawer.type === 'reedit_overtime')) {
                    var pad = function (n) { return n < 10 ? '0' + n : '' + n; };
                    var now = new Date();
                    var today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
                    var picked = new Date(val);
                    picked.setHours(0, 0, 0, 0);
                    if (picked.getTime() < today.getTime()) {
                        var newVal = now.getFullYear() + '-' + pad(now.getMonth() + 1) + '-' + pad(now.getDate()) + 'T' + pad(now.getHours()) + ':' + pad(now.getMinutes());
                        this.form.startTime = newVal;
                        this.toast('加班日期不能早于今天，已自动调整', 'warn');
                        return;
                    }
                    var pDow = picked.getDay();
                    if (pDow === 0 || pDow === 1 || pDow === 6) {
                        var fixDay = new Date(picked);
                        if (pDow === 0) fixDay.setDate(picked.getDate() + 1);
                        else if (pDow === 6) fixDay.setDate(picked.getDate() + 2);
                        var fixVal = fixDay.getFullYear() + '-' + pad(fixDay.getMonth() + 1) + '-' + pad(fixDay.getDate()) + 'T18:00';
                        this.form.startTime = fixVal;
                        this.toast('仅周二至周五可加班，已自动调整日期', 'warn');
                        return;
                    }
                }
                this._recalcOvertimeHours();
            },
            'form.endTime': function () { this._recalcOvertimeHours(); },
            'form.repairDate': function (val) {
                this.form.targetClockTime = '';
                this.loadRepairSchedule(val);
            }
        },

        methods: {
            fmtDT: fmtDT,
            fmtDay: fmtDay,

            // 可打卡槽位：优先用后端按排班时间下发的 slots，缺省回退默认窗口
            slotWindows: function () {
                var s = this.schedule;
                if (s && Array.isArray(s.slots) && s.slots.length) {
                    return s.slots.map(function (w) {
                        return { key: w.key, label: w.label, start: w.startText, end: w.endText };
                    });
                }
                return CLOCK_WINDOWS;
            },

            /* 打卡记录小标签上的段名：让 12:00 和 18:00 能一眼分清是午休下班还是下班 */
            logSlotLabel: function (l) {
                var k = slotKeyOf(l && l.clockType, hmToMin(l && l.time), this.schedule);
                if (k && SLOT_SHORT[k]) return SLOT_SHORT[k];
                return (l && l.clockType === 'OUT') ? '下班' : '上班';
            },

            /* 消息唯一业务键：有业务 id 按 类型+业务id，否则按消息 id。展示、计数、已读都用同一口径去重 */
            msgKey: function (m) {
                if (!m) return '';
                return m.bizId != null ? (m.bizType + '-' + m.bizId) : ('id-' + m.id);
            },

            _recalcOvertimeHours: function () {
                var f = this.form;
                if (this.drawer && this.drawer.type === 'overtime' && f.startTime && f.endTime) {
                    var s = new Date(f.startTime);
                    var e = new Date(f.endTime);
                    if (e.getTime() <= s.getTime()) {
                        e.setDate(e.getDate() + 1);
                        var pad = function (n) { return n < 10 ? '0' + n : '' + n; };
                        f.endTime = e.getFullYear() + '-' + pad(e.getMonth() + 1) + '-' + pad(e.getDate()) + 'T' + pad(e.getHours()) + ':' + pad(e.getMinutes());
                        return;
                    }
                    var ms = e - s;
                    if (ms > 0) {
                        f.overtimeHours = Number((ms / 3600000).toFixed(2));
                    } else {
                        f.overtimeHours = '';
                    }
                }
            },
            _syncRepairClockTime: function () {
            },
            /* 补卡日期一变，就按那一天重新取排班，四段补卡时间跟着变 */
            loadRepairSchedule: function (dateStr, done) {
                var self = this;
                if (!dateStr) {
                    this.repairSchedule = null;
                    if (done) done();
                    return;
                }
                API.attendanceSchedule(this.userId, dateStr)
                    .then(function (s) { self.repairSchedule = s || null; })
                    .catch(function () { self.repairSchedule = null; })
                    .then(function () { if (done) done(); });
            },
            selectRepairSlot: function (slot) {                if (slot.disabled) return;
                this.form.targetClockTime = slot.value;
                this.form.clockType = slot.clockType;
            },
            /* ---------- 通用 ---------- */
            sparkArea: function (vals) {
                var W = 160, H = 44, pad = 4;
                var max = Math.max.apply(null, vals.concat([1]));
                var n = vals.length;
                var step = n > 1 ? (W - pad * 2) / (n - 1) : 0;
                var pts = vals.map(function (v, i) {
                    var x = pad + i * step;
                    var y = H - 4 - (v / max) * (H - 12);
                    return [Math.round(x * 10) / 10, Math.round(y * 10) / 10];
                });
                var line = pts.map(function (p, i) {
                    return (i ? 'L' : 'M') + p[0] + ' ' + p[1];
                }).join(' ');
                var area = line + ' L' + pts[pts.length - 1][0] + ' ' + H + ' L' + pts[0][0] + ' ' + H + ' Z';
                var last = pts[pts.length - 1];
                return '<svg viewBox="0 0 ' + W + ' ' + H + '" preserveAspectRatio="none">' +
                    '<path d="' + area + '" fill="rgba(255,255,255,.22)"/>' +
                    '<path d="' + line + '" fill="none" stroke="#fff" stroke-width="1.8" ' +
                    'stroke-linecap="round" stroke-linejoin="round" class="spark-line"/>' +
                    '<circle cx="' + last[0] + '" cy="' + last[1] + '" r="2.8" fill="#fff" class="spark-dot"/>' +
                    '</svg>';
            },
            sparkBars: function (vals) {
                var W = 160, H = 44, n = vals.length || 1;
                var max = Math.max.apply(null, vals.concat([1]));
                var gap = 8;
                var bw = Math.max(6, (W - gap * (n - 1)) / n);
                var top = vals.indexOf(max);
                var base = 10;
                var out = [];
                vals.forEach(function (v, i) {
                    var h = base + (v / max) * (H - base - 4);
                    var x = i * (bw + gap);
                    var y = H - h;
                    var op = v <= 0 ? .22 : (i === top ? 1 : .52);
                    out.push('<rect x="' + (Math.round(x * 10) / 10) + '" y="' + (Math.round(y * 10) / 10) +
                        '" width="' + (Math.round(bw * 10) / 10) + '" height="' + (Math.round(h * 10) / 10) +
                        '" rx="' + Math.min(4, bw / 2) + '" fill="#fff" fill-opacity="' + op + '" class="spark-bar" ' +
                        'style="animation-delay:' + (0.28 + i * 0.06) + 's"/>');
                });
                return '<svg viewBox="0 0 ' + W + ' ' + H + '" preserveAspectRatio="none">' +
                    out.join('') + '</svg>';
            },
            /* 入场动画：全程只有右上角那一个真头像元素。
               先把它摆到屏幕中央放大，再飞回自己的布局位置：
               transform 归零 = 精确回到原位，不存在"两个元素交接"这件事 */
            /* 入场：全部由遮罩里的临时头像承接飞行。
               真头像一直在自己的位置上，被遮罩盖着；
               临时头像从屏幕正中飞回真头像的精确矩形，遮罩一淡出两者完全重合 */
            playIntro: function () {
                var self = this;
                if (self.__introPlayed) return;
                self.__introPlayed = true;

                var ava = document.querySelector('.hero-ava');
                var ghost = document.querySelector('.intro-ava');
                var cv = document.querySelector('.intro-cv');
                var vw = function () { return document.documentElement.clientWidth || window.innerWidth; };
                var vh = function () { return document.documentElement.clientHeight || window.innerHeight; };

                var done = function () {
                    self.introLeaving = true;
                    self.introIng = false;
                    var app = document.getElementById('app');
                    if (app) app.classList.remove('introing');
                };

if (!ghost || !cv) { done(); return; }
                /* 头像 DOM 可能还没挂上来，等一下再试，别直接把入场丢掉 */
                if (!ava) {
                    self.__introWait = (self.__introWait || 0) + 1;
                    if (self.__introWait > 50) { done(); return; }
                    self.__introPlayed = false;
                    setTimeout(function () { self.playIntro(); }, 40);
                    return;
                }

                var r = ava.getBoundingClientRect();
                var w0 = (r.width > 20 && r.width < 120) ? r.width : 38;
                var big = 88;

                /* canvas：头像拆成 30x30 个点，从四面飞进来聚成点阵人像，
                   再整张收成头像大小的圆，最后交给真头像 */
                var runCanvas = function (im) {
                    var G = 30, SIZE = 900, CELL = 270 / G, C = SIZE / 2, OFF = (SIZE - 270) / 2;
                    var K = big / 270;
                    var DPR = window.devicePixelRatio || 1;
                    cv.width = Math.round(SIZE * DPR);
                    cv.height = Math.round(SIZE * DPR);
                    cv.style.width = SIZE + 'px';
                    cv.style.height = SIZE + 'px';
                    cv.style.marginLeft = (-SIZE / 2) + 'px';
                    cv.style.marginTop = (-SIZE / 2) + 'px';
                    cv.style.opacity = '1';
                    var g2 = cv.getContext('2d');

                    /* 采样头像：返回每点明暗/色相；无图时给中性暖灰，粒子先启动 */
                    var SS = 132;
                    var tmp = document.createElement('canvas');
                    tmp.width = SS; tmp.height = SS;
                    var tc = tmp.getContext('2d');
                    function sampleImage(img) {
                        var lums = [], hues = [];
                        if (!img) {
                            for (var q0 = 0; q0 < SS * SS; q0++) { lums[q0] = 0.5; hues[q0] = 32; }
                            return { lums: lums, hues: hues, lo: 0.2, hi: 0.8 };
                        }
                        var iw = img.naturalWidth || img.width, ih = img.naturalHeight || img.height;
                        var s0 = Math.min(iw, ih) || 1;
                        tc.drawImage(img, (iw - s0) / 2, (ih - s0) / 2, s0, s0, 0, 0, SS, SS);
                        var d, ok = true;
                        try { d = tc.getImageData(0, 0, SS, SS).data; } catch (e) { ok = false; }
                        var bins = [0,0,0,0,0,0,0,0,0,0,0,0];
                        var q, p0;
                        for (q = 0; q < SS * SS; q++) {
                            p0 = q * 4;
                            var rr = ok ? d[p0] : 205, gg = ok ? d[p0 + 1] : 200, bb = ok ? d[p0 + 2] : 195;
                            var mx = Math.max(rr, gg, bb), mn = Math.min(rr, gg, bb);
                            lums[q] = (mx + mn) / 510;
                            var dl = mx - mn, hh = 32;
                            if (dl !== 0) {
                                if (mx === rr) hh = ((gg - bb) / dl + (gg < bb ? 6 : 0)) * 60;
                                else if (mx === gg) hh = ((bb - rr) / dl + 2) * 60;
                                else hh = ((rr - gg) / dl + 4) * 60;
                            }
                            if (hh < 0) hh += 360;
                            if (dl / (mx || 1) < 0.18 || hh > 80) hh = 32;
                            hues[q] = hh;
                            bins[Math.floor(hh / 30) % 12] += 1;
                        }
                        var sorted = lums.slice().sort(function (a, b) { return a - b; });
                        var lo = sorted[Math.floor(sorted.length * 0.04)];
                        var hi = sorted[Math.floor(sorted.length * 0.95)];
                        if (!(hi > lo + 0.04)) { lo = 0.1; hi = 0.85; }
                        return { lums: lums, hues: hues, lo: lo, hi: hi };
                    }

                    var rnd = function (n) { var v = Math.sin(n * 12.9898) * 43758.5453; return v - Math.floor(v); };
                    var pts = [], idx = 0;
                    var N = 1400, GA = 2.39996323, RMAX = 132;
                    function buildPts(sam) {
                        pts = []; idx = 0;
                        for (var vi = 0; vi < N; vi++) {
                            var r1 = RMAX * Math.sqrt((vi + 0.5) / N);
                            var an1 = vi * GA + 0.7;
                            var cx1 = Math.cos(an1) * r1, cy1 = Math.sin(an1) * r1;
                            var jx = (rnd(vi * 13 + 7) - 0.5) * 3, jy = (rnd(vi * 17 + 9) - 0.5) * 3;
                            var sx = Math.round(RMAX / 2 + cx1 / 2), sy = Math.round(RMAX / 2 + cy1 / 2);
                            if (sx < 0) sx = 0; if (sx > SS - 1) sx = SS - 1;
                            if (sy < 0) sy = 0; if (sy > SS - 1) sy = SS - 1;
                            var q = sy * SS + sx;
                            var lv = Math.max(0, Math.min(1, (sam.lums[q] - sam.lo) / (sam.hi - sam.lo)));
                            idx++;
                            var baseSz = 1.35 + (1 - lv) * 2.0 + rnd(vi * 19 + 11) * 0.5;
                            pts.push({
                                a1: an1, r1: r1, tx: C + cx1 + jx, ty: C + cy1 + jy,
                                x: C + (rnd(vi * 13 + 7) - 0.5) * 760, y: C + (rnd(vi * 17 + 9) - 0.5) * 760,
                                sz: baseSz, mn: baseSz * 0.85, mx: baseSz * 1.15,
                                spd: 0.02 + rnd(vi * 23 + 13) * 0.02, rev: rnd(vi * 29 + 15) > 0.5,
                                d: rnd(idx + 21) * 90, q: q, lv: lv, hue: sam.hues[q], sph: rnd(vi * 11 + 5) * 6.2832
                            });
                        }
                    }

                    buildPts(sampleImage(im));

                    /* 头像解码完成后回填明暗/色相，点位位置不动 */
                    runCanvas.applyImg = function (img) {
                        var sam = sampleImage(img);
                        for (var i = 0; i < pts.length; i++) {
                            var pt = pts[i];
                            var lv = Math.max(0, Math.min(1, (sam.lums[pt.q] - sam.lo) / (sam.hi - sam.lo)));
                            pt.lv = lv; pt.hue = sam.hues[pt.q];
                            var baseSz = 1.35 + (1 - lv) * 2.0 + rnd(pt.d + 11) * 0.5;
                            pt.sz = baseSz; pt.mn = baseSz * 0.85; pt.mx = baseSz * 1.15;
                        }
                        faceAt = performance.now();   /* 人像到位，解除悬停 */
                    };
                    var PRE = 30, IN = 1800, HOLD = PRE + IN + 80, SHRINK = 420, ENDSHR = HOLD + SHRINK, CROSS = 160, LEAVE = ENDSHR + CROSS + 100;
                    var SWEEP0 = HOLD - 380, SWEEP_MS = 340;
                    var dot = 7.4;
                    var running = true;
                    var t0 = performance.now();
                    /* 冷启动时 /system/user 要 2~3 秒才回头像，若照原时钟跑完，
                       点阵会变成一张"没有脸"的灰圆——看着就像动画被吞了。
                       所以人像没回来前，在"成形"那一刻原地悬停，最多等 HOLD_WAIT，之后照常继续 */
                    var HOLD_WAIT = 1600;
                    var faceAt = 0, shift = 0, freezeAcc = 0, lastNow = 0;
                    var hitRound = false, hitGhost = false, hitFly = false;

                    var frame = function (now) {
                        if (!running) return;
                        var t = now - t0 - shift;
                        /* 人像没到就先停在成形状态，别把"没脸"的圆送出去 */
                        if (!faceAt && t > HOLD - 80 && freezeAcc < HOLD_WAIT) {
                            var dd = lastNow ? (now - lastNow) : 0;
                            shift += dd; freezeAcc += dd; t = HOLD - 80;
                        }
                        lastNow = now;
                        /* 时间轴节点统一在帧里触发：悬停时它们跟着一起延后，不会提前抢跑 */
                        if (!hitRound && t >= HOLD) { hitRound = true; cv.style.borderRadius = '50%'; }
                        if (!hitGhost && t >= ENDSHR) {
                            hitGhost = true;
                            ghost.style.transition = 'opacity .18s linear';
                            ghost.style.opacity = '1';
                        }
                        if (!hitFly && t >= LEAVE) {
                            hitFly = true;
                            ghost.style.transition =
                                'left .9s cubic-bezier(.45, 0, .15, 1),'
                                + 'top .9s cubic-bezier(.45, 0, .15, 1),'
                                + 'width .9s cubic-bezier(.45, 0, .15, 1),'
                                + 'height .9s cubic-bezier(.45, 0, .15, 1)';
                            ghost.style.left = r.left + 'px';
                            ghost.style.top = r.top + 'px';
                            ghost.style.width = w0 + 'px';
                            ghost.style.height = w0 + 'px';
                        }
                        var p2 = Math.max(0, Math.min(1, (t - HOLD) / SHRINK));
                        var e2 = p2 * p2 * (3 - 2 * p2);
                        var sc = 1 + (K - 1) * e2;
                        var clipR = 900;

                        g2.setTransform(DPR, 0, 0, DPR, 0, 0);
                        g2.clearRect(0, 0, SIZE, SIZE);
                        g2.translate(C, C);
                        g2.scale(sc, sc);
                        g2.translate(-C, -C);

                        var fade = t > ENDSHR ? Math.max(0, 1 - (t - ENDSHR) / CROSS) : 1;
                        cv.style.opacity = String(fade);


                        for (var i = 0; i < pts.length; i++) {
                            var pt = pts[i];
                            var p1 = (t - PRE) / IN;
                            if (p1 < 0) p1 = 0;
                            if (p1 > 1) p1 = 1;
                            /* 逐字照搬 demo 的 vortex：起始角逆转 2.25 圈、起始距离外推，
                               再按进度混回目标点；位置不直接等于目标，而是每帧追 18% */
                            var curAng = pt.a1 + (1 - p1) * 14.137167 + t * 0.002;
                            var curDist = pt.r1 + (1 - p1) * 450;
                            var vx = C + Math.cos(curAng) * curDist;
                            var vy = C + Math.sin(curAng) * curDist;
                            var dX = vx + (pt.tx - vx) * p1;
                            var dY = vy + (pt.ty - vy) * p1;
                            pt.x += (dX - pt.x) * 0.18;
                            pt.y += (dY - pt.y) * 0.18;
                            var px = pt.x, py = pt.y;
                            /* 锁死之后还在极轻地呼吸，不会一下钉死 */
                            /* 点径自己在呼吸，这是 demo 里 shimmer 那一段 */
                            if (p2 <= 0) {
                                if (pt.sz >= pt.mx) pt.rev = true;
                                else if (pt.sz <= pt.mn) pt.rev = false;
                                pt.sz += pt.rev ? -pt.spd : pt.spd;
                            }
                            var kk = Math.max(0, Math.min(1, (p1 - 0.35) / 0.5));
                            kk = kk * kk * (3 - 2 * kk);
                            var lum = 90 + (30 + pt.lv * 52 - 90) * kk;
                            var aa = Math.min(1, 0.35 + (t < 120 ? t / 120 : 1)) * (0.45 + 0.55 * p1);
                            g2.globalAlpha = aa * fade;
                            g2.fillStyle = 'hsl(' + pt.hue + ', ' + Math.round(8 + 8 * kk + (1 - pt.lv) * 8) + '%, ' + Math.round(lum) + '%)';
                            var hf = pt.sz * 0.5;
                            g2.fillRect(px - hf, py - hf, pt.sz, pt.sz);
                        }
                        g2.globalAlpha = 1;
                        /* 成形前一道光带从左上扫到右下，扫完头像收清 */
                        var bw = (t - SWEEP0) / SWEEP_MS;
                        if (bw > 0 && bw < 1 && p2 <= 0) {
                            var be = bw * bw * (3 - 2 * bw);
                            var bk = Math.sin(Math.PI * bw);
                            g2.save();
                            g2.beginPath(); g2.arc(C, C, 140, 0, Math.PI * 2); g2.clip();
                            g2.translate(C, C); g2.rotate(-Math.PI / 4);
                            var sy = -150 + be * 300;
                            var sg = g2.createLinearGradient(0, sy - 55, 0, sy + 55);
                            sg.addColorStop(0, 'rgba(90,66,44,0)');
                            sg.addColorStop(0.3, 'rgba(90,66,44,' + (0.30 * bk) + ')');
                            sg.addColorStop(0.5, 'rgba(255,255,255,' + (1.0 * bk) + ')');
                            sg.addColorStop(0.7, 'rgba(90,66,44,' + (0.30 * bk) + ')');
                            sg.addColorStop(1, 'rgba(90,66,44,0)');
                            g2.fillStyle = sg;
                            g2.fillRect(-320, sy - 55, 640, 110);
                            var lg = g2.createLinearGradient(0, sy - 7, 0, sy + 7);
                            lg.addColorStop(0, 'rgba(255,255,255,0)');
                            lg.addColorStop(0.5, 'rgba(255,255,255,' + (1.0 * bk) + ')');
                            lg.addColorStop(1, 'rgba(255,255,255,0)');
                            g2.fillStyle = lg;
                            g2.fillRect(-320, sy - 7, 640, 14);
                            g2.restore();
                        }
                        if (t >= LEAVE + 1000) {
                            running = false;
                            cv.style.opacity = '0';
                            done();
                            return;
                        }
                        requestAnimationFrame(frame);
                    };
                    requestAnimationFrame(frame);
                };

                /* 拿到头像源就回填明暗色相，只做一次 */
                var srcApplied = false;
                var applySrc = function (s) {
                    if (srcApplied || !s) return;
                    srcApplied = true;
                    ghost.src = s;
                    var im = new Image(), fired = false;
                    var go = function () {
                        if (fired) return; fired = true;
                        if (im.naturalWidth) { try { runCanvas.applyImg(im); } catch (e) {} }
                    };
                    im.onload = go;
                    im.onerror = function () { fired = true; };
                    im.src = s;
                    /* 兜底：图还在解码就继续等 */
                    var pollIm = function () {
                        if (fired) return;
                        if (im.complete && im.naturalWidth) { go(); }
                        else { setTimeout(pollIm, 120); }
                    };
                    setTimeout(pollIm, 300);
                };

                var start = function (picSrc) {
                    ghost.style.transition = 'none';
                    ghost.style.left = (vw() / 2 - big / 2) + 'px';
                    ghost.style.top = (vh() / 2 - big / 2) + 'px';
                    ghost.style.width = big + 'px';
                    ghost.style.height = big + 'px';
                    ghost.style.opacity = '0';
                    ghost.style.transform = 'none';
                    self.introReady = true;
                    if (picSrc) { applySrc(picSrc); return; }

                    /* 冷启动头像还在路上：中性粒子先跑，同时继续等源，到了就补上轮廓 */
                    var tries = 0;
                    var watchSrc = function () {
                        if (srcApplied) return;
                        var s = pickSrc();
                        if (s) { applySrc(s); return; }
                        if (++tries > 45) return;
                        setTimeout(watchSrc, 120);
                    };
                    watchSrc();
                };

                var pickSrc = function () {
                    var hi = ava.querySelector('img');
                    var s = hi ? (hi.getAttribute('src') || '') : '';
                    if (!s && self.me && self.me.avatar) s = self.me.avatar;
                    return s;
                };
                var waitSrc = function (left) {
                    var s = pickSrc();
                    if (s) { start(s); return; }
                    if (left <= 0) { start(''); return; }
                    setTimeout(function () { waitSrc(left - 1); }, 15);
                };
                /* 粒子不等头像先开场旋入：中性点位先跑，头像就位后再回填明暗色相 */
                try { runCanvas(); window.__cvOk = 1; } catch (e) { window.__cvErr = String((e && e.stack) || e); }
                waitSrc(20);
            },
            clampPercent: function (v) {
                if (isNaN(v)) return 0;
                return Math.max(0, Math.min(100, v));
            },
            spanOf: function (start, end) {
                if (!start || !end) return null;
                var s = start.getHours() + start.getMinutes() / 60;
                var e = end.getHours() + end.getMinutes() / 60;
                if (e < s) e = s + 1;
                var base = 8;
                var l = this.clampPercent((s - base) / 14 * 100);
                var r = this.clampPercent((e - base) / 14 * 100);
                var w = Math.max(r - l, 8);
                return { left: l, width: Math.min(w, 100 - l), label: hm(start) + '–' + hm(end) };
            },
            toast: function (msg, kind) {
                var id = ++this.toastSeq;
                var item = { id: id, msg: msg, kind: kind || '' };
                this.toasts.push(item);
                var self = this;
                setTimeout(function () {
                    self.toasts = self.toasts.filter(function (t) { return t.id !== id; });
                }, 2600);
            },

            /* ---------- 路由 ---------- */
            go: function (page) {
                this.page = page;
                this.msgDrawer = false;
                try { location.hash = '#/' + page; } catch (e) { /* ignore */ }
                if (page === 'apply') this.refreshActiveTab();
                if (page === 'calendar') this.loadCalendar();
                if (page === 'home') this.refreshHome();
                window.scrollTo({ top: 0, behavior: 'smooth' });
            },

            /* 「稍后」只压住这一段窗口，不改变任何打卡数据；换段或跨天自动失效 */
            isClockSnoozed: function (sl) {
                var s = this.clockSnooze;
                if (!s || !sl) return false;
                return s.date === ymd(new Date()) && s.key === sl.key;
            },
            snoozeClockSlot: function (sl) {
                if (!sl) return;
                this.clockSnooze = { date: ymd(new Date()), key: sl.key };
                try { localStorage.setItem('hrm_clock_snooze', JSON.stringify(this.clockSnooze)); } catch (e) { }
            },

            /* 待我处理：左右箭头切换当前那一条（循环） */
            switchPending: function (delta) {
                var n = this.pendingList.length;
                if (n <= 1) return;
                this.pendingIdx = (this.pendingIdxSafe + delta + n) % n;
            },

            handlePendingGo: function () {
                var p = this.curPending;
                if (!p) return;
                if (p.kind === 'clock-in') {
                    /* 只负责把人带到考勤页，打卡这一下必须人自己按，避免误打出一张假卡 */
                    this.go('attendance');
                    return;
                }
                if (p.kind === 'clock') {
                    /* 有已经过点的缺卡 → 直接开补卡，别把人甩到考勤页看着灰按钮；
                       否则（还有没到点的段）去考勤页正常打 */
                    if (this.missedSlots.length) {
                        this.openCreate('repair');
                    } else {
                        this.go('attendance');
                    }
                } else if (p.kind === 'reject') {
                    var rid = p.raw && p.raw.id;
                    this._pendingSuppressId = rid;
                    this.openCreate(p.type);
                    var raw = p.raw || {};
                    var todayTs = new Date(); todayTs.setHours(0, 0, 0, 0);
                    var fmt = function (d) {
                        var pad = function (x) { return x < 10 ? '0' + x : '' + x; };
                        return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate())
                            + 'T' + pad(d.getHours()) + ':' + pad(d.getMinutes());
                    };
                    var clampDt = function (dStr, fallbackH, fallbackM) {
                        var d = toDate(dStr);
                        if (!d) return '';
                        /* 时分沿用被驳回那条，日期一律换成今天（旧日期提交不了） */
                        var t = new Date(todayTs.getTime());
                        t.setHours(d.getHours(), d.getMinutes(), 0, 0);
                        return fmt(t);
                    };
                    var clampD = function (dStr) {
                        var d = toDate(dStr);
                        if (!d) return '';
                        if (d.getTime() < todayTs.getTime()) {
                            d = new Date(todayTs.getTime());
                        }
                        var pad = function (x) { return x < 10 ? '0' + x : '' + x; };
                        return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
                    };
                    var isRepair = (p.type === 'repair');
                    var typeTitleMap = { overtime: '加班申请', trip: '出差申请', leave: '请假申请', repair: '补卡申请', regular: '转正申请', resignation: '离职申请', reimburse: '报销申请' };
                    this.form.title = typeTitleMap[p.type] || '申请';
                    this.form.reason = raw.reason || '';
                    var isSpan = (p.type === 'trip' || p.type === 'leave');
                    var rawS = toDate(raw.startTime);
                    var rawE = toDate(raw.endTime);
                    var sStr = '';
                    var eStr = '';
                    if (isSpan && rawS && rawE && rawS.getTime() >= todayTs.getTime()) {
                        /* 跨天的出差/请假、且还没开始：起止时间原样保留，不能压成今天一天 */
                        sStr = fmt(rawS);
                        eStr = fmt(rawE);
                    } else if (isSpan && rawS && rawE) {
                        /* 已经过去或已开始：整段平移到今天，天数保持不变 */
                        var shiftMs = todayTs.getTime() - new Date(rawS.getFullYear(), rawS.getMonth(), rawS.getDate()).getTime();
                        sStr = fmt(new Date(rawS.getTime() + shiftMs));
                        eStr = fmt(new Date(rawE.getTime() + shiftMs));
                    } else {
                        sStr = clampDt(raw.startTime, 9, 0);
                        eStr = clampDt(raw.endTime, 17, 0);
                        if (sStr && eStr && new Date(eStr).getTime() <= new Date(sStr).getTime()) {
                            var sd = new Date(sStr); sd.setHours(sd.getHours() + 8);
                            eStr = fmt(sd);
                        }
                    }
                    this.form.startTime = sStr;
                    this.form.endTime = eStr;
                    this.drawer.title = '重新提交' + (typeTitleMap[p.type] || '申请');
                    this.drawer.sub = '该申请被驳回，修改后可再次提交审批';
                    /* 时间已经变了：加班时长必须按新时间重算，不能沿用被驳回那条的旧值 */
                    this._recalcOvertimeHours();
                    this.form.overtimeLocation = raw.overtimeLocation || '';
                    this.form.destination = raw.destination || '';
                    this.form.transportType = raw.transportType || '高铁';
                    this.form.hotelFee = raw.hotelFee != null && raw.hotelFee !== '' ? this.roundFee(raw.hotelFee) : '0.00';
                    this.form.transportFee = raw.transportFee != null && raw.transportFee !== '' ? this.roundFee(raw.transportFee) : '0.00';
                    this.form.leaveType = raw.leaveType || '事假';
                    this.form.totalDay = '';
                    this.form.workDay = '';
                    this._recalcDays();
                    if (p.type === 'leave') this.form.workDay = this.form.totalDay;
                    this.form.clockType = raw.clockType || 'IN';
                    this.form.targetClockTime = isRepair ? (function () {
                        var d = toDate(raw.targetClockTime); if (!d) return '';
                        var pad = function (x) { return x < 10 ? '0' + x : '' + x; };
                        return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + 'T' + pad(d.getHours()) + ':' + pad(d.getMinutes());
                    })() : clampDt(raw.targetClockTime, false);
                    this.form.repairDate = isRepair ? (function () {
                        var d = toDate(raw.targetClockTime); if (!d) return '';
                        var pad = function (x) { return x < 10 ? '0' + x : '' + x; };
                        return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
                    })() : clampD(raw.targetClockTime);
                    this.form.resignType = raw.resignType || '主动辞职';
                    this.form.applyDate = clampD(raw.applyDate);
                    this.form.expectLeaveDate = clampD(raw.expectLeaveDate);
                    this.form.expectDate = clampD(raw.expectDate);
                    this.form.selfReview = raw.selfReview || '';
                } else if (p.kind === 'pending') {
                    this.applyTab = p.type;
                    this.go('apply');
                    var self = this;
                    var tryOpen = function () {
                        var tabRows = self.rowsOf(p.type);
                        var found = (tabRows || []).find(function (r) {
                            return String(r.id) === String(p.raw && p.raw.id);
                        });
                        if (found) {
                            self.openDetail(self.decorateRow(found));
                            return true;
                        }
                        return false;
                    };
                    if (!tryOpen()) setTimeout(tryOpen, 400);
                } else {
                    this.go('apply');
                }
            },

            handlePendingSee: function () {
                var p = this.curPending;
                if (!p) { this.go('apply'); return; }
                if (p.kind === 'clock-in') {
                    this.snoozeClockSlot(this.openingSlot);
                    this.pendingIdx = 0;
                    return;
                }
                if (p.kind === 'clock') {
                    this.go('attendance');
                    return;
                }
                this.applyTab = p.type;
                this.go('apply');
                if (p.raw && p.raw.id) {
                    var self = this;
                    var tryOpen = function () {
                        var tabRows = self.rowsOf(p.type);
                        var found = (tabRows || []).find(function (r) {
                            return String(r.id) === String(p.raw && p.raw.id);
                        });
                        if (found) {
                            self.openDetail(self.decorateRow(found));
                            return true;
                        }
                        return false;
                    };
                    if (!tryOpen()) setTimeout(tryOpen, 400);
                }
            },

            closeAskLater: function () {
                var self = this;
                setTimeout(function () { self.askOpen = false; }, 140);
            },
            askRun: function (q) {
                this.askOpen = false;
                this.askText = '';
                if (q.go === 'apply' && q.tab) this.applyTab = q.tab;
                this.go(q.go);
                var answer = '';
                if (q.go === 'attendance') {
                    var dn = this.clockDoneCount || 0;
                    answer = dn > 0 ? ('今天已打 ' + dn + '/4 次卡') : '今天还没打卡，现在就可以打';
                } else if (q.q.indexOf('加班') >= 0) {
                    answer = '本月加班 ' + this.overtimeHoursText + ' 小时';
                } else if (q.q.indexOf('审批') >= 0) {
                    var n = this.allApplies().filter(function (a) { return a.st.code === 'pending'; }).length;
                    answer = n ? (n + ' 条申请正在审批中') : '目前没有待审批的申请';
                } else if (q.q.indexOf('部门') >= 0 || q.q.indexOf('岗位') >= 0 || q.q.indexOf('公司') >= 0) {
                    answer = '和序公司 · ' + (this.me.deptName || '未分配部门') + ' · ' + (this.me.postName || '未分配岗位');
                } else if (q.q.indexOf('出差') >= 0) {
                    answer = '已打开出差申请';
                } else if (q.q.indexOf('补卡') >= 0) {
                    answer = '已打开补卡申请';
                } else {
                    answer = '好的，正在为你跳转…';
                }
                this.toast(answer, 'ok');
            },
            askRunText: function () {
                var text = (this.askText || '').trim();
                if (!text) return;
                this.askOpen = false;
                var lower = text.toLowerCase();
                var self = this;

                // 1. 直接操作：不需要 AI，立即执行
                var hintWords = ['哪里', '在哪', '在哪儿', '怎么', '如何', '哪找', '哪里找', '位置', '地方', '入口'];
                var isHint = hintWords.some(function (w) { return lower.indexOf(w) >= 0; });

                if (lower.indexOf('退出') >= 0 || lower.indexOf('登出') >= 0 || lower.indexOf('注销') >= 0) {
                    if (!isHint) { this.logout(); return; }
                }
                if (lower.indexOf('消息') >= 0 || lower.indexOf('待办') >= 0) {
                    if (!isHint) { this.openMessages(); return; }
                }

                // 2. 交给对话框：流式回答；不再塞 toast，也不自动跳页面
                this.askLoading = false;
                this.openAi(text);
            },

            /* 上下文就是钱：一行一个事实，能省的修饰全省，但数据一项不少 */
            /* 上下文就是钱：一行一个事实，能省的修饰全省，但数据一项不少 */
            _buildAiContext: function () {
                var m = this.me || {};
                var pad2 = function (x) { return x < 10 ? '0' + x : '' + x; };
                var now = new Date();
                var wd = ['日', '一', '二', '三', '四', '五', '六'][now.getDay()];
                var todayStr = ymd(now);
                var L = [];

                /* 日历：只给特殊日建记录，普通周末得按星期兜底 */
                var calByDate = {};
                (this.aiCalRecords || []).forEach(function (r) { if (r && r.calendarDate) calByDate[String(r.calendarDate).slice(0, 10)] = r; });
                (this.calRecords || []).forEach(function (r) { if (r && r.calendarDate) calByDate[String(r.calendarDate).slice(0, 10)] = r; });
                var shiftMap = this.calShifts || {};
                var todayRec = calByDate[todayStr];
                var todayShift = shiftMap[todayStr];

                /* 在途出差/请假：已通过且今天落在起止日之间，这时候催人打卡就是纯添乱 */
                var onTrip = [], onLeave = [];
                var today0 = new Date(now.getFullYear(), now.getMonth(), now.getDate());
                var applies = this.allApplies ? this.allApplies() : [];
                applies.forEach(function (a) {
                    if (!a || !a.st || a.st.code !== 'pass') return;
                    if (a.type !== 'trip' && a.type !== 'leave') return;
                    var r = a.raw || {};
                    var s0 = toDate(r.startTime), e0 = toDate(r.endTime);
                    if (!s0) return;
                    if (!e0) e0 = s0;
                    var sd = new Date(s0.getFullYear(), s0.getMonth(), s0.getDate());
                    var ed = new Date(e0.getFullYear(), e0.getMonth(), e0.getDate());
                    if (today0 < sd || today0 > ed) return;
                    var txt = md(sd) + '~' + md(ed) + (r.destination ? ' ' + r.destination : '') +
                        (r.leaveType ? ' ' + r.leaveType : '');
                    (a.type === 'trip' ? onTrip : onLeave).push(txt);
                });

                /* 今天到底要不要打卡：休息/节假日/出差/请假都不该催 */
                var offWhy = '';
                if (todayRec) {
                    var tp0 = Number(todayRec.type);
                    if (tp0 === 0) offWhy = '休息日' + (todayRec.remark ? '(' + todayRec.remark + ')' : '');
                    else if (tp0 === 2) offWhy = '节假日' + (todayRec.remark ? '(' + todayRec.remark + ')' : '');
                } else if (todayShift && todayShift.rest) {
                    offWhy = '排班休息';
                } else if (!todayShift && !this.schedule && (now.getDay() === 0 || now.getDay() === 6)) {
                    offWhy = '周末';
                }
                if (onTrip.length) offWhy = '出差中(' + onTrip.join('；') + ')，免打卡';
                else if (onLeave.length) offWhy = '请假中(' + onLeave.join('；') + ')，免打卡';

                L.push('【现在】' + todayStr + ' ' + pad2(now.getHours()) + ':' + pad2(now.getMinutes()) + ' 周' + wd);
                var statusTxt = (m.status === 1 || m.status === '1') ? '在职' : (m.status != null ? String(m.status) : '-');
                L.push('【用户】' + (m.realName || m.username || '匿名') + '｜工号' + (m.empNo || '-') + '｜' +
                    (m.deptName || '-') + '·' + (m.postName || '-') + '｜入职' + (m.hireDate || '-') +
                    '｜转正' + (m.formalDate || '-') + '｜' + statusTxt +
                    '｜手机' + (m.phone || '-') + '｜邮箱' + (m.email || '-'));
                L.push('【公司】和序（本系统是和序公司内部 HR 员工门户；被问公司/单位叫什么，直接答和序，不要说成系统名）');
                /* 本人部门：路径、上级、负责人、人数；负责人/电话后端只给本人部门，别部门为 null */
                var myDept = this.deptById(m.deptId);
                var deptPath = [], parentDept = null, guard = 0, curDept = myDept;
                while (curDept && guard < 20) {
                    deptPath.unshift(curDept.deptName);
                    parentDept = curDept.parentId ? this.deptById(curDept.parentId) : null;
                    curDept = parentDept; guard++;
                }
                var myStat = this.deptStat[String(m.deptId)] || {};
                var deptBits = [];
                if (deptPath.length) deptBits.push('路径' + deptPath.join('/'));
                if (parentDept) deptBits.push('上级' + parentDept.deptName);
                if (myStat.leaderName) deptBits.push('负责人' + myStat.leaderName);
                if (myStat.leaderPhone) deptBits.push('负责人电话' + myStat.leaderPhone);
                if (myStat.headcount !== null && myStat.headcount !== undefined) deptBits.push('在职' + myStat.headcount + '人');
                L.push('【本部门】' + (deptBits.length ? deptBits.join('｜') : (m.deptName || '-')));
                var otherDepts = (this.depts || []).filter(function (d) { return String(d.id) !== String(m.deptId); }).map(function (d) {
                    var s = this.deptStat[String(d.id)] || {};
                    return d.deptName + '(在职' + (s.headcount !== null && s.headcount !== undefined ? s.headcount : 0) + '人)';
                }, this);
                L.push('【其他部门】' + (otherDepts.length ? otherDepts.join('、') : '无'));
                if (this.aiMem && this.aiMem.length) {
                    L.push('【关于我】' + this.aiMem.map(function (x) { return x.content; }).join('；'));
                }

                /* 班次与打卡窗口，非打卡时段不许说"快去打卡" */
                var sch = this.schedule;
                var slotTxt = '';
                if (sch && sch.startTime && sch.endTime) {
                    var slot = this.currentSlot;
                    slotTxt = sch.startTime + '-' + sch.endTime + ' 午休' + (sch.lunchStart || '12:00') + '-' + (sch.lunchEnd || '13:30') +
                        '｜' + (slot === 'closed' ? '现在不在打卡时段' : '现在可打卡(' +
                            ({ IN1: '上午上班', OUT1: '午休下班', IN2: '下午上班', OUT2: '傍晚下班' }[slot] || '') + ')');
                } else if (!offWhy) {
                    slotTxt = '今天没有排班记录';
                }
                L.push('【今日班次】' + (offWhy ? offWhy : slotTxt));
                L.push('【打卡规则】一天四次打卡：上班卡、午休下班卡、午休上班卡、下班卡，不能理解成只打上下班两次；四段窗口：' +
                    CLOCK_WINDOWS.map(function (w) { return w.label + ' ' + w.start + '–' + w.end; }).join('、'));

                var doneN = this.clockDoneCount;
                var missed = this.missedLabels;
                var t = '未打卡';
                if (offWhy) {
                    t = '未打卡(' + offWhy + '，正常)';
                } else if (this.todayLogs.length) {
                    t = '已打 ' + doneN + '/4 次';
                    if (missed) t += '，还缺' + missed;
                    var nx = this.nextOpenSlot;
                    if (nx) t += '，下一张是' + nx.label + '(' + nx.startText + '–' + nx.endText + ')';
                }
                L.push('【今日打卡】' + t);

                var dwc = (this.monthDays || []).filter(function (d) { return d && d.workHours > 0; }).length;
                L.push('【本月考勤】打卡' + (this.monthDays || []).length + '天/出勤' + dwc + '天/应出勤' +
                    this.shouldDays + '天｜迟到' + this.lateCount + '次 早退' + this.earlyCount + '次｜日均' + this.avgHours + 'h');

                var abn = (this.monthDays || []).filter(function (d) { return d && (d.lateMin > 0 || d.earlyMin > 0); })
                    .sort(function (a, b) { return (a.day || 0) - (b.day || 0); }).slice(0, 8);
                var det = [];
                abn.forEach(function (d) {
                    if (d.lateMin > 0) det.push(d.date + '迟到' + d.lateMin + '分');
                    if (d.earlyMin > 0) det.push(d.date + '早退' + d.earlyMin + '分');
                });
                L.push('【本月异常】' + (det.length ? det.join('；') : '无'));

                if (this.histAtt && this.histAtt.length) {
                    L.push('【近两月】' + this.histAtt.map(function (h) {
                        return String(h.label).replace(' 月', '月') + '打卡' + h.days + '天(迟' + h.late + '退' + h.early + ')';
                    }).join('；'));
                }

                var pending = applies.filter(function (a) { return a.st.code === 'pending'; }).length;
                var tripTxt = onTrip.length ? '出差中' + onTrip.join('；') : '未出差';
                var leaveTxt = onLeave.length ? '请假中' + onLeave.join('；') : '未请假';
                L.push('【在途】' + tripTxt + '｜' + leaveTxt + '｜加班' + (this.overtimeHoursText || '0') +
                    'h｜待审批' + pending + '条｜未读' + (this.msgUnread || 0) + '条');

                /* 申请明细：只给"待审批几条"会让它答不出"我通过几条、驳回几条" */
                var TYPE_CN = { overtime: '加班', trip: '出差', leave: '请假', repair: '补卡', regular: '转正', resignation: '离职' };
                var ST_CN = { pass: '通过', pending: '待批', reject: '驳回', cancel: '撤回', other: '其他' };
                var groups = {};
                applies.forEach(function (a) {
                    var g = groups[a.type] || (groups[a.type] = { n: 0, st: {}, items: [] });
                    g.n++;
                    g.st[a.st.code] = (g.st[a.st.code] || 0) + 1;
                    var r = a.raw || {};
                    var s0 = toDate(r.startTime), e0 = toDate(r.endTime);
                    var when = s0 ? (md(s0) + (e0 && ymd(e0) !== ymd(s0) ? '~' + md(e0) : '')) : '';
                    g.items.push({
                        when: when,
                        label: String(r.destination || r.title || '').slice(0, 10),
                        st: a.st.text,
                        id: r.id,
                        rmb: r.reimburseStatus,
                        at: a.at || 0
                    });
                });
                var applyLines = [];
                ['trip', 'leave', 'overtime', 'repair', 'regular', 'resignation'].forEach(function (tp) {
                    var g = groups[tp];
                    if (!g) return;
                    var stTxt = Object.keys(g.st).map(function (k) { return (ST_CN[k] || k) + g.st[k]; }).join('/');
                    var items = g.items.sort(function (a, b) { return b.at - a.at; }).slice(0, 4).map(function (it) {
                        var one = (it.when ? it.when + ' ' : '') + (it.label ? it.label + ' ' : '') + it.st;
                        /* 出差带上单号和报销状态，不然它答不出"哪条能报销" */
                        if (tp === 'trip' && it.id) one += ' #' + it.id + ' ' + (it.rmb || '未提交');
                        return one;
                    }).join('；');
                    applyLines.push(TYPE_CN[tp] + g.n + '(' + stTxt + ')' + (items ? '：' + items : ''));
                });
                L.push('【我的申请】' + (applyLines.length ? applyLines.join('｜') : '无提交记录'));

                var wkName = ['日', '一', '二', '三', '四', '五', '六'];
                var restList = [], adjustList = [];
                for (var k = 0; k < 21; k++) {
                    var dd = new Date(now.getFullYear(), now.getMonth(), now.getDate() + k);
                    var key = ymd(dd);
                    var rec = calByDate[key];
                    var sr = shiftMap[key];
                    var tp;
                    if (rec) tp = Number(rec.type);
                    else if (sr && sr.rest) tp = 0;
                    else if (sr && sr.startTime) tp = 1;
                    else tp = (dd.getDay() === 0 || dd.getDay() === 6) ? 0 : 1;
                    var tag = md(dd) + '周' + wkName[dd.getDay()];
                    if (tp === 2) restList.push(tag + '(' + (rec && rec.remark ? rec.remark : '节假日') + ')');
                    else if (tp === 0) restList.push(tag);
                    else if (tp === 3) adjustList.push(tag);
                }
                L.push('【未来三周休息】' + (restList.length ? restList.slice(0, 10).join('、') : '无') +
                    (adjustList.length ? '｜调休上班：' + adjustList.join('、') : ''));

                L.push('【当前页】' + this.page);
                L.push('【页面】左竖栏(屏幕最左，自上而下)：工作台/我的申请/我的考勤/组织架构/我的资料/消息中心(信封+红点)；' +
                    '顶部=问候+搜索框；工作台=今日打卡卡片(中间大圆按钮"上班打卡/下班打卡")+考勤与排班；' +
                    '我的申请=tab 切 加班/请假/出差/补卡/离职，右上角新建，已通过的出差行右侧有「报销」按钮；' +
                    '请假详情里病假可传「医院诊断证明」(审批中可随时补传不影响审批，驳回后入口关闭，要重新提交一条)；我的考勤=月度明细+迟到早退统计；' +
                    '消息中心=点信封后右侧滑出抽屉，公告也在这里。禁止臆造"底部导航""右上角菜单"，结构里没写的就说描述不了');
                L.push('【可用】home/attendance/apply(overtime|leave|trip|repair|regular|resignation)/profile/org/messages');
                return L.join('\n');
            },
            /* 只把回答显示在对话框里。之前会根据回答里出现的「考勤/申请」等词强行 go 到别的页面，
               所以问一句「你好」也会乱跳，这段逻辑已经删掉 */
            _showAiReply: function (reply) {
                this.openAiPanel();
                this.aiMsgs.push({ role: 'ai', text: reply, streaming: false });
                this.scrollAi();
            },

            _askFallback: function (text, lower, isHint) {
                var go = null, answer = '';
                if (lower.indexOf('首页') >= 0 || lower.indexOf('主页') >= 0) {
                    go = 'home'; answer = '已回到首页';
                } else if (lower.indexOf('组织') >= 0 || lower.indexOf('架构') >= 0 || lower.indexOf('团队') >= 0) {
                    go = 'org'; answer = '已打开组织架构';
                } else if (lower.indexOf('打卡') >= 0 || lower.indexOf('考勤') >= 0 || lower.indexOf('签到') >= 0) {
                    go = 'attendance';
                    var fdn = this.clockDoneCount || 0;
                    answer = fdn > 0 ? ('今天已打 ' + fdn + '/4 次卡') : '今天还没打卡，现在就可以打';
                } else if (lower.indexOf('补卡') >= 0 || lower.indexOf('漏打卡') >= 0) {
                    this.applyTab = 'repair'; go = 'apply'; answer = '已打开补卡申请';
                } else if (lower.indexOf('加班') >= 0) {
                    this.applyTab = 'overtime'; go = 'apply';
                    answer = '本月加班 ' + (this.overtimeHoursText || '0') + ' 小时';
                } else if (lower.indexOf('请假') >= 0) {
                    this.applyTab = 'leave'; go = 'apply'; answer = '已打开请假申请';
                } else if (lower.indexOf('出差') >= 0) {
                    this.applyTab = 'trip'; go = 'apply'; answer = '已打开出差申请';
                } else if (lower.indexOf('转正') >= 0) {
                    this.applyTab = 'regular'; go = 'apply'; answer = '已打开转正申请';
                } else if (lower.indexOf('离职') >= 0 || lower.indexOf('辞职') >= 0) {
                    this.applyTab = 'resignation'; go = 'apply'; answer = '已打开离职申请';
                } else if (lower.indexOf('申请') >= 0 || lower.indexOf('审批') >= 0) {
                    this.applyTab = 'overtime'; go = 'apply';
                    var n = this.allApplies().filter(function (a) { return a.st.code === 'pending'; }).length;
                    answer = n ? (n + ' 条申请正在审批中') : '目前没有待审批的申请';
                } else if (lower.indexOf('个人') >= 0 || lower.indexOf('部门') >= 0 || lower.indexOf('岗位') >= 0 || lower.indexOf('公司') >= 0 || lower.indexOf('资料') >= 0 || lower.indexOf('我是谁') >= 0) {
                    go = 'profile';
                    answer = '和序公司 · ' + (this.me.deptName || '未分配部门') + ' · ' + (this.me.postName || '未分配岗位');
                } else if (lower.indexOf('日历') >= 0 || lower.indexOf('假日') >= 0 || lower.indexOf('放假') >= 0 || lower.indexOf('排班') >= 0 || lower.indexOf('休息') >= 0) {
                    go = 'attendance'; answer = '已打开考勤日历';
                } else {
                    this.toast('没找到这个功能，点下方卡片直接办理', 'err');
                    return;
                }
                this.askText = '';
                if (go) this.go(go);
                if (answer) this.toast(answer, 'ok');
            },

            /* ---------- AI 对话框 ---------- */
            openAiPanel: function () {
                if (!this.aiVisible) return;
                this.aiOpen = true;
                this.aiCur = API.aiSessionId(false);
                this.loadAiMemory();
                this.scrollAi();
            },

            /* 按住标题栏拖动浮窗：只是位置变了，不影响里面任何交互 */
            aiDragStart: function (e) {
                if (e.button !== 0) return;
                var panel = e.currentTarget.parentNode;             // .ai-panel
                var rect = panel.getBoundingClientRect();
                var self = this;
                var dx = e.clientX - rect.left;
                var dy = e.clientY - rect.top;
                var w = rect.width, h = rect.height;

                function move(ev) {
                    var x = ev.clientX - dx;
                    var y = ev.clientY - dy;
                    /* 至少留 80px 在屏幕里，别拖出去抓不回来 */
                    x = Math.min(Math.max(x, 80 - w), window.innerWidth - 80);
                    y = Math.min(Math.max(y, 0), window.innerHeight - 40);
                    self.aiPos = { x: Math.round(x), y: Math.round(y) };
                }
                function up() {
                    document.removeEventListener('mousemove', move);
                    document.removeEventListener('mouseup', up);
                    document.body.classList.remove('ai-dragging');
                }
                document.body.classList.add('ai-dragging');
                document.addEventListener('mousemove', move);
                document.addEventListener('mouseup', up);
            },

            /* 长期记忆：进对话框前拉一次，之后每次问答都能带上 */
            loadAiMemory: function () {
                var self = this;
                if (!API.aiMemory) return;
                API.aiMemory().then(function (l) { self.aiMem = l || []; }).catch(function () { });
            },

            /* ---------- 历史会话 ---------- */
            toggleAiHistory: function () {
                this.aiSessOpen = !this.aiSessOpen;
                if (this.aiSessOpen) this.loadSessions();
                else this.scrollAi();
            },

            loadSessions: function () {
                var self = this;
                this.aiCur = API.aiSessionId(false);
                API.aiSessions(20).then(function (l) {
                    /* 后端给的是 2026-12-14T16:01:40，列表里只留"12-14 16:01" */
                    self.aiSessions = (l || []).map(function (s) {
                        var tm = String(s.lastTime || '').replace('T', ' ');
                        s.showTime = tm.length >= 16 ? tm.slice(5, 16) : tm;
                        return s;
                    });
                }).catch(function () { self.aiSessions = []; });
            },

            /* 切到某段历史对话：换 sessionId，再把那段消息捞回来 */
            switchSession: function (s) {
                if (!s || !s.sessionId) return;
                if (s.sessionId === this.aiCur) { this.aiSessOpen = false; return; }
                API.aiUseSession(s.sessionId);
                this.aiCur = s.sessionId;
                this.aiMsgs = [];
                this.aiLoaded = false;
                this.aiSessOpen = false;
                this.loadAiHistory();
            },

            /* 一键清空全部历史：反复拉列表删干净（只删自己的，别人看不到也删不到） */
            clearAiSessions: function () {
                var self = this;
                if (!this.aiSessions.length) return;
                if (!window.confirm('清空全部历史对话？清空就找不回来了')) return;
                var total = 0, rounds = 0;
                function one() {
                    rounds++;
                    return API.aiSessions(200).then(function (list) {
                        list = list || [];
                        if (!list.length) return total;
                        if (rounds > 20) return total;          /* 兜底，别死循环 */
                        return Promise.all(list.map(function (s) {
                            return API.aiDeleteSession(s.sessionId).then(function () { total++; }).catch(function () {});
                        })).then(one);
                    });
                }
                one().then(function () {
                    self.aiSessions = [];
                    self.clearAi();
                    self.toast('历史对话已清空', 'ok');
                }).catch(function () { self.toast('清空失败，过会儿再试', 'warn'); });
            },

            delSession: function (s) {
                var self = this;
                if (!s || !s.sessionId) return;
                if (!window.confirm('删掉这段对话？删了就找不回来了')) return;
                API.aiDeleteSession(s.sessionId).then(function () {
                    self.aiSessions = self.aiSessions.filter(function (x) { return x.sessionId !== s.sessionId; });
                    if (s.sessionId === self.aiCur) {
                        self.clearAi();
                        self.aiCur = API.aiSessionId(false);
                    }
                }).catch(function () { self.toast('删除失败，待会儿再试', 'warn'); });
            },

            /* 从搜索框或示例跳进来时，直接把问题发出去 */
            /* ---------- 右下角桌宠 ---------- */
            /* 点一下开对话框；刚拖完不算点 */
            aiFabClick: function () {
                if (this._fabMoved) { this._fabMoved = false; return; }
                this.aiTipOn = false;
                this.openAi();
            },
            /* 按住能拖到任意位置，位置记在 localStorage */
            aiFabDown: function (e) {
                if (e.button !== 0) return;
                var self = this;
                var el = e.currentTarget;
                var rect = el.getBoundingClientRect();
                var offX = e.clientX - rect.left, offY = e.clientY - rect.top;
                var w = rect.width, h = rect.height;
                var sx = e.clientX, sy = e.clientY;
                var moved = false;

                self.aiFabDrag = true;
                self._fabMoved = false;
                try { el.setPointerCapture(e.pointerId); } catch (err) {}

                function move(ev) {
                    if (!moved && Math.abs(ev.clientX - sx) + Math.abs(ev.clientY - sy) < 5) return;
                    moved = true;
                    self._fabMoved = true;
                    var x = Math.min(Math.max(ev.clientX - offX, 6), window.innerWidth - w - 6);
                    var y = Math.min(Math.max(ev.clientY - offY, 6), window.innerHeight - h - 6);
                    self.aiFabPos = { x: Math.round(x), y: Math.round(y) };
                }
                function up() {
                    document.removeEventListener('pointermove', move);
                    document.removeEventListener('pointerup', up);
                    self.aiFabDrag = false;
                    if (moved) {
                        try { localStorage.setItem('hrm_ai_fab_pos', JSON.stringify(self.aiFabPos)); } catch (err) {}
                        self.aiTipCheck();
                    }
                }
                document.addEventListener('pointermove', move);
                document.addEventListener('pointerup', up);
            },
            /* 鼠标进 5cm 圈：眼珠盯过去；出圈回正 */
            aiFabTrack: function (e) {
                if (this.aiOpen || this.aiFabDrag) {
                    if (this.aiGhost) this.aiGhost = null;
                    return;
                }
                var el = document.querySelector('.ai-fab');
                if (!el) { if (this.aiGhost) this.aiGhost = null; return; }
                var r = el.getBoundingClientRect();
                var cx = r.left + r.width / 2, cy = r.top + r.height / 2;
                var dx = e.clientX - cx, dy = e.clientY - cy;
                var d = Math.sqrt(dx * dx + dy * dy);

                var R = 190;                                  /* 约 5cm，圈外完全不动 */
                if (d > R || d < 2) {
                    if (this.aiGhost) this.aiGhost = null;
                    return;
                }
                var ko = Math.min(Math.max((R - d) / 140, 0.42), 1);
                var tx = Math.round(dx / (d || 1) * 4.0 * ko * 100) / 100;
                var ty = Math.round(dy / (d || 1) * 4.0 * ko * 100) / 100;
                var c = this.aiGhost;
                if (!c || Math.abs(c.x - tx) > 0.08 || Math.abs(c.y - ty) > 0.08) {
                    this.aiGhost = { x: tx, y: ty };
                }
            },
            /* 气泡：× 关掉 */
            aiTipClose: function () { this.aiTipOn = false; },
            /* 桌宠贴屏幕左边时气泡翻到右侧，别顶出屏幕 */
            aiTipCheck: function () {
                var el = document.querySelector('.ai-fab');
                if (!el) return;
                this.aiTipFlip = el.getBoundingClientRect().left < 250;
            },

            openAi: function (q) {
                if (!this.aiVisible) return;
                var reopening = !this.aiOpen;
                this.aiOpen = true;
                this.loadAiMemory();
                if (!(this.calRecords && this.calRecords.length) && this.loadCalendar) {
                    try { this.loadCalendar(); } catch (e) { /* 日历拿不到不影响问答 */ }
                }
                /* 每次点开都从新会话开始；聊过的旧对话仍在历史列表里，随时能翻回去 */
                if (reopening) this.clearAi();
                if (q) { this.sendAi(q); return; }
                this.scrollAi();
            },

            /* 从会话表里把这段对话捞回来，刷新页面也不丢 */
            loadAiHistory: function () {
                var self = this;
                if (this.aiLoaded || this.aiMsgs.length) { this.aiLoaded = true; return; }
                this.aiLoaded = true;
                API.aiHistory().then(function (rows) {
                    if (!rows || !rows.length) return;
                    self.aiMsgs = rows.map(function (r) {
                        return { role: r.role === 'user' ? 'user' : 'ai', text: self._cleanUiWords(r.text), streaming: false };
                    });
                    self.scrollAi();
                }).catch(function () { /* 拉不到就算了，不影响新对话 */ });
            },

            /* 新对话 = 换一个 sessionId，旧的那段仍留在库里 */
            clearAi: function () {
                this.aiMsgs = [];
                this.aiInput = '';
                this.aiLoaded = true;
                if (API.aiSessionId) API.aiSessionId(true);
                this.aiCur = API.aiSessionId(false);
                this.aiSessOpen = false;
            },

            /* 每次追加内容都把滚动条压到底，不然流式输出会跑到看不见的地方 */
            scrollAi: function () {
                var self = this;
                this.$nextTick(function () {
                    var el = self.$refs.aiBody;
                    if (el) el.scrollTop = el.scrollHeight;
                });
            },

            sendAi: function (text) {
                var self = this;
                var q = String((text === undefined || text === null) ? this.aiInput : text).trim();
                if (!q || this.aiBusy) return;

                this.aiInput = '';
                this.aiMsgs.push({ role: 'user', text: q });
                var idx = this.aiMsgs.length;                       // 助手那条消息的下标
                this.aiMsgs.push({ role: 'ai', text: '', streaming: true });
                this.aiBusy = true;
                this.scrollAi();

                function finish(errText) {
                    var m = self.aiMsgs[idx];
                    if (m) {
                        m.streaming = false;
                        if (!m.text && errText) m.text = errText;
                    }
                    self.aiBusy = false;
                    self.scrollAi();
                }

                var raw = "";            // 模型原文（可能带 [[ACTION:...]] 指令）
                var acted = false;       // 动作只执行一次

                API.aiStream(q, this._buildAiContext(), {
                    onDelta: function (piece) {
                        var m = self.aiMsgs[idx];
                        if (!m) return;
                        raw += piece;
                        var clean = self._cleanUiWords(self._stripAction(raw));
                        if (clean) m.text = clean;                   // 别用空值冲掉兜底提示
                        self.scrollAi();
                        if (!acted) {
                            var act = self._extractAction(raw);
                            if (act) { acted = true; self._runAiAction(act); }
                        }
                    },
                    onError: function () {
                        finish(self._localAnswer(q.toLowerCase()) || '我这边暂时没连上模型，试着问「打卡、加班、请假」。');
                    },
                    onDone: function () { finish(); }
                }).catch(function () {
                    finish(self._localAnswer(q.toLowerCase()) || '网络或模型出了点问题，稍后再试。');
                });
            },

            /* 把回答里的动作指令剥掉，只留给人看的话 */
            _stripAction: function (raw) {
                return String(raw || '')
                    .replace(/\[\[ACTION:[\s\S]*?\]\]/g, '')
                    .replace(/\[\[ACTION:[\s\S]*$/, '')      // 还没吐完的标记也先藏住
                    .replace(/\s+$/, '');
            },

            /* 模型偶尔漏出英文界面词，换成中文，界面上不冒英文 */
            _cleanUiWords: function (s) {
                return String(s || '')
                    .replace(/\btab\b/gi, '页签')
                    .replace(/\bbutton\b/gi, '按钮')
                    .replace(/\bmenu\b/gi, '菜单')
                    .replace(/\bentry\b/gi, '入口')
                    .replace(/\bpage\b/gi, '页面');
            },

            /* 取最后一个动作指令并解析 */
            _extractAction: function (raw) {
                var re = /\[\[ACTION:([\s\S]*?)\]\]/g, m, last = null;
                var s = String(raw || '');
                while ((m = re.exec(s)) !== null) last = m[1];
                if (!last) return null;
                try { return JSON.parse(last); } catch (e) { return null; }
            },

            /* 真正执行：跳页 / 打开申请抽屉 + 预填表单。提交仍然要用户自己点 */
            _runAiAction: function (a) {
                if (!a) return;
                var names = { overtime: '加班', leave: '请假', trip: '出差', repair: '补卡', regular: '转正', resignation: '离职' };
                var pages = { home: '首页', attendance: '考勤', apply: '申请中心', profile: '个人信息', org: '组织架构', messages: '消息中心' };
                /* 带 reimburse 时 tab 只是"切到出差列表"，不能再当新建表单打开 */
                var type = a.reimburse ? null : (a.create || a.tab);
                var note = '';

                if (a.go === 'messages') {
                    this.openMessages();                      // 消息中心是抽屉，不是路由页面
                } else if (a.go) {
                    this.go(a.go);
                }

                /* 记住偏好：模型吐出 remember 就落库，下次问答靠上下文带回来 */
                if (a.remember) {
                    var self0 = this;
                    API.aiRemember(a.remember).then(function () { self0.loadAiMemory(); })
                        .catch(function () { self0.toast('没记住，待会儿再说一次', 'warn'); });
                }

                if (type && names[type]) {
                    this.applyTab = type;
                    this.openCreate(type);                    // 抽屉打开并初始化表单
                    var f = this.form, p = a.prefill || {};
                    Object.keys(p).forEach(function (k) {
                        if (p[k] !== undefined && p[k] !== null && p[k] !== '') f[k] = p[k];
                    });
                    note = '已帮你打开' + names[type] + '表单' + (Object.keys(p).length ? '并填好了内容' : '') + '，确认后点提交。';
                } else if (a.go && pages[a.go]) {
                    note = '已帮你打开' + pages[a.go] + '页面。';
                }

                /* 报销：只有审批通过的出差能报，其余交给 openReimburse 里的校验兜底 */
                if (a.reimburse) {
                    var want = String(a.reimburse === true ? 'auto' : a.reimburse).trim();
                    var pool = [];
                    (this.trip || []).forEach(function (r) {
                        var stc = statusOf(r.auditStatus);
                        if (stc.code !== 'pass') return;
                        pool.push({ raw: r, st: stc });
                    });
                    var selfR = this;
                    var hit = null;
                    if (want && want !== 'auto') {
                        /* 点名了某一单就只认它，不能拿别的单子顶包；行程没结束也报不了 */
                        hit = pool.filter(function (x) { return String(x.raw.id) === want && selfR.canReimburse(x); })[0] || null;
                        if (!hit) {
                            note = '这笔出差还没结束（或不是已通过状态），行程结束后才能报销。';
                            this.toast(note, 'warn');
                        }
                    } else {
                        hit = pool.filter(function (x) { return selfR.canReimburse(x); })[0] || null;
                    }
                    if (hit) {
                        this.applyTab = 'trip';
                        this.openReimburse(hit);
                        note = '已帮你打开「出差报销」表单，关联 ' + (hit.raw.destination || '这次出差') +
                            '，填实际费用、传发票，确认后提交。';
                    } else {
                        note = '暂时没有可报销的出差：需先有审批通过且已结束的行程。';
                    }
                }

                /* 模型有时只吐动作、不说人话，这里补一句，别留个空气泡 */
                var last = this.aiMsgs[this.aiMsgs.length - 1];
                if (last && last.role === 'ai' && !String(last.text || '').trim()) last.text = note;
                if (note) this.toast(note, 'ok');
                /* 对话框不自动关：抽屉层级比它高，本来就不会挡着，用户要能看见回答 */
            },

            /* 本地兜底：模型不可用时也能答一句，只认关键词，不乱猜 */
            _localAnswer: function (lower) {
                if (lower.indexOf('加班') >= 0) return '本月加班 ' + (this.overtimeHoursText || '0') + ' 小时。';
                if (lower.indexOf('打卡') >= 0 || lower.indexOf('签到') >= 0) {
                    var dn = this.clockDoneCount;
                    if (!dn) return '今天还没打卡，去考勤页按四个时段打一下。';
                    var miss = this.missedLabels;
                    return '今天已打 ' + dn + '/4 次' + (miss ? '，还缺' + miss : '，四次卡都打齐了') + '。';
                }
                if (lower.indexOf('补卡') >= 0 || lower.indexOf('漏打卡') >= 0) return '补卡去「申请中心 → 补卡」，选日期和时段。';
                if (lower.indexOf('请假') >= 0) return '请假去「申请中心 → 请假」，填假别和时间，提交后走审批。';
                if (lower.indexOf('出差') >= 0) return '出差去「申请中心 → 出差」，填行程和天数。';
                return '';
            },

            /* ---------- 启动 ---------- */
            boot: function () {
                var token = sessionStorage.getItem(API.TOKEN_KEY || 'token');
                if (!token) { this.toLogin(); return; }
                if (API.tokenExpired && API.tokenExpired(token)) {
                    this.toast('登录已过期，正在跳转…', 'err');
                    this.toLogin();
                    return;
                }
                var payload = API.decodeToken(token) || {};
                // 页面一打开就先把定位拿好，点打卡时直接用缓存，不用现找（首次点击会快很多）
                if (navigator.geolocation) {
                    navigator.geolocation.getCurrentPosition(function () {}, function () {}, { timeout: 3000, maximumAge: 600000 });
                }
                this.userId = payload.userId || sessionStorage.getItem('userId');
                if (!this.userId) { this.toLogin(); return; }
                /* 按当前账号加载本轮已处理公告，避免上一账号的本地记录串到本账号 */
                this.loadNoticeHandled();

                // 管理角色（admin/hr/leader）不允许进入员工门户
                var roleKey = payload.roleKey || sessionStorage.getItem('roleKey') || '';
                var roleArr = String(roleKey).split(',').map(function (r) { return r.trim().toLowerCase(); });
                var isAdminSide = roleArr.some(function (r) { return ['admin', 'hr', 'leader'].indexOf(r) >= 0; });
                if (isAdminSide) {
                    try {
                        sessionStorage.removeItem('token');
                        sessionStorage.removeItem('userId');
                        sessionStorage.removeItem('username');
                        sessionStorage.removeItem('realName');
                        sessionStorage.removeItem('roleKey');
                    } catch (e) { /* ignore */ }
                    this.toLogin();
                    return;
                }

                var hash = (location.hash || '').replace('#/', '').replace('#', '');
                if (['home', 'apply', 'attendance', 'calendar', 'org', 'profile', 'about'].indexOf(hash) >= 0) this.page = hash;

                this.me = {
                    id: this.userId,
                    realName: sessionStorage.getItem('realName') || payload.realName || '',
                    username: sessionStorage.getItem('username') || payload.username || '',
                    /* 头像先用上次缓存的：冷启动 /system/user 要 2~3 秒，
                       等它回来入场动画早就跑完了，点阵只能显示一张没脸的灰圆 */
                    avatar: sessionStorage.getItem('avatar') || ''
                };
                if (this.me.avatar) { try { (new Image()).src = this.me.avatar; } catch (e) { /* ignore */ } }

                this.loadOrg();
                this.loadApplies();
                this.loadAttendance();
                this.loadAiMemory();
                this.loadCalendar();
                this.loadMessages();
                this.loadNoticeCache();
                if (this.page === 'calendar') this.loadCalendar();
                this.connectSSE();

                var self = this;
                document.addEventListener('visibilitychange', function () {
                    if (!document.hidden && self.page === 'attendance') self.loadCalendar();
                });
                document.addEventListener('click', function (e) {
                    var w = e.target.closest('.ask-wrap');
                    if (!w && self.askOpen) self.askOpen = false;
                });
                /* 兜底：停留在考勤页时每 30 秒静默对一次，SSE 万一没到也不会一直看旧数据 */
                setInterval(function () {
                    if (!document.hidden && self.page === 'attendance') self.loadCalendar();
                }, 30000);
                setInterval(function () { self.nowTick = Date.now(); }, 1000);
                /* 非首页时每 10 秒对一次五类申请（首页由下面的 refreshHome 统一负责，避免重复请求） */
                setInterval(function () {
                    if (document.hidden || self.page === 'home') return;
                    self.loadApplies();
                }, 10000);
                /* 停在首页时每 15 秒把「待我处理」重新对一遍（打卡状态 + 五类申请） */
                setInterval(function () {
                    if (!document.hidden && self.page === 'home') self.refreshHome();
                }, 15000);
                /* 兜底轮询：SSE 正常时消息是秒级到的，这里只在断线时补漏，10 秒一次 */
                setInterval(function () { if (!document.hidden) self.loadMessages(); }, 10000);
                /* 连接看门狗：EventSource 静默死掉时浏览器不会报错，这里每 10 秒自检一次 */
                setInterval(function () {
                    if (document.hidden) return;
                    var es = self.msgEventSource;
                    if (!es || es.readyState === 2) self.connectSSE();
                }, 10000);
                /* 切回标签页立刻同步一次，不用等轮询 */
                document.addEventListener('visibilitychange', function () {
                    if (document.hidden) return;
                    self.loadMessages();
                    if (self.page === 'home') self.refreshHome();
                    var es = self.msgEventSource;
                    if (!es || es.readyState === 2) self.connectSSE();
                });

                /* 等用户信息（含头像）与字体都就绪再开始入场，位置才量得准 */
                var started = false;
                var run = function () { self.playIntro(); };
                var start = function () {
                    if (started) return;
                    started = true;
                    if (document.fonts && document.fonts.ready && document.fonts.ready.then) {
                        document.fonts.ready.then(function () { setTimeout(run, 10); });
                        setTimeout(run, 20);
                    } else {
                        run();
                    }
                };
                this.loadUser().then(function () { setTimeout(start, 40); }, start);
                setTimeout(start, 80);

                /* 兜底：入场若因异常没走到收尾，9 秒后强制撤掉遮罩，避免一直灰着
                   （入场本身最长约 5 秒：成形后最多还会等人像 1.6 秒） */
                setTimeout(function () {
                    var app = document.getElementById('app');
                    if (app) app.classList.remove('introing');
                    if (this.introLeaving !== true) this.introLeaving = true;
                }.bind(this), 9000);
            },
            toLogin: function () {
                var self = this;
                setTimeout(function () { location.href = '/pages/login.html'; }, 900);
            },

            /* ---------- 数据加载 ---------- */
            loadUser: function () {
                var self = this;
                return API.userDetail(this.userId).then(function (data) {
                    if (data) {
                        self.me = data;
                        if (data.realName) sessionStorage.setItem('realName', data.realName);
                        if (data.username) sessionStorage.setItem('username', data.username);
                        if (data.avatar) sessionStorage.setItem('avatar', data.avatar);
                    }
                }).catch(function () { /* 静默：保留本地缓存的基本信息 */ });
            },
            loadOrg: function () {
                var self = this;
                /* 负责人、负责人电话、在职人数，一次拉回来 */
                API.deptSummary().then(function (rows) {
                    var map = {};
                    (rows || []).forEach(function (r) {
                        map[String(r.deptId)] = r;
                    });
                    self.deptStat = map;
                }).catch(function () { self.deptStat = {}; });

                API.deptList().then(function (list) {
                    var flat = [];
                    (function walk(arr) {
                        (arr || []).forEach(function (d) {
                            flat.push({
                                id: d.id !== undefined ? d.id : d.deptId,
                                deptName: d.deptName,
                                parentId: d.parentId
                            });
                            if (d.children && d.children.length) walk(d.children);
                        });
                    })(list);
                    self.depts = flat;
                    /* 默认落在自己所在的部门，进来就能看到本部门负责人 */
                    var done = function () { self.loadPostsByDept(self.activeDept); };
                    if (self.activeDept || !flat.length) { done(); return; }
                    var pick = function (mine) {
                        var hit = null;
                        if (mine) {
                            hit = flat.filter(function (d) { return String(d.id) === String(mine); })[0];
                        }
                        var root = flat.filter(function (d) { return !d.parentId || d.parentId === 0; })[0];
                        self.activeDept = (hit || root || flat[0]).id;
                        done();
                    };
                    if (self.me && self.me.deptId) { pick(self.me.deptId); return; }
                    API.userDetail(self.userId).then(function (u) {
                        if (u && u.deptId && self.me) self.me.deptId = u.deptId;
                        pick(u && u.deptId);
                    }).catch(function () { pick(null); });
                }).catch(function () { self.depts = []; });
            },
            loadPostsByDept: function (deptId) {
                var self = this;
                var visited = {};
                function fetchOne(id) {
                    if (!id || visited[id]) { self.posts = []; return; }
                    visited[id] = true;
                    API.postListByDept(id).then(function (list) {
                        if (list && list.length) {
                            self.posts = list.map(function (p) {
                                return { id: p.id !== undefined ? p.id : p.postId, postName: p.postName };
                            });
                            return;
                        }
                        var parent = self.deptById(id);
                        if (parent && parent.parentId) {
                            fetchOne(parent.parentId);
                        } else {
                            self.posts = [];
                        }
                    }).catch(function () { self.posts = []; });
                }
                fetchOne(deptId);
            },
            loadApplies: function () {
                var self = this;
                API.overtimeMine(self.userId).then(function (l) { self.overtime = l || []; }).catch(function () { });
                API.tripMine(self.userId).then(function (l) { self.trip = l || []; }).catch(function () { });
                API.leaveMine(self.userId).then(function (l) { self.leave = l || []; }).catch(function () { });
                API.repairMine(self.userId).then(function (l) { self.repair = l || []; }).catch(function () { });
                API.resignationMine(self.userId).then(function (l) { self.resignation = l || []; }).catch(function () { });
                API.regularMine(self.userId).then(function (l) { self.regular = l || []; }).catch(function () { });
            },
            /* 今日状态：打卡记录 / 今日考勤 / 今日排班（决定「待我处理」里有没有未打卡那条） */
            loadTodayClock: function () {
                var self = this;
                var now = new Date();
                API.attendanceToday(this.userId).then(function (d) { self.todayAtt = d; }).catch(function () { });
                this.loadHistAtt();
                this.loadAiCalendar();
                API.attendanceSchedule(this.userId).then(function (s) { self.schedule = s; }).catch(function () { self.schedule = null; });

                API.clockList(this.userId, ymd(now)).then(function (list) {
                    var logs = (list || []).map(function (l) {
                        var d = toDate(l.clockTime);
                        return {
                            clockType: l.clockType,
                            time: d ? hm(d) : '—',
                            raw: d,
                            location: l.location
                        };
                    }).filter(function (l) { return !!l.raw; })
                        .sort(function (a, b) { return a.raw - b.raw; });

                    /* 已通过的补卡也算今天打过卡。后端审批通过时只重算 attendance 汇总，
                       不会往打卡流水表补写记录，所以这里必须自己叠加上，
                       否则补卡批了首页还在催“今天没有打卡记录”。 */
                    return API.repairMine(self.userId).then(function (repairs) {
                        (repairs || []).forEach(function (r) {
                            if (statusOf(r.auditStatus).code !== 'pass') return;
                            var d = toDate(r.targetClockTime);
                            if (!d || ymd(d) !== ymd(now)) return;
                            var tp = String(r.clockType || 'IN').toUpperCase();
                            var tpTime = hm(d);
                            var tpKey = slotKeyOf(tp, hmToMin(tpTime), self.schedule);
                            /* 按“四段里的哪一段”去重，而不是按 IN/OUT：
                               上午有真卡时，下午的补卡仍然要能叠进来 */
                            var has = logs.some(function (l) {
                                return slotKeyOf(l.clockType, hmToMin(l.time), self.schedule) === tpKey;
                            });
                            if (has) return;
                            logs.push({ clockType: tp, time: tpTime, raw: d, location: '补卡', repair: true });
                        });
                        logs.sort(function (a, b) { return a.raw - b.raw; });
                        self.todayLogs = logs;
                    }).catch(function () { self.todayLogs = logs; });
                }).catch(function () { self.todayLogs = []; });
            },
            /* 首页「待我处理」：实时向后端要一遍（申请 5 类 + 今日打卡） */
            refreshHome: function () {
                if (!this.userId) return;
                this.loadApplies();
                this.loadTodayClock();
            },
            loadAttendance: function () {
                var self = this;
                var now = new Date();
                var start = ymd(new Date(now.getFullYear(), now.getMonth(), 1));
                var end = ymd(now);

                this.loadTodayClock();

                API.attendanceRange(this.userId, start, end).then(function (list) {
                    self.monthDays = (list || []).map(function (a) {
                        var d = toDate(a.clockDate);
                        var hours = num(a.workHours);
                        var late = num(a.lateMinutes);
                        var early = num(a.earlyMinutes);
                        var tone = 'gray', text = '无记录';
                        /* 迟到/早退优先看分数字段：当天缺下班卡工时可能是 0，但仍迟到/早退 */
                        if (late > 0) { tone = 'amber'; text = '迟到'; }
                        else if (early > 0) { tone = 'amber'; text = '早退'; }
                        else if (hours > 0) { tone = 'green'; text = '正常'; }
                        return {
                            date: d ? (md(d) + ' 周' + ['日', '一', '二', '三', '四', '五', '六'][d.getDay()]) : '—',
                            day: d ? d.getDate() : null,
                            hours: hours ? hours.toFixed(1) + ' h' : '—',
                            workHours: hours,
                            lateMin: late,
                            earlyMin: early,
                            late: late ? late + ' 分' : '',
                            early: early ? early + ' 分' : '',
                            status: text,
                            backStatus: a.status || '',
                            tone: tone,
                            remark: a.remark || ''
                        };
                    }).sort(function (a, b) { return b.date.localeCompare(a.date); });
                }).catch(function () { self.monthDays = []; });
            },

            /* 近两个月考勤：问"上个月打了几次卡"时不用再甩"去页面看" */
            loadHistAtt: function () {
                var self = this;
                if (this.histLoaded) return;
                this.histLoaded = true;
                var now = new Date();
                [1, 2].forEach(function (k) {
                    var s = new Date(now.getFullYear(), now.getMonth() - k, 1);
                    var e = new Date(now.getFullYear(), now.getMonth() - k + 1, 0);
                    var label = s.getFullYear() + '-' + (s.getMonth() + 1) + ' 月';
                    API.attendanceRange(self.userId, ymd(s), ymd(e)).then(function (list) {
                        var arr = list || [];
                        var clocked = arr.filter(function (a) { return num(a.workHours) > 0; }).length;
                        var late = arr.filter(function (a) { return num(a.lateMinutes) > 0; }).length;
                        var early = arr.filter(function (a) { return num(a.earlyMinutes) > 0; }).length;
                        self.histAtt.push({ label: label, days: clocked, late: late, early: early });
                        /* 按月份从新到旧排 */
                        self.histAtt.sort(function (a, b) { return a.label < b.label ? 1 : -1; });
                    }).catch(function () { });
                });
            },

            /* 当前月和下个月的工作日历：AI 判断"下次哪天放假"要跨月看，日历页只加载当前月不够用 */
            loadAiCalendar: function () {
                var self = this;
                if (this.aiCalLoaded) return;
                this.aiCalLoaded = true;
                var now = new Date();
                [0, 1].forEach(function (k) {
                    var d = new Date(now.getFullYear(), now.getMonth() + k, 1);
                    var ym = d.getFullYear() + '-' + ('0' + (d.getMonth() + 1)).slice(-2);
                    API.workCalendarMonth(ym).then(function (list) {
                        (list || []).forEach(function (r) {
                            if (r && r.calendarDate) self.aiCalRecords.push(r);
                        });
                    }).catch(function () { });
                });
            },

            pickDay: function (c) {
                if (!c || !c.day || !c.tip) return;
                this.toast(this.calTitle + ' ' + c.day + ' 日 · ' + c.tip, 'ok');
            },
            loadCalendar: function () {
                var self = this;
                if (!self.calMonth) return;
                self.calLoading = true;
                var reqs = [
                    API.workCalendarMonth(self.calMonth).then(function (list) {
                        self.calRecords = (list || []).filter(function (r) { return r && r.calendarDate; });
                    }).catch(function () {
                        self.calRecords = [];
                    })
                ];
                /* 排班一起取：日历只管哪天休，排班才知道几点上班 */
                if (self.userId) {
                    reqs.push(API.scheduleMonth(self.userId, self.calMonth).then(function (list) {
                        var map = {};
                        (list || []).forEach(function (d) { if (d && d.date) map[d.date] = d; });
                        self.calShifts = map;
                    }).catch(function () {
                        self.calShifts = {};
                    }));
                }
                Promise.all(reqs).then(function () {
                    self.calLoading = false;
                });
            },
            shiftCal: function (delta) {
                var p = String(this.calMonth || '').split('-');
                var y = parseInt(p[0], 10), m = parseInt(p[1], 10);
                if (!y || !m) return;
                var d = new Date(y, m - 1 + delta, 1);
                this.calMonth = d.getFullYear() + '-' + pad(d.getMonth() + 1);
                this.loadCalendar();
            },

            /* ---------- 工作日历（只读） ---------- */

            shiftCalendar: function (delta) {
                var p = this.calMonth.split('-');
                var y = Number(p[0]), m = Number(p[1]) + delta;
                if (m < 1) { m = 12; y--; }
                if (m > 12) { m = 1; y++; }
                this.calMonth = y + '-' + pad(m);
                this.loadCalendar();
            },
            calendarThisMonth: function () {
                var n = new Date();
                this.calMonth = n.getFullYear() + '-' + pad(n.getMonth() + 1);
                this.loadCalendar();
            },
            calTypeText: function (t) {
                return { 0: '休息日', 1: '工作日', 2: '法定节假日', 3: '调休工作日' }[t] || '—';
            },
            calTypeTone: function (t) {
                return { 0: 'gray', 1: 'green', 2: 'amber', 3: 'purple' }[t] || 'gray';
            },

            /* ---------- 申请行格式化 ---------- */
            rowsOf: function (type) {
                if (type === 'overtime') return this.overtime;
                if (type === 'trip') return this.trip;
                if (type === 'leave') return this.leave;
                if (type === 'regular') return this.regular;
                if (type === 'resignation') return this.resignation;
                return this.repair;
            },
            decorateRow: function (raw) {
                var type = this.applyTab;
                var st = statusOf(raw.auditStatus);
                var lv = raw.auditLevel;
                var stText = st.text;
                if (st.code === 'pending' && lv && Number(lv) > 1) {
                    stText = '待审批 · 第 ' + lv + ' 级';
                }
                var r = {
                    id: raw.id,
                    raw: raw,
                    st: st,
                    status: stText,
                    tone: st.tone,
                    title: raw.title || '未命名申请',
                    extra: '',
                    range: '—',
                    metric: '—',
                    cancelable: false,
                    reeditable: false
                };

                if (type === 'overtime') {
                    r.range = fmtDT(raw.startTime) + ' → ' + fmtDT(raw.endTime);
                    r.metric = num(raw.overtimeHours) ? num(raw.overtimeHours) + ' h' : '—';
                    r.extra = raw.overtimeLocation || '未填地点';
                    r.cancelable = st.code === 'pending';
                    r.reeditable = st.code === 'pending';
                } else if (type === 'trip') {
                    r.range = fmtDT(raw.startTime) + ' → ' + fmtDT(raw.endTime);
                    r.metric = num(raw.totalDay) ? num(raw.totalDay) + ' 天' : '—';
                    r.extra = (raw.destination || '未填目的地') + ' · ' + (raw.transportType || '—');
                    r.cancelable = st.code === 'pending';
                    r.reeditable = st.code === 'pending';
                    if (st.code === 'pass') {
                        var end = raw.endTime ? (typeof raw.endTime === 'string' ? new Date(raw.endTime.replace(' ', 'T')) : raw.endTime) : null;
                        if (end && !isNaN(end) && end.getTime() < Date.now()) {
                            r.status = '已完成';
                            r.tone = 'gray';
                            r.st.code = 'done';
                        }
                    }
                } else if (type === 'leave') {
                    r.range = fmtDT(raw.startTime) + ' → ' + fmtDT(raw.endTime);
                    r.metric = num(raw.totalDay) ? num(raw.totalDay) + ' 天' : '—';
                    r.extra = raw.leaveType || '未填类型';
                    r.cancelable = st.code === 'pending';
                    r.reeditable = st.code === 'pending';
                } else if (type === 'regular') {
                    r.range = raw.expectDate || '—';
                    r.metric = '转正';
                    r.extra = raw.selfReview || '未填述职说明';
                    r.cancelable = st.code === 'pending';
                    r.reeditable = st.code === 'pending';
                } else if (type === 'resignation') {
                    r.range = raw.expectLeaveDate || '—';
                    r.metric = raw.resignType || '—';
                    r.extra = raw.reason || '未填原因';
                    r.cancelable = st.code === 'pending';
                    r.reeditable = st.code === 'pending';
                } else {
                    var t = toDate(raw.targetClockTime);
                    r.range = t ? (fmtDay(t) + ' ' + hm(t)) : '—';
                    r.metric = raw.clockType === 'OUT' ? '下班补卡' : '上班补卡';
                    r.extra = raw.reason || '未填原因';
                    r.cancelable = st.code === 'pending';
                    r.reeditable = st.code === 'pending';
                }

                var self = this;
                r.timeText = this.timeTextOf(raw, type);
                return r;
            },
            timeTextOf: function (raw, type) {
                var d = toDate(raw.createTime || raw.applyTime);
                if (!d && type === 'repair') d = toDate(raw.targetClockTime);
                return d ? (fmtDT(d)) : '—';
            },
            allApplies: function () {
                var out = [];
                var self = this;
                var pick = function (arr) {
                    if (Array.isArray(arr)) return arr;
                    if (arr && Array.isArray(arr.records)) return arr.records;
                    if (arr && Array.isArray(arr.list)) return arr.list;
                    if (arr && Array.isArray(arr.rows)) return arr.rows;
                    if (arr && Array.isArray(arr.data)) return arr.data;
                    return [];
                };
                var push = function (arr, type) {
                    pick(arr).forEach(function (raw) {
                        var st = statusOf(raw.auditStatus);
                        var d = toDate(raw.createTime || raw.applyTime || raw.startTime || raw.targetClockTime);
                        out.push({
                            raw: raw,
                            type: type,
                            title: raw.title || (type === 'repair' ? '补卡申请' : '未命名申请'),
                            st: st,
                            timeText: d ? (fmtDT(d) + ' · ' + {
                                overtime: '加班', trip: '出差', leave: '请假', repair: '补卡', regular: '转正', resignation: '离职'
                            }[type]) : '—',
                            at: d ? d.getTime() : 0
                        });
                    });
                };
                push(this.overtime, 'overtime');
                push(this.trip, 'trip');
                push(this.leave, 'leave');
                push(this.repair, 'repair');
                push(this.regular, 'regular');
                push(this.resignation, 'resignation');
                out.sort(function (a, b) { return b.at - a.at; });
                var suppressed = this._suppressedRejectIds || [];
                if (suppressed.length) {
                    out = out.filter(function (item) {
                        return suppressed.indexOf(item.raw && item.raw.id) === -1;
                    });
                }
                return out;
            },
            switchApplyTab: function (k) {
                this.applyTab = k;
                this.refreshActiveTab();
            },
            refreshActiveTab: function () {
                var map = { overtime: 'overtime', trip: 'trip', leave: 'leave', repair: 'repair', regular: 'regular', resignation: 'resignation' };
                if (!map[this.applyTab]) this.applyTab = 'overtime';
            },

            /* ---------- 组织架构 ---------- */
            deptById: function (id) {
                if (id === null || id === undefined) return null;
                var hit = this.depts.filter(function (d) { return String(d.id) === String(id); });
                return hit.length ? hit[0] : null;
            },
            childrenOf: function (id) {
                if (id === null || id === undefined) return [];
                return this.depts.filter(function (d) { return String(d.parentId) === String(id); });
            },
            /* 某个部门的在职人数，没数据就当 0 */
            deptHead: function (id) {
                var s = this.deptStat[String(id)];
                return s && s.headcount !== null && s.headcount !== undefined ? s.headcount : 0;
            },
            toggleDept: function (id) {
                this.expanded = Object.assign({}, this.expanded, { [id]: !this.expanded[id] });
            },
            pickDept: function (d) {
                this.activeDept = d.id;
                this.loadPostsByDept(d.id);
                if (d.hasChild) {
                    this.expanded = Object.assign({}, this.expanded, { [d.id]: !this.expanded[d.id] });
                }
            },

            /* ---------- 打卡 ---------- */
            doClock: function () {
                var self = this;
                if (this.clockBusy) {
                    this.toast('正在打卡中，请勿重复点击');
                    return;
                }
                var state = this.clockBtnState;
                if (state === 'done') {
                    this.toast('今天的上下班卡都打过了');
                    return;
                }
                if (state === 'closed') {
                    this.toast(this.inPunchOverdue
                        ? '已超过上班打卡截止时间，不能再打卡，请提交补卡申请'
                        : '当前不在可打卡时段，请按排班时间打卡');
                    return;
                }
                if (state === 'filled') {
                    this.toast('该时段已打卡，请勿重复打卡');
                    return;
                }
                if (state === 'deadline_in') {
                    this.toast('上班卡截止时间已过，无法自行打卡，请提交补卡申请', 'err');
                    return;
                }
                if (state === 'deadline_out') {
                    this.toast('下班卡截止时间已过，无法自行打卡，请提交补卡申请', 'err');
                    return;
                }
                self.clockBusy = true;
                var type = this.currentWindow === 'OUT' ? 'OUT' : 'IN';
                var now = new Date();
                var payload = {
                    userId: Number(this.userId),
                    clockType: type,
                    clockTime: ymdHms(now),
                    source: 'PC'
                };

                function getLoc() {
                    return new Promise(function (resolve) {
                        if (!navigator.geolocation) { resolve(''); return; }
                        navigator.geolocation.getCurrentPosition(
                            function (pos) {
                                resolve({ lng: pos.coords.longitude, lat: pos.coords.latitude });
                            },
                            function () { resolve(''); },
                            { enableHighAccuracy: false, timeout: 500, maximumAge: 600000 }
                        );
                    });
                }
                function reverseGeo(lng, lat) {
                    return fetch('https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=' + lat + '&longitude=' + lng + '&localityLanguage=zh')
                        .then(function (r) { return r.json(); })
                        .then(function (d) {
                            if (d && d.city) {
                                var parts = [];
                                if (d.principalSubdivision) parts.push(d.principalSubdivision);
                                if (d.city) parts.push(d.city);
                                if (d.locality) parts.push(d.locality);
                                return parts.join('');
                            }
                            return null;
                        })
                        .catch(function () { return null; });
                }

                /* 定位和逆地理都可能很慢（GPS 扫描、公网接口），最多各等 400ms，超时就不带地址，别拖慢打卡 */
                function noWait(p, ms) {
                    return Promise.race([p, new Promise(function (r) { setTimeout(function () { r(null); }, ms); })]);
                }

                noWait(getLoc(), 400).then(function (geo) {
                    if (geo && typeof geo === 'object') {
                        noWait(reverseGeo(geo.lng, geo.lat), 400).then(function (addr) {
                            payload.location = addr || ('坐标:' + geo.lat.toFixed(4) + ',' + geo.lng.toFixed(4));
                            sendClock();
                        });
                    } else {
                        payload.location = '';
                        sendClock();
                    }
                });

                function sendClock() {
                    API.attendanceClock(payload).then(function () {
                        self.toast(type === 'IN' ? '上班打卡成功' : '下班打卡成功', 'ok');
                        self.loadAttendance();
                    }).catch(function (e) {
                        self.toast(e.message || '打卡失败，请稍后再试', 'err');
                    }).finally(function () {
                        self.clockBusy = false;
                    });
                }
            },

            /* ---------- 抽屉 ---------- */
            openCreate: function (type) {
                var pad = function (x) { return x < 10 ? '0' + x : '' + x; };
                var todayStr = function () {
                    var n = new Date();
                    return n.getFullYear() + '-' + pad(n.getMonth() + 1) + '-' + pad(n.getDate());
                };
                var map = {
                    overtime: { title: '新建加班申请', sub: '' },
                    trip: { title: '新建出差申请', sub: '支持跨天出差，系统自动计算天数' },
                    leave: { title: '新建请假申请', sub: '固定时段 09:00 - 18:00' },
                    repair: { title: '新建补卡申请', sub: '' },
                    regular: { title: '新建转正申请', sub: '填写拟转正日期与试用期述职' },
                    resignation: { title: '新建离职申请', sub: '填写离职类型与最后工作日' },
                    reimburse: { title: '出差报销', sub: '填写实际费用并上传发票' }
                };
                var m = map[type] || map.overtime;
                var s = todayStr();
                var initStartTime = '';
                var initEndTime = '';
                var initHours = '';
                var initDays = '';
                var initClockTime = '';
                var initRepairDate = '';
                var initApplyDate = '';
                var initExpectDate = '';
                var initRegularDate = '';
                if (type === 'regular') {
                    initRegularDate = s;
                } else if (type === 'overtime') {
                    initStartTime = s + 'T18:00';
                    initEndTime = s + 'T21:00';
                    initHours = 3;
                } else if (type === 'trip') {
                    initStartTime = s + 'T08:00';
                    initEndTime = s + 'T20:00';
                    initDays = 1;
                } else if (type === 'leave') {
                    initStartTime = s + 'T09:00';
                    initEndTime = s + 'T18:00';
                    initDays = 1;
                } else if (type === 'repair') {
                    initRepairDate = s;
                } else if (type === 'resignation') {
                    initApplyDate = s;
                    var now = new Date();
                    var noticeDays = 3;
                    if (this.me && this.me.formalDate) {
                        var fd = new Date(this.me.formalDate);
                        if (fd <= now) noticeDays = 15;
                    }
                    var expectD = new Date(now.getTime() + noticeDays * 86400000);
                    var pad2 = function (x) { return x < 10 ? '0' + x : '' + x; };
                    initExpectDate = expectD.getFullYear() + '-' + pad2(expectD.getMonth() + 1) + '-' + pad2(expectD.getDate());
                }
                this.form = {
                    title: '', reason: '',
                    startTime: initStartTime, endTime: initEndTime,
                    overtimeHours: initHours, overtimeLocation: '',
                    destination: '', transportType: '高铁',
                    hotelFee: '0.00', transportFee: '0.00',
                    totalDay: initDays, workDay: initDays,
                    leaveType: '事假',
                    clockType: 'IN', targetClockTime: initClockTime,
                    repairDate: initRepairDate,
                    resignType: '主动辞职', applyDate: initApplyDate, expectLeaveDate: initExpectDate,
                    expectDate: initRegularDate, selfReview: '',
                    tripApplyId: 0,
                    actualHotelFee: '0.00', actualTransportFee: '0.00', actualMealFee: '0.00', actualOtherFee: '0.00',
                    invoices: [], remark: ''
                };
                this.drawer = { type: type, title: m.title, sub: m.sub };
                /* 补卡：按四段里实际缺的那张卡自动选好时段，用户只要填原因就能提交。
                   必须放到 nextTick —— form.repairDate 的 watch 会在本轮结束后清空 targetClockTime */
                if (type === 'repair') {
                    var vm = this;
                    /* 先按补卡那天取排班，拿到四段真实时间（可能是晚班 14-22）再自动选段 */
                    vm.loadRepairSchedule(vm.form.repairDate, function () {
                        vm.$nextTick(function () {
                            var all = vm.repairSlots; /* Vue3 computed 直接是值，不能加括号调用 */
                            /* 优先已过点的缺卡，其次还没打的段；都已打完就交给用户自己选 */
                            var cand = vm.missedSlots.slice();
                            vm.clockSlots.forEach(function (s) { if (!s.done) cand.push(s); });
                            for (var i = 0; i < cand.length; i++) {
                                var idx = SLOT_ORDER.indexOf(cand[i].key);
                                var slot = all[idx];
                                if (slot && !slot.disabled) {
                                    vm.selectRepairSlot(slot);
                                    vm.drawer.sub = '已为你选中' + slot.label + ' ' + slot.timeText + '，填个原因就能提交';
                                    break;
                                }
                            }
                        });
                    });
                }
                var self = this;
                if (type === 'overtime' || type === 'reedit_overtime' || type === 'trip' || type === 'reedit_trip' || type === 'leave' || type === 'reedit_leave') {
                    this.$nextTick(function () {
                        var inputs = document.querySelectorAll('input[type="datetime-local"]');
                        var todayMinVal = todayStr() + 'T00:00';
                        for (var i = 0; i < inputs.length; i++) {
                            var finalMin = todayMinVal;
                            if (type === 'overtime' || type === 'reedit_overtime') {
                                var now = new Date();
                                var dow = now.getDay();
                                var monday = new Date(now);
                                monday.setDate(now.getDate() - (dow === 0 ? 6 : dow - 1));
                                var friday = new Date(monday);
                                friday.setDate(monday.getDate() + 4);
                                finalMin = monday.getFullYear() + '-' + pad(monday.getMonth() + 1) + '-' + pad(monday.getDate()) + 'T00:00';
                                var weekMax = friday.getFullYear() + '-' + pad(friday.getMonth() + 1) + '-' + pad(friday.getDate()) + 'T23:59';
                                inputs[i].max = weekMax;
                            }
                            inputs[i].min = finalMin;
                            if (inputs[i].value && inputs[i].value < finalMin) {
                                inputs[i].value = finalMin;
                            }
                        }
                    });
                } else if (type === 'resignation' || type === 'reedit_resignation' || type === 'regular' || type === 'reedit_regular') {
                    this.$nextTick(function () {
                        var todayMinVal = todayStr();
                        var dateInputs = document.querySelectorAll('input[type="date"]');
                        for (var i = 0; i < dateInputs.length; i++) {
                            if (dateInputs[i].value && dateInputs[i].value < todayMinVal) {
                                dateInputs[i].value = todayMinVal;
                            }
                        }
                    });
                }
            },
            openDetail: function (row) {
                var raw = row.raw || {};
                var fields = [];
                if (this.applyTab === 'overtime') {
                    fields = [
                        { k: '开始时间', v: fmtDT(raw.startTime) },
                        { k: '结束时间', v: fmtDT(raw.endTime) },
                        { k: '加班时长', v: num(raw.overtimeHours) ? num(raw.overtimeHours) + ' 小时' : '—' },
                        { k: '加班地点', v: raw.overtimeLocation || '—' },
                        { k: '加班原因', v: raw.reason || '—' },
                        { k: '提交时间', v: fmtDT(raw.createTime) }
                    ];
                } else if (this.applyTab === 'trip') {
                    fields = [
                        { k: '目的地', v: raw.destination || '—' },
                        { k: '交通方式', v: raw.transportType || '—' },
                        { k: '开始时间', v: fmtDT(raw.startTime) },
                        { k: '结束时间', v: fmtDT(raw.endTime) },
                        { k: '出差天数', v: num(raw.totalDay) ? num(raw.totalDay) + ' 天' : '—' },
                        { k: '预估住宿', v: num(raw.hotelFee) ? num(raw.hotelFee) + ' 元' : '—' },
                        { k: '预估交通', v: num(raw.transportFee) ? num(raw.transportFee) + ' 元' : '—' },
                        { k: '出差事由', v: raw.reason || '—' }
                    ];
                } else if (this.applyTab === 'leave') {
                    fields = [
                        { k: '请假类型', v: raw.leaveType || '—' },
                        { k: '开始时间', v: fmtDT(raw.startTime) },
                        { k: '结束时间', v: fmtDT(raw.endTime) },
                        { k: '请假天数', v: num(raw.totalDay) ? num(raw.totalDay) + ' 天' : '—' },
                        { k: '请假原因', v: raw.reason || '—' },
                        { k: '提交时间', v: fmtDT(raw.createTime) }
                    ];
                } else if (this.applyTab === 'regular') {
                    fields = [
                        { k: '拟转正日期', v: raw.expectDate || '—' },
                        { k: '试用期述职', v: raw.selfReview || '—' },
                        { k: '提交时间', v: fmtDT(raw.createTime) }
                    ];
                } else if (this.applyTab === 'resignation') {
                    fields = [
                        { k: '离职类型', v: raw.resignType || '—' },
                        { k: '申请日期', v: raw.applyDate || '—' },
                        { k: '期望离职日期', v: raw.expectLeaveDate || '—' },
                        { k: '离职原因', v: raw.reason || '—' },
                        { k: '提交时间', v: fmtDT(raw.createTime) }
                    ];
                } else {
                    fields = [
                        { k: '补卡类型', v: raw.clockType === 'OUT' ? '下班补卡' : '上班补卡' },
                        { k: '补卡时间', v: fmtDT(raw.targetClockTime) },
                        { k: '补卡原因', v: raw.reason || '—' },
                        { k: '提交时间', v: fmtDT(raw.createTime) }
                    ];
                }

                var st = statusOf(raw.auditStatus);
                var self = this;
                /* 驳回的申请如果对应的业务时间已经过去，就再也办不了了，
                   详情里要讲清楚，不能还写"可重新提交" */
                var rejectsExpiredHint = {
                    repair: '已超出补卡时限（只能补最近 2 天），无法重新提交',
                    trip: '这次出差已经结束，无法重新提交',
                    leave: '这段假期已经过去，无法重新提交',
                    overtime: '这次加班已经过去，无法重新提交'
                };
                var rejectExpired = false;
                if (st.code === 'reject' && rejectsExpiredHint[this.applyTab]) {
                    var d0 = new Date(); d0.setHours(0, 0, 0, 0);
                    if (this.applyTab === 'repair') {
                        var tctD = toDate(raw.targetClockTime);
                        rejectExpired = !!tctD && tctD.getTime() < d0.getTime() - 2 * 86400000;
                    } else if (this.applyTab === 'leave') {
                        /* 与后端一致：请假按开始日期算，假开始了就不能再批 */
                        var lsD = toDate(raw.startTime);
                        rejectExpired = !!lsD && lsD.getTime() < d0.getTime();
                    } else {
                        var endD = toDate(raw.endTime);
                        rejectExpired = !!endD && endD.getTime() < d0.getTime();
                    }
                }
                var head = {
                    name: '提交申请',
                    who: '本人',
                    time: fmtDT(raw.createTime || raw.applyTime),
                    state: 'done',
                    note: ''
                };
                /* 病假才要诊断证明；单子被驳回或撤回后就别再给上传入口，要重提新单 */
                var canUploadCert = this.applyTab === 'leave' && raw.leaveType === '病假' &&
                    (st.code === 'pending' || st.code === 'pass');
                this.drawer = {
                    type: 'detail',
                    title: row.title,
                    sub: this.applyTabName + '申请详情',
                    fields: fields,
                    statusText: '当前状态：' + st.text,
                    statusSub: st.code === 'pending' ? '审批人处理后会同步到这里'
                        : (st.code === 'pass' ? '已通过，考勤统计会自动折算'
                            : (rejectExpired ? rejectsExpiredHint[this.applyTab]
                                : '如仍需处理，可重新提交一条')),
                    timeline: [head],
                    tlLoading: false,
                    certUploadable: canUploadCert,
                    certUrl: raw.medicalCertUrl || '',
                    certName: raw.medicalCertUrl ? '诊断证明图片' : '',
                    certFile: null,
                    certDirty: false,
                    certUploading: false,
                    certLeaveId: raw.id
                };

                /* 审批流：后端只给加班、出差建了节点，其余类型按状态本地补一条 */
                var typeMap = { overtime: 'OVERTIME', trip: 'TRIP' };
                var apiType = typeMap[this.applyTab];
                var applyId = raw.id;
                if (!apiType || !applyId) {
                    var tail = null;
                    if (st.code === 'pending') {
                        tail = { name: '审批中', who: '', time: '', state: 'doing', note: '等待审批人处理' };
                    } else if (st.code === 'pass') {
                        tail = { name: '审批通过', who: '通过', time: fmtDT(raw.auditTime), state: 'done', note: '' };
                    } else if (st.code === 'reject') {
                        tail = { name: '已驳回', who: '驳回', time: fmtDT(raw.auditTime), state: 'reject', note: '' };
                    }
                    if (tail) {
                        this.drawer.timeline = [head, tail];
                    }
                    return;
                }

                this.drawer.tlLoading = true;
                API.approvalRecords(apiType, applyId).then(function (list) {
                    if (!self.drawer || self.drawer.type !== 'detail') return;
                    var tl = [head];
                    (list || []).slice().sort(function (a, b) {
                        return (a.sort || 0) - (b.sort || 0);
                    }).forEach(function (r) {
                        var action = String(r.action || '').toUpperCase();
                        var pass = action === 'PASS' || action === 'PASS_FORWARD';
                        tl.push({
                            name: pass ? '审批通过' : '驳回',
                            who: pass ? '通过' : '驳回',
                            time: fmtDT(r.auditTime),
                            state: pass ? 'done' : 'reject',
                            note: r.remark || ''
                        });
                    });
                    if (st.code === 'pending') {
                        tl.push({
                            name: '审批中',
                            who: '',
                            time: '',
                            state: 'doing',
                            note: '等待审批人处理'
                        });
                    }
                    self.drawer.timeline = tl;
                    self.drawer.tlLoading = false;
                }).catch(function () {
                    if (self.drawer && self.drawer.type === 'detail') self.drawer.tlLoading = false;
                });
            },
            _calcWorkMinutes: function (startStr, endStr) {
                if (!startStr || !endStr) return 0;
                var s = new Date(startStr.replace(' ', 'T'));
                var e = new Date(endStr.replace(' ', 'T'));
                if (isNaN(s.getTime()) || isNaN(e.getTime())) return 0;
                if (e <= s) return 0;
                var total = 0;
                var cur = new Date(s.getFullYear(), s.getMonth(), s.getDate(), 9, 0, 0);
                var endDate = new Date(e.getFullYear(), e.getMonth(), e.getDate(), 18, 0, 0);
                while (cur < endDate) {
                    var dayStart = cur < s ? s : cur;
                    var dayEndTs = cur.getTime() + 9 * 3600 * 1000;
                    if (dayEndTs < dayStart.getTime()) { cur = new Date(cur.getTime() + 24 * 3600 * 1000); continue; }
                    var realEnd = e.getTime() < dayEndTs ? e.getTime() : dayEndTs;
                    if (realEnd > dayStart.getTime()) total += (realEnd - dayStart.getTime());
                    cur = new Date(cur.getTime() + 24 * 3600 * 1000);
                }
                return Math.round(total / 60000);
            },
            _recalcDays: function () {
                var f = this.form;
                if (!f.startTime || !f.endTime) return;
                var mins = this._calcWorkMinutes(f.startTime, f.endTime);
                this.form.totalDay = Math.max(0.5, Math.round(mins / 540 * 10) / 10);
            },
            clampToWorkHours: function (evt) {
                var input = evt.target;
                if (!input.value) return;
                var d = new Date(input.value.replace(' ', 'T'));
                if (isNaN(d.getTime())) return;
                var h = d.getHours();
                if (h < 9) d.setHours(9, 0, 0, 0);
                else if (h >= 18) d.setHours(18, 0, 0, 0);
                var iso = d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0')
                    + 'T' + String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
                input.value = iso;
            },
            onLeaveTimeChange: function () {
                this._recalcDays();
            },
            onTripTimeChange: function () {
                this._recalcDays();
            },
            pickLeaveCert: function () {
                if (this.$refs.leaveCertInput) this.$refs.leaveCertInput.click();
            },
            onLeaveCertDrop: function (evt) {
                var f = evt.dataTransfer && evt.dataTransfer.files && evt.dataTransfer.files[0];
                if (!f) return;
                this._readLeaveCert(f);
            },
            _readLeaveCert: function (file) {
                var self = this;
                if (!/^image\//.test(file.type)) { self.toast('请上传图片格式文件', 'err'); return; }
                if (file.size > 5 * 1024 * 1024) { self.toast('图片不能超过 5MB', 'err'); return; }
                var reader = new FileReader();
                reader.onload = function (e) { self.form.medicalCertUrl = e.target.result; };
                reader.readAsDataURL(file);
            },
            onMedicalCertUpload: function (evt) {
                var self = this;
                var file = evt.target.files && evt.target.files[0];
                if (!file) return;
                if (!/^image\//.test(file.type)) { self.toast('请上传图片格式文件', 'err'); return; }
                if (file.size > 5 * 1024 * 1024) { self.toast('图片不能超过 5MB', 'err'); return; }
                var reader = new FileReader();
                reader.onload = function (e) { self.form.medicalCertUrl = e.target.result; };
                reader.readAsDataURL(file);
            },
            onInvoiceUpload: function (evt) {
                var self = this;
                var files = evt.target.files;
                if (!files || !files.length) return;
                if (!this.form.invoices) this.form.invoices = [];
                var pending = files.length;
                var okCount = 0;
                for (var i = 0; i < files.length; i++) {
                    (function (file) {
                        if (!/^image\//.test(file.type)) { self.toast('发票只能上传图片格式', 'err'); pending--; return; }
                        if (file.size > 5 * 1024 * 1024) { self.toast('单张发票不能超过 5MB', 'err'); pending--; return; }
                        var reader = new FileReader();
                        reader.onload = function (e) {
                            self.form.invoices.push({ name: file.name, size: file.size, url: e.target.result });
                            okCount++;
                            pending--;
                            if (pending === 0 && okCount > 0) self.toast('已添加 ' + okCount + ' 张发票', 'ok');
                        };
                        reader.readAsDataURL(file);
                    })(files[i]);
                }
                evt.target.value = '';
            },
            removeInvoice: function (idx) {
                this.form.invoices.splice(idx, 1);
            },
            fmtSize: function (bytes) {
                if (bytes < 1024) return bytes + ' B';
                if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
                return (bytes / 1024 / 1024).toFixed(2) + ' MB';
            },
            truncateFee: function (val) {
                if (val === '' || val === null || val === undefined) return val;
                var str = String(val).replace(/[^\d.]/g, '');
                var parts = str.split('.');
                if (parts.length > 2) str = parts[0] + '.' + parts.slice(1).join('');
                var intPart = parts[0].slice(0, 5);
                var decPart = parts[1];
                if (decPart !== undefined) decPart = decPart.slice(0, 2);
                return decPart !== undefined ? intPart + '.' + decPart : intPart;
            },
            roundFee: function (val) {
                var t = this.truncateFee(val);
                if (t === '' || t === null || t === undefined) return t;
                if (String(t).indexOf('.') === -1) return t + '.00';
                return t;
            },
            /* 出差是否已结束：结束时间早于当前时间才算完成，未结束的行程不能报销 */
            _tripFinished: function (raw) {
                if (!raw || !raw.endTime) return false;
                var d = new Date(String(raw.endTime).replace(' ', 'T'));
                return !isNaN(d.getTime()) && d.getTime() < Date.now();
            },
            /* 报销按钮规则：行程已结束，且没提过 / 未提交 / 被驳回 → 能报；审批中、已报销 → 藏起来，免得重复提交 */
            canReimburse: function (row) {
                var r = (row && row.raw) ? row.raw : (row || {});
                var rs = String(r.reimburseStatus || '');
                if (rs !== '' && rs.indexOf('未') !== 0 && rs.indexOf('驳回') < 0) return false;
                return this._tripFinished(r);
            },
            openReimburse: function (row) {
                var raw = row.raw || row;
                var st = row.st || {};
                if (!st.code || (st.code !== 'pass' && st.code !== 'done')) {
                    this.toast('只有已审批通过的出差才能报销', 'err'); return;
                }
                if (!this._tripFinished(raw)) {
                    this.toast('出差行程结束后才能报销', 'err'); return;
                }
                var fmtDT = function (d) {
                    if (!d) return '—';
                    var x = typeof d === 'string' ? new Date(d) : d;
                    if (isNaN(x)) return d;
                    return (x.getMonth() + 1) + '-' + pad(x.getDate()) + ' ' + pad(x.getHours()) + ':' + pad(x.getMinutes());
                };
                this.form = {
                    title: '', reason: '',
                    startTime: '', endTime: '',
                    overtimeHours: '', overtimeLocation: '',
                    destination: raw.destination || '', transportType: raw.transportType || '',
                    hotelFee: '0.00', transportFee: '0.00',
                    totalDay: raw.totalDay || '', workDay: '',
                    leaveType: '事假',
                    clockType: 'IN', targetClockTime: '',
                    repairDate: '',
                    resignType: '主动辞职', applyDate: '', expectLeaveDate: '',
                    tripApplyId: raw.id,
                    actualHotelFee: '0.00', actualTransportFee: '0.00',
                    actualMealFee: '0.00', actualOtherFee: '0.00',
                    invoices: [], remark: ''
                };
                this.drawer = { type: 'reimburse', title: '出差报销', sub: '目的地：' + (raw.destination || '') + ' · ' + fmtDT(raw.startTime) + ' ~ ' + fmtDT(raw.endTime) };
            },
            chooseCert: function () {
                if (this.$refs.certInput) this.$refs.certInput.click();
            },
            clearCert: function () {
                if (!this.drawer) return;
                this.drawer.certUrl = '';
                this.drawer.certName = '';
                this.drawer.certFile = null;
                this.drawer.certDirty = false;
                if (this.$refs.certInput) this.$refs.certInput.value = '';
            },
            previewCert: function (url) {
                if (url) window.open(url, '_blank');
            },
            onCertDrop: function (evt) {
                this.certDragOver = false;
                var file = evt.dataTransfer && evt.dataTransfer.files && evt.dataTransfer.files[0];
                if (file) this.readCertFile(file);
            },
            syncDetailCert: function (evt) {
                var file = evt.target.files && evt.target.files[0];
                if (file) this.readCertFile(file);
            },
            readCertFile: function (file) {
                var self = this;
                if (!/^image\//.test(file.type)) { self.toast('只能上传图片（JPG / PNG）', 'err'); return; }
                if (file.size > 5 * 1024 * 1024) { self.toast('图片不能超过 5MB', 'err'); return; }
                if (!self.drawer) return;
                // 保留原始文件用于上传（与头像一致：multipart 传文件，后端转 dataURL 存库）
                self.drawer.certFile = file;
                self.drawer.certName = file.name;
                self.drawer.certDirty = true;
                // 本地预览用 dataURL，不参与提交
                var reader = new FileReader();
                reader.onload = function (e) {
                    if (!self.drawer) return;
                    self.drawer.certUrl = e.target.result;
                };
                reader.readAsDataURL(file);
            },
            submitDetailCert: function () {
                var self = this;
                if (!this.drawer || this.drawer.certUploading) return;
                if (!this.drawer.certFile) { this.toast('请先选择图片', 'err'); return; }
                this.drawer.certUploading = true;
                API.leaveUpdateCert(this.drawer.certLeaveId, this.drawer.certFile).then(function (dataUrl) {
                    if (self.drawer) {
                        self.drawer.certDirty = false;
                        self.drawer.certUploading = false;
                        self.drawer.certFile = null;
                        if (dataUrl) self.drawer.certUrl = dataUrl;
                        if (!self.drawer.certName) self.drawer.certName = '诊断证明图片';
                    }
                    self.toast('诊断证明已上传', 'ok');
                    self.loadApplies();
                }).catch(function (e) {
                    if (self.drawer) self.drawer.certUploading = false;
                    self.toast(e.message || '上传失败', 'err');
                });
            },

            submitApply: function () {
                var self = this;
                var f = this.form;
                if (!f.title) { this.toast('请先填写申请标题', 'err'); return; }
                var type = this.drawer.type;
                var payload = null;
                var call = null;
                var todayStart = new Date(); todayStart.setHours(0, 0, 0, 0);
                var checkDt = function (val, label) {
                    if (!val) return;
                    var t = new Date(val).getTime();
                    if (t < todayStart.getTime()) {
                        self.toast(label + '不能早于今天', 'err');
                        throw new Error(label + '不能早于今天');
                    }
                };
                var checkD = function (val, label) {
                    if (!val) return;
                    var d = new Date(val + 'T00:00:00');
                    if (d.getTime() < todayStart.getTime()) {
                        self.toast(label + '不能早于今天', 'err');
                        throw new Error(label + '不能早于今天');
                    }
                };

                try {
                if (type === 'overtime') {
                    checkDt(f.startTime, '加班开始时间');
                    checkDt(f.endTime, '加班结束时间');
                    if (!f.startTime || !f.endTime) { this.toast('请选择加班起止时间', 'err'); return; }
                    if (new Date(f.endTime) <= new Date(f.startTime)) { this.toast('结束时间必须晚于开始时间', 'err'); return; }
                    var hours = Math.max(0, (new Date(f.endTime) - new Date(f.startTime)) / 3600000);
                    payload = {
                        userId: Number(this.userId),
                        title: f.title,
                        startTime: f.startTime.replace('T', ' ').length <= 16 ? f.startTime.replace('T', ' ') + ':00' : f.startTime.replace('T', ' '),
                        endTime: f.endTime.replace('T', ' ').length <= 16 ? f.endTime.replace('T', ' ') + ':00' : f.endTime.replace('T', ' '),
                        overtimeHours: Number(hours.toFixed(1)),
                        overtimeLocation: f.overtimeLocation,
                        reason: f.reason
                    };
                    call = API.overtimeApply(payload);
                } else if (type === 'trip') {
                    checkDt(f.startTime, '出差开始时间');
                    checkDt(f.endTime, '出差结束时间');
                    if (!f.startTime || !f.endTime) { this.toast('请选择出差起止时间', 'err'); return; }
                    var days = Math.max(0.5, Math.round(this._calcWorkMinutes(f.startTime, f.endTime) / 540 * 10) / 10);
                    if (days > MAX_TRIP_DAYS) { this.toast('单次出差最多 ' + MAX_TRIP_DAYS + ' 天，请拆分成多条申请', 'err'); return; }
                    payload = {
                        userId: Number(this.userId),
                        title: f.title,
                        destination: f.destination,
                        transportType: f.transportType,
                        startTime: f.startTime.replace('T', ' ').length <= 16 ? f.startTime.replace('T', ' ') + ':00' : f.startTime.replace('T', ' '),
                        endTime: f.endTime.replace('T', ' ').length <= 16 ? f.endTime.replace('T', ' ') + ':00' : f.endTime.replace('T', ' '),
                        totalDay: Number(days.toFixed(1)),
                        reason: f.reason,
                        hotelFee: num(f.hotelFee),
                        transportFee: num(f.transportFee),
                        totalFee: num(f.hotelFee) + num(f.transportFee)
                    };
                    call = API.tripApply(payload);
                } else if (type === 'leave') {
                    checkDt(f.startTime, '请假开始时间');
                    checkDt(f.endTime, '请假结束时间');
                    if (!f.startTime || !f.endTime) { this.toast('请选择请假起止时间', 'err'); return; }
                    var leaveDays = Math.max(0.5, Math.round(this._calcWorkMinutes(f.startTime, f.endTime) / 540 * 10) / 10);
                    if (leaveDays > MAX_LEAVE_DAYS) { this.toast('单次请假最多 ' + MAX_LEAVE_DAYS + ' 天，请拆分成多条申请', 'err'); return; }
                    payload = {
                        userId: Number(this.userId),
                        title: f.title || (f.leaveType + '申请'),
                        leaveType: f.leaveType,
                        startTime: f.startTime.replace('T', ' ').length <= 16 ? f.startTime.replace('T', ' ') + ':00' : f.startTime.replace('T', ' '),
                        endTime: f.endTime.replace('T', ' ').length <= 16 ? f.endTime.replace('T', ' ') + ':00' : f.endTime.replace('T', ' '),
                        totalDay: Number(leaveDays.toFixed(1)),
                        reason: f.reason
                    };
                    call = API.leaveApply(payload);
                } else if (type === 'regular') {
                    checkD(f.expectDate, '拟转正日期');
                    if (!f.expectDate) { this.toast('请选择拟转正日期', 'err'); return; }
                    payload = {
                        userId: Number(this.userId),
                        title: f.title || '转正申请',
                        expectDate: f.expectDate,
                        selfReview: f.selfReview
                    };
                    if (this.form.id) payload.id = Number(this.form.id);
                    call = this.form.id ? API.regularReedit(payload) : API.regularApply(payload);
                } else if (type === 'resignation') {
                    checkD(f.applyDate, '申请日期');
                    checkD(f.expectLeaveDate, '期望离职日期');
                    if (!f.expectLeaveDate) { this.toast('请选择期望离职日期', 'err'); return; }
                    payload = {
                        userId: Number(this.userId),
                        title: f.title || (f.resignType + '申请'),
                        resignType: f.resignType,
                        applyDate: f.applyDate || ymd(new Date()),
                        expectLeaveDate: f.expectLeaveDate,
                        reason: f.reason
                    };
                    if (this.form.id) payload.id = Number(this.form.id);
                    call = this.form.id ? API.resignationReedit(payload) : API.resignationApply(payload);
                } else if (type === 'reimburse') {
                    if (!f.tripApplyId) { this.toast('缺少关联的出差申请', 'err'); return; }
                    var invList = (f.invoices || []).map(function (x) { return x.url; });
                    if (invList.length === 0) { this.toast('请至少上传一张发票', 'err'); return; }
                    payload = {
                        tripApplyId: Number(f.tripApplyId),
                        userId: Number(this.userId),
                        actualHotelFee: num(f.actualHotelFee),
                        actualTransportFee: num(f.actualTransportFee),
                        actualMealFee: num(f.actualMealFee),
                        actualOtherFee: num(f.actualOtherFee),
                        actualTotalFee: num(f.actualHotelFee) + num(f.actualTransportFee) + num(f.actualMealFee) + num(f.actualOtherFee),
                        invoiceUrls: invList.join('|||'),
                        remark: f.remark
                    };
                    call = API.reimburseSubmit(payload);
                } else {
                    if (!f.targetClockTime) { this.toast('请选择需要补打的时间', 'err'); return; }
                    var tct = f.targetClockTime.replace('T', ' ');
                    tct = tct.length === 16 ? tct + ':00' : tct;
                    payload = {
                        userId: Number(this.userId),
                        title: f.title,
                        targetClockTime: tct,
                        clockType: f.clockType,
                        reason: f.reason
                    };
                    call = API.repairApply(payload);
                }
                } catch (e) {
                    return;
                }

                this.submitting = true;
                call.then(function () {
                    self.toast('提交成功，等待审批', 'ok');
                    self.drawer = null;
                    self.applyTab = type;
                    var sid = self._pendingSuppressId;
                    self._pendingSuppressId = null;
                    if (sid && self._suppressedRejectIds.indexOf(sid) === -1) {
                        self._suppressedRejectIds.push(sid);
                        localStorage.setItem('hrm_suppressed_reject_ids', JSON.stringify(self._suppressedRejectIds));
                    }
                    self.loadApplies();
                }).catch(function (e) {
                    self.toast(e.message || '提交失败', 'err');
                }).finally(function () {
                    self.submitting = false;
                });
            },

            cancelOvertime: function (row) {
                var self = this;
                if (!row.id) { this.toast('缺少记录 ID', 'err'); return; }
                API.overtimeCancel(row.id).then(function () {
                    self.toast('已撤回该加班申请', 'ok');
                    self.loadApplies();
                }).catch(function (e) {
                    self.toast(e.message || '撤回失败', 'err');
                });
            },
            cancelTrip: function (row) {
                var self = this;
                if (!row.id) { this.toast('缺少记录 ID', 'err'); return; }
                API.tripDelete(row.id).then(function () {
                    self.toast('已撤回该出差申请', 'ok');
                    self.loadApplies();
                }).catch(function (e) {
                    self.toast(e.message || '撤回失败', 'err');
                });
            },
            cancelLeave: function (row) {
                var self = this;
                if (!row.id) { this.toast('缺少记录 ID', 'err'); return; }
                API.leaveCancel(row.id).then(function () {
                    self.toast('已撤回该请假申请', 'ok');
                    self.loadApplies();
                }).catch(function (e) { self.toast(e.message || '撤回失败', 'err'); });
            },
            cancelRepair: function (row) {
                var self = this;
                if (!row.id) { this.toast('缺少记录 ID', 'err'); return; }
                API.repairCancel(row.id).then(function () {
                    self.toast('已撤回该补卡申请', 'ok');
                    self.loadApplies();
                }).catch(function (e) { self.toast(e.message || '撤回失败', 'err'); });
            },
            cancelResignation: function (row) {
                var self = this;
                if (!row.id) { this.toast('缺少记录 ID', 'err'); return; }
                API.resignationDelete(row.id).then(function () {
                    self.toast('已撤回该离职申请', 'ok');
                    self.loadApplies();
                }).catch(function (e) {
                    self.toast(e.message || '撤回失败', 'err');
                });
            },
            cancelRegular: function (row) {
                var self = this;
                if (!row.id) { this.toast('缺少记录 ID', 'err'); return; }
                API.regularDelete(row.id).then(function () {
                    self.toast('已撤回该转正申请', 'ok');
                    self.loadApplies();
                }).catch(function (e) {
                    self.toast(e.message || '撤回失败', 'err');
                });
            },
            openReedit: function (row) {
                var raw = row.raw || {};
                var type = this.applyTab;
                var m = {
                    overtime: { title: '重新编辑加班申请', sub: '修改后重新提交审批' },
                    trip: { title: '重新编辑出差申请', sub: '修改后重新提交审批' },
                    leave: { title: '重新编辑请假申请', sub: '修改后重新提交审批' },
                    repair: { title: '重新编辑补卡申请', sub: '修改后重新提交审批' },
                    regular: { title: '重新编辑转正申请', sub: '修改后重新提交审批' },
                    resignation: { title: '重新编辑离职申请', sub: '修改后重新提交审批' }
                };
                var initFmt = function (v) {
                    var d = toDate(v);
                    if (!d) return '';
                    var s = d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate())
                        + 'T' + pad(d.getHours()) + ':' + pad(d.getMinutes());
                    return s;
                };
                var initDate = function (v) {
                    var d = toDate(v);
                    if (!d) return '';
                    return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
                };
                this.form = {
                    id: raw.id,
                    title: raw.title || '',
                    reason: raw.reason || '',
                    startTime: initFmt(raw.startTime),
                    endTime: initFmt(raw.endTime),
                    overtimeHours: raw.overtimeHours || '',
                    overtimeLocation: raw.overtimeLocation || '',
                    destination: raw.destination || '',
                    transportType: raw.transportType || '高铁',
                    hotelFee: raw.hotelFee != null && raw.hotelFee !== '' ? this.roundFee(raw.hotelFee) : '0.00',
                    transportFee: raw.transportFee != null && raw.transportFee !== '' ? this.roundFee(raw.transportFee) : '0.00',
                    leaveType: raw.leaveType || '事假',
                    totalDay: raw.totalDay || '',
                    clockType: raw.clockType || 'IN',
                    targetClockTime: initFmt(raw.targetClockTime),
                    repairDate: initDate(raw.targetClockTime),
                    resignType: raw.resignType || '主动辞职',
                    applyDate: initDate(raw.applyDate),
                    expectLeaveDate: initDate(raw.expectLeaveDate),
                    expectDate: initDate(raw.expectDate),
                    selfReview: raw.selfReview || ''
                };
                this.drawer = {
                    type: 'reedit_' + type,
                    innerType: type,
                    title: m[type].title,
                    sub: m[type].sub
                };
            },
            submitReedit: function () {
                var self = this;
                var f = this.form;
                var type = this.drawer.innerType;
                if (!f.id) { this.toast('缺少记录 ID', 'err'); return; }
                if (!f.title) { this.toast('请先填写申请标题', 'err'); return; }
                var todayStart = new Date(); todayStart.setHours(0, 0, 0, 0);
                var checkDt = function (val, label) {
                    if (!val) return;
                    var t = new Date(val).getTime();
                    if (t < todayStart.getTime()) { self.toast(label + '不能早于今天', 'err'); return true; }
                    return false;
                };
                var checkD = function (val, label) {
                    if (!val) return;
                    var d = new Date(val + 'T00:00:00');
                    if (d.getTime() < todayStart.getTime()) { self.toast(label + '不能早于今天', 'err'); return true; }
                    return false;
                };

                var payload = null;
                var call = null;

                if (type === 'overtime') {
                    if (checkDt(f.startTime, '加班开始时间')) return;
                    if (checkDt(f.endTime, '加班结束时间')) return;
                    if (!f.startTime || !f.endTime) { this.toast('请选择加班起止时间', 'err'); return; }
                    if (new Date(f.endTime) <= new Date(f.startTime)) { this.toast('结束时间必须晚于开始时间', 'err'); return; }
                    var hours = Math.max(0, (new Date(f.endTime) - new Date(f.startTime)) / 3600000);
                    payload = {
                        id: f.id,
                        userId: Number(this.userId),
                        title: f.title,
                        startTime: f.startTime.replace('T', ' ').length <= 16 ? f.startTime.replace('T', ' ') + ':00' : f.startTime.replace('T', ' '),
                        endTime: f.endTime.replace('T', ' ').length <= 16 ? f.endTime.replace('T', ' ') + ':00' : f.endTime.replace('T', ' '),
                        overtimeHours: Number(hours.toFixed(1)),
                        overtimeLocation: f.overtimeLocation,
                        reason: f.reason
                    };
                    call = API.overtimeReedit(payload);
                } else if (type === 'trip') {
                    if (checkDt(f.startTime, '出差开始时间')) return;
                    if (checkDt(f.endTime, '出差结束时间')) return;
                    if (!f.startTime || !f.endTime) { this.toast('请选择出差起止时间', 'err'); return; }
                    var days = Math.max(0.5, Math.round(this._calcWorkMinutes(f.startTime, f.endTime) / 540 * 10) / 10);
                    if (days > MAX_TRIP_DAYS) { this.toast('单次出差最多 ' + MAX_TRIP_DAYS + ' 天，请拆分成多条申请', 'err'); return; }
                    payload = {
                        id: f.id,
                        userId: Number(this.userId),
                        title: f.title,
                        destination: f.destination,
                        transportType: f.transportType,
                        startTime: f.startTime.replace('T', ' ').length <= 16 ? f.startTime.replace('T', ' ') + ':00' : f.startTime.replace('T', ' '),
                        endTime: f.endTime.replace('T', ' ').length <= 16 ? f.endTime.replace('T', ' ') + ':00' : f.endTime.replace('T', ' '),
                        totalDay: Number(days.toFixed(1)),
                        reason: f.reason,
                        hotelFee: num(f.hotelFee),
                        transportFee: num(f.transportFee),
                        totalFee: num(f.hotelFee) + num(f.transportFee)
                    };
                    call = API.tripReedit(payload);
                } else if (type === 'leave') {
                    if (checkDt(f.startTime, '请假开始时间')) return;
                    if (checkDt(f.endTime, '请假结束时间')) return;
                    if (!f.startTime || !f.endTime) { this.toast('请选择请假起止时间', 'err'); return; }
                    var leaveDays = Math.max(0.5, Math.round(this._calcWorkMinutes(f.startTime, f.endTime) / 540 * 10) / 10);
                    if (leaveDays > MAX_LEAVE_DAYS) { this.toast('单次请假最多 ' + MAX_LEAVE_DAYS + ' 天，请拆分成多条申请', 'err'); return; }
                    payload = {
                        id: f.id,
                        userId: Number(this.userId),
                        title: f.title || (f.leaveType + '申请'),
                        leaveType: f.leaveType,
                        startTime: f.startTime.replace('T', ' ').length <= 16 ? f.startTime.replace('T', ' ') + ':00' : f.startTime.replace('T', ' '),
                        endTime: f.endTime.replace('T', ' ').length <= 16 ? f.endTime.replace('T', ' ') + ':00' : f.endTime.replace('T', ' '),
                        totalDay: Number(leaveDays.toFixed(1)),
                        reason: f.reason
                    };
                    call = API.leaveReedit(payload);
                } else if (type === 'regular') {
                    if (checkD(f.expectDate, '拟转正日期')) return;
                    if (!f.expectDate) { this.toast('请选择拟转正日期', 'err'); return; }
                    payload = {
                        id: f.id,
                        userId: Number(this.userId),
                        title: f.title || '转正申请',
                        expectDate: f.expectDate,
                        selfReview: f.selfReview
                    };
                    call = API.regularReedit(payload);
                } else if (type === 'resignation') {
                    if (checkD(f.applyDate, '申请日期')) return;
                    if (checkD(f.expectLeaveDate, '期望离职日期')) return;
                    if (!f.expectLeaveDate) { this.toast('请选择期望离职日期', 'err'); return; }
                    payload = {
                        id: f.id,
                        userId: Number(this.userId),
                        title: f.title || (f.resignType + '申请'),
                        resignType: f.resignType,
                        applyDate: f.applyDate || ymd(new Date()),
                        expectLeaveDate: f.expectLeaveDate,
                        reason: f.reason
                    };
                    call = API.resignationReedit(payload);
                } else {
                    if (!f.targetClockTime) { this.toast('请选择需要补打的时间', 'err'); return; }
                    var tct2 = f.targetClockTime.replace('T', ' ');
                    tct2 = tct2.length === 16 ? tct2 + ':00' : tct2;
                    payload = {
                        id: f.id,
                        userId: Number(this.userId),
                        title: f.title,
                        targetClockTime: tct2,
                        clockType: f.clockType,
                        reason: f.reason
                    };
                    call = API.repairReedit(payload);
                }

                this.submitting = true;
                call.then(function () {
                    self.toast('已重新提交，等待审批', 'ok');
                    self.drawer = null;
                    self.loadApplies();
                }).catch(function (e) {
                    self.toast(e.message || '重新提交失败', 'err');
                }).finally(function () {
                    self.submitting = false;
                });
            },

            /* ---------- 头像 / 退出 ---------- */
            onAvatar: function (ev) {
                var file = ev && ev.target && ev.target.files && ev.target.files[0];
                if (!file) return;
                var self = this;
                API.uploadAvatar(file).then(function (res) {
                    var url = (res && (res.avatar || res.url)) || '';
                    if (url) {
                        self.me = Object.assign({}, self.me, { avatar: url });
                        try { sessionStorage.setItem('avatar', url); } catch (e) { /* ignore */ }
                    }
                    self.toast('头像已更新', 'ok');
                    self.loadUser();
                }).catch(function (e) {
                    self.toast(e.message || '头像上传失败', 'err');
                });
                ev.target.value = '';
            },
            logout: function () {
                var self = this;
                if (self.msgEventSource) { try { self.msgEventSource.close(); } catch (e) {} self.msgEventSource = null; }
                API.logout().catch(function () { }).finally(function () {
                    /* 清掉当前账号的公告已处理记录，避免下一账号在同一浏览器被残留误挡 */
                    try {
                        localStorage.removeItem(self.ackKey());
                        sessionStorage.removeItem(self.handledKey());
                        /* 清理旧版本遗留的全局公告记录 */
                        localStorage.removeItem('hrm_notice_ack');
                        sessionStorage.removeItem('hrmNoticeHandled');
                    } catch (e) {}
                    sessionStorage.removeItem('token');
                    sessionStorage.removeItem('userId');
                    sessionStorage.removeItem('username');
                    sessionStorage.removeItem('realName');
                    location.href = '/pages/login.html?switch=1';
                });
            },

            loadMessages: function () {
                var self = this;
                if (!this.userId) return;
                API.messageList(this.userId).then(function (list) {
                    self.messages = (list || []).map(function (m) {
                        m.isRead = !!m.isRead;
                        return m;
                    });
                    self.syncNoticeQueue();
                }).catch(function () {});
            },

            /* ---------- 公告弹窗 ---------- */
            /* 本地公告记录按账号隔离：同一浏览器切换账号时互不干扰 */
            ackKey: function () { return 'hrm_notice_ack_' + this.userId; },
            handledKey: function () { return 'hrmNoticeHandled_' + this.userId; },
            loadNoticeHandled: function () {
                try {
                    this.noticeHandled = JSON.parse(sessionStorage.getItem(this.handledKey()) || '{}') || {};
                } catch (e) { this.noticeHandled = {}; }
            },
            readAcks: function () {
                try { return JSON.parse(localStorage.getItem(this.ackKey()) || '[]') || []; }
                catch (e) { return []; }
            },
            ackNoticeId: function (id) {
                if (id == null) return;
                var list = this.readAcks();
                if (list.indexOf(String(id)) >= 0) return;
                list.push(String(id));
                /* 只留最近 100 条，避免 localStorage 无限膨胀 */
                if (list.length > 100) list = list.slice(list.length - 100);
                try { localStorage.setItem(this.ackKey(), JSON.stringify(list)); } catch (e) {}
            },

            /* 一条公告的唯一标识：优先用业务 id，SSE 实时推来的还没落库时用消息 id */
            noticeKey: function (n) {
                if (!n) return '';
                return n.bizId != null ? ('b' + n.bizId) : ('m' + n.id);
            },
            /* 这条公告是否已经在弹 / 在队列里 / 这一轮已经处理过 */
            noticeBusy: function (n) {
                var k = this.noticeKey(n);
                if (!k) return false;
                if (this.noticeHandled[k]) return true;
                if (this.noticePopup && this.noticeKey(this.noticePopup) === k) return true;
                return this.noticeQueue.some(function (q) { return this.noticeKey(q) === k; }, this);
            },

            /* 把消息里未读、且用户没点过「我知道了」的公告排队弹出 */
            syncNoticeQueue: function () {
                var self = this;
                var acks = this.readAcks();
                var freshest = this.msgNoticeList.filter(function (m) {
                    if (m.isRead) return false;
                    if (acks.indexOf(String(m.bizId != null ? m.bizId : m.id)) >= 0) return false;
                    if (self.noticeSeen[m.id]) return false;
                    /* 刚被 SSE 弹过/正在弹/排队中的，不要因为列表刷新再排一次 */
                    if (self.noticeHandled['b' + m.bizId] || self.noticeHandled['m' + m.id]) return false;
                    if (self.noticePopup && String(self.noticePopup.bizId) === String(m.bizId)) return false;
                    if (self.noticeQueue.some(function (q) { return String(q.bizId) === String(m.bizId); })) return false;
                    return true;
                });
                if (!freshest.length) return;
                /* 从旧到新依次弹，最新的排在最后一个 */
                freshest.reverse().forEach(function (m) {
                    self.noticeSeen[m.id] = true;
                    self.enqueueNotice(self.buildNotice(m));
                });
            },

            /* 首次进入时把公告详情缓存下来，弹窗才能显示发布人与完整正文 */
            loadNoticeCache: function () {
                var self = this;
                API.noticePublished().then(function (list) {
                    var retry = [];
                    (list || []).forEach(function (n) {
                        if (!n || n.id == null) return;
                        if (n.content || n.publisher) {
                            self.noticeCache[n.id] = n;
                        } else {
                            retry.push(n.id);
                        }
                    });
                    retry.forEach(function (id) { self.fillNoticeDetail(id); });
                }).catch(function () {});
            },
            fillNoticeDetail: function (id) {
                var self = this;
                if (id == null || this.noticeCache['_d' + id]) return;
                this.noticeCache['_d' + id] = 1;
                API.noticeDetail(id).then(function (n) {
                    if (n && n.id != null) self.noticeCache[n.id] = n;
                }).catch(function () {});
            },

            msgNoticeTag: function (m) {
                if (!m) return '公告';
                var raw = m.title || '';
                var hit = raw.match(/^(.+?)[：:]/);
                if (hit) return hit[1].trim();
                var c = m.bizId != null ? this.noticeCache[m.bizId] : null;
                return (c && c.noticeType) || '公告';
            },
            msgNoticeTitle: function (m) {
                if (!m) return '';
                var raw = m.title || '';
                var hit = raw.match(/^(.+?)[：:]/);
                var t = hit ? raw.substring(hit[0].length).trim() : raw;
                var c = m.bizId != null ? this.noticeCache[m.bizId] : null;
                if (c && c.title) t = c.title;
                return t || '系统公告';
            },
            msgNoticeText: function (m) {
                if (!m) return '';
                var c = m.bizId != null ? this.noticeCache[m.bizId] : null;
                var txt = (c && c.content) || m.content || '';
                txt = String(txt).replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim();
                return txt;
            },

            buildNotice: function (m) {
                var c = m.bizId != null ? this.noticeCache[m.bizId] : null;
                var tag = this.msgNoticeTag(m);
                var ctype = (c && c.noticeType) || tag;
                var time = (c && (c.publishTime || c.createTime)) || m.createTime;
                return {
                    id: m.id,
                    bizType: m.bizType,
                    bizId: m.bizId,
                    tag: tag,
                    title: this.msgNoticeTitle(m),
                    content: (c && c.content) || m.content || '',
                    publisher: (c && (c.createByName || c.publisher)) || '',
                    time: time ? fmtDT(time) : '',
                    urgent: false,
                    /* 登录后补弹的历史公告不写「刚刚发布」，只有 SSE 实时推来的才算新 */
                    fresh: false
                };
            },

            enqueueNotice: function (n) {
                if (!n) return;
                if (this.noticeBusy(n)) return;
                if (this.noticePopup && String(this.noticePopup.bizId) === String(n.bizId) && n.bizId != null) return;
                this.noticeQueue.push(n);
                if (!this.noticePopup) this.showNextNotice();
            },
            showNextNotice: function () {
                if (!this.noticeQueue.length) { this.noticePopup = null; return; }
                var next = this.noticeQueue.shift();
                this.noticePopup = next;
                if (next.bizId != null && !this.noticeCache[next.bizId]) {
                    var self = this;
                    this.fillNoticeDetail(next.bizId);
                    API.noticeDetail(next.bizId).then(function (d) {
                        if (!d || d.id == null) return;
                        self.noticeCache[d.id] = d;
                        if (self.noticePopup && self.noticePopup.bizId === d.id) {
                            self.noticePopup.title = d.title || self.noticePopup.title;
                            self.noticePopup.content = d.content || self.noticePopup.content;
                            self.noticePopup.publisher = d.createByName || self.noticePopup.publisher;
                            self.noticePopup.urgent = /重要|紧急/.test(d.noticeType || self.noticePopup.tag);
                        }
                    }).catch(function () {});
                }
            },
            /* 记住这条公告本轮已经关过：内存 + sessionStorage 双写，刷新不重复打扰 */
            noticeMarkHandled: function (n) {
                var k = this.noticeKey(n);
                if (!k) return;
                this.noticeHandled[k] = 1;
                try {
                    sessionStorage.setItem(this.handledKey(), JSON.stringify(this.noticeHandled));
                } catch (e) {}
            },
            /* 关闭弹窗（右上角 X / 点遮罩）：只关，不改已读，红点保留，下次登录还会提醒 */
            snoozeNotice: function () {
                if (!this.noticePopup) return;
                this.noticeMarkHandled(this.noticePopup);
                this.noticeDismissed++;
                this.noticePopup = null;
                this.showNextNotice();
            },
            /* 我知道了：唯一会把公告标成已读的动作 */
            ackNotice: function () {
                var p = this.noticePopup;
                if (!p) return;
                this.noticeMarkHandled(p);
                this.ackNoticeId(p.bizId != null ? p.bizId : p.id);
                var self = this;

                /* 同业务键（含历史重复条）在本地的全部消息 */
                var sameBiz = this.messages.filter(function (x) {
                    return self.msgKey(x) === self.msgKey(p);
                });

                if (p.bizId != null) {
                    /* 后端按业务键批量标已读（含历史重复条），成功后本地同键消息一起置已读 */
                    API.messageReadByBiz(this.userId, 'NOTICE', p.bizId).then(function () {
                        sameBiz.forEach(function (m) { m.isRead = true; });
                    }).catch(function () {});
                } else if (typeof p.id === 'number') {
                    var t = sameBiz[0];
                    if (t) {
                        API.messageRead(t.id).then(function () { t.isRead = true; }).catch(function () {});
                    }
                }
                this.noticeDismissed++;
                this.noticePopup = null;
                this.showNextNotice();
            },

            /* 消息中心里点公告卡：弹窗看一眼，不跳转
               注意：这里不标已读，公告只有点「我知道了」才算确认过 */
            openNotice: function (m) {
                if (!m) return;
                var self = this;
                var n = this.buildNotice(m);
                /* 已读的公告在弹窗里不再显示「刚刚发布」 */
                n.fresh = !m.isRead;
                this.noticeQueue = [];
                this.noticeDismissed = 0;
                this.noticePopup = n;
                if (m.bizId != null && !this.noticeCache[m.bizId]) {
                    API.noticeDetail(m.bizId).then(function (d) {
                        if (!d || d.id == null) return;
                        self.noticeCache[d.id] = d;
                        if (self.noticePopup && self.noticePopup.bizId === d.id) {
                            self.noticePopup.title = d.title || self.noticePopup.title;
                            self.noticePopup.content = d.content || self.noticePopup.content;
                            self.noticePopup.publisher = d.createByName || self.noticePopup.publisher;
                        }
                    }).catch(function () {});
                }
            },

            /* 审批消息点进去，直接打开对应申请详情 */
            openApplyFromMessage: function (msg) {
                var map = { OVERTIME: 'overtime', TRIP: 'trip', LEAVE: 'leave', CLOCK_REPAIR: 'repair', REGULAR: 'regular', RESIGNATION: 'resignation' };
                var type = map[msg.bizType] || 'overtime';
                var self = this;
                this.msgDrawer = false;
                this.go('apply');
                this.applyTab = type;
                var tryOpen = function () {
                    var list = self.rowsOf(type) || [];
                    var hit = list.filter(function (r) { return String(r.id) === String(msg.bizId); })[0];
                    if (!hit) return false;
                    self.openDetail(self.decorateRow(hit));
                    return true;
                };
                if (tryOpen()) return;
                /* 列表还没拉到，等接口回来再打开 */
                this.loadApplies();
                var tries = 0;
                var timer = setInterval(function () {
                    tries++;
                    if (tryOpen() || tries > 12) clearInterval(timer);
                }, 250);
            },

            /* 统一的二次确认：返回 Promise，用户点“确定”才 resolve(true) */
            askConfirm: function (title, text, okText) {
                var self = this;
                return new Promise(function (resolve) {
                    self.confirmBox = { title: title, text: text, okText: okText, resolve: resolve };
                });
            },
            closeConfirm: function (ok) {
                var box = this.confirmBox;
                this.confirmBox = null;
                if (box && box.resolve) box.resolve(!!ok);
            },
            askClearRead: function () {
                var self = this;
                var n = this.msgReadCount;
                if (!n) return;
                this.askConfirm('清空已读消息', '将删除 ' + n + ' 条已读消息，未读消息不受影响。删除后无法恢复。', '删除 ' + n + ' 条')
                    .then(function (ok) { if (ok) self.deleteReadMessages(); });
            },
            askDeleteMessage: function (msg) {
                var self = this;
                this.askConfirm('删除这条消息', '「' + (msg.bizType === 'NOTICE' ? this.msgNoticeTitle(msg) : msg.title) + '」删除后无法恢复。', '删除')
                    .then(function (ok) { if (ok) self.deleteMessage(msg); });
            },

            deleteReadMessages: function () {
                var self = this;
                API.messageDeleteRead(this.userId).then(function () {
                    /* 以服务端为准回拉列表，避免本地已读标记与数据库不一致导致残留 */
                    self.loadMessages();
                    self.toast('已删除已读消息', 'ok');
                }).catch(function () { self.toast('删除失败', 'err'); });
            },

            connectSSE: function () {
                var self = this;
                if (!this.userId) return;
                try {
                    var url = '/message/sse?userId=' + this.userId;
                    var es = new EventSource(url);
                    es.addEventListener('hello', function () {});
                    es.addEventListener('calendar', function (ev) {
                        /* 管理员刚改了工作日历或排班：重拉日历与排班，页面不用刷；
                           改的不是当前看的月份就不打扰（排班不带月份，一律刷新） */
                        var d = {};
                        try { d = JSON.parse(ev.data); } catch (e) { d = {}; }
                        console.log('[SSE calendar] 收到推送:', ev.data);
                        if (d.yearMonth && self.calMonth && d.yearMonth !== self.calMonth) return;
                        self.loadCalendar();
                        if (self.page === 'attendance') {
                            self.toast(d.source === 'schedule' ? '排班已更新' : '工作日历已更新', 'ok');
                        }
                    });
                    es.addEventListener('notify', function (ev) {
                        var data = {};
                        try { data = JSON.parse(ev.data); } catch (e) { data = { title: ev.data }; }
                        console.log('[SSE notify] raw data:', ev.data, 'parsed:', data);

                        /* 后台把公告下线/删了：清掉这条消息，正在弹的也一起关掉 */
                        if (data.action === 'biz_deleted') {
                            var bType = data.bizType || 'NOTICE';
                            var bId = data.bizId;
                            self.messages = self.messages.filter(function (m) {
                                return !(m.bizType === bType && String(m.bizId) === String(bId));
                            });
                            self.noticeQueue = self.noticeQueue.filter(function (n) {
                                return String(n.bizId) !== String(bId);
                            });
                            if (self.noticePopup && String(self.noticePopup.bizId) === String(bId)) {
                                self.noticePopup = null;
                                self.showNextNotice();
                            }
                            return;
                        }

                        if (data.bizType === 'NOTICE' || data.popup) {
                            var rawTitle = data.title || '系统公告';
                            var tag = '公告';
                            var titleOnly = rawTitle;
                            var hit = rawTitle.match(/^(.+?)[：:]/);
                            if (hit) { tag = hit[1].trim(); titleOnly = rawTitle.substring(hit[0].length).trim(); }
                            var fresh = {
                                id: 'sse-' + Date.now(),
                                bizId: data.bizId,
                                tag: '公告',
                                title: titleOnly,
                                content: data.content || '',
                                publisher: data.senderName || '',
                                time: '刚刚',
                                urgent: false,
                                fresh: true
                            };
                            if (data.bizId != null) self.fillNoticeDetail(data.bizId);
                            self.enqueueNotice(fresh);
                        } else {
                            self.toast(data.title || '您有一条新消息', 'ok');
                        }
                        self.loadMessages();
                        self.loadApplies();
                    });
                    es.onerror = function () {
                        try { es.close(); } catch (e) {}
                        self.msgEventSource = null;
                        /* 1.5 秒就重连，别等太久（原来 8 秒，断线期间只能靠轮询） */
                        setTimeout(function () { self.connectSSE(); }, 1500);
                    };
                    this.msgEventSource = es;
                } catch (e) {}
            },

            openMessages: function () {
                /* 不再一打开就全部已读：公告要留给「稍后再看」，已读由用户自己点 */
                this.msgDrawer = true;
            },

            closeMessages: function () {
                this.confirmBox = null;
                this.msgDrawer = false;
            },

            markOneRead: function (msg) {
                if (!msg || msg.isRead) return;
                var self = this;
                API.messageRead(msg.id).then(function () {
                    /* 同业务键的本地消息一起置已读，避免历史重复条仍显示未读 */
                    self.messages.forEach(function (m) {
                        if (self.msgKey(m) === self.msgKey(msg)) m.isRead = true;
                    });
                }).catch(function () {});
            },

            clickMessage: function (msg) {
                /* 公告不在这里标已读：点开只是看看，点「我知道了」才算确认 */
                if (msg.bizType === 'NOTICE') {
                    this.openNotice(msg);
                    return;
                }
                this.markOneRead(msg);
                if (msg.bizType === 'OVERTIME' || msg.bizType === 'TRIP'
                        || msg.bizType === 'LEAVE' || msg.bizType === 'CLOCK_REPAIR'
                        || msg.bizType === 'RESIGNATION') {
                    this.openApplyFromMessage(msg);
                    return;
                }
                /* 出差报销这类暂时没有对应列表页，别让用户点了没反应 */
                this.toast('该类型申请暂不支持跳转，请到「我的申请」查看', '');
            },

            deleteMessage: function (msg) {
                var self = this;
                API.messageDelete(msg.id).then(function () {
                    self.loadMessages();
                    self.toast('已删除', 'ok');
                }).catch(function () { self.toast('删除失败', 'err'); });
            },

            clearAllMessages: function () {
                var self = this;
                API.messageDeleteAll(this.userId).then(function () {
                    self.loadMessages();
                    self.toast('已清空全部消息', 'ok');
                }).catch(function () { self.toast('清空失败', 'err'); });
            }
        },

        mounted: function () {
            this.boot();
            var self = this;
            /* 桌宠：恢复上次拖到的位置 */
            try {
                var fpos = JSON.parse(localStorage.getItem('hrm_ai_fab_pos') || 'null');
                if (fpos && typeof fpos.x === 'number' && typeof fpos.y === 'number') self.aiFabPos = fpos;
            } catch (err) {}
            /* 桌宠眼珠跟随：一帧最多算一次 */
            var fabRaf = 0, fabEv = null;
            window.addEventListener('mousemove', function (e) {
                fabEv = e;
                if (fabRaf) return;
                fabRaf = requestAnimationFrame(function () {
                    fabRaf = 0;
                    if (fabEv) self.aiFabTrack(fabEv);
                });
            });
            document.addEventListener('mouseout', function (e) {
                if (!e.relatedTarget && self.aiGhost) self.aiGhost = null;
            });
            window.addEventListener('resize', function () {
                if (!self.aiFabPos) return;
                var x = Math.min(self.aiFabPos.x, window.innerWidth - 80);
                var y = Math.min(self.aiFabPos.y, window.innerHeight - 80);
                self.aiFabPos = { x: Math.max(x, 6), y: Math.max(y, 6) };
            });
            /* 新手引导：进页面稍等一下弹气泡，几秒后自动收 */
            setTimeout(function () {
                if (!self.aiVisible) return;
                self.aiTipCheck();
                self.aiTipOn = true;
            }, 900);
            setTimeout(function () { self.aiTipOn = false; }, 9300);
            /* Esc 关掉对话框：鼠标拖远了也有一键关 */
            document.addEventListener('keydown', function (e) {
                if (e.key === 'Escape' && self.aiOpen) {
                    self.aiOpen = false;
                }
            });
            /* 窗口变小了别把浮窗留在屏幕外 */
            window.addEventListener('resize', function () {
                if (!self.aiPos) return;
                var x = Math.min(self.aiPos.x, window.innerWidth - 80);
                var y = Math.min(self.aiPos.y, window.innerHeight - 40);
                if (x !== self.aiPos.x || y !== self.aiPos.y) self.aiPos = { x: Math.max(x, 0), y: Math.max(y, 0) };
            });
        }
    });

    // 兜底：模板里某个表达式出错时，至少把错误留在控制台，便于定位，不静默白屏
    if (app && app.config) {
        app.config.errorHandler = function (err, vm, info) {
            console.error('[和序] 渲染出错:', info, err);
        };
    }

    app.mount('#app');
})();
