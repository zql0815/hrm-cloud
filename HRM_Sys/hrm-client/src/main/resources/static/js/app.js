/* =====================================================================
   HRM 员工门户 · 应用脚本
   技术栈：Vue 3（全局构建）+ axios + 原生 CSS
   数据来源：hrm-client 现有接口（见 js/api.js）
   ===================================================================== */
(function () {
    'use strict';

    var API = window.API;
    var Vue = window.Vue;
    var createApp = Vue.createApp;
    var ref = Vue.ref;
    var reactive = Vue.reactive;
    var computed = Vue.computed;
    var onMounted = Vue.onMounted;

    /* =================================================================
       1. 线性图标（24×24 viewBox，描边风格）
       ================================================================= */
    var ICONS = {
        dashboard: '<rect x="3.6" y="3.6" width="6.9" height="6.9" rx="1.6"/><rect x="13.5" y="3.6" width="6.9" height="6.9" rx="1.6"/><rect x="3.6" y="13.5" width="6.9" height="6.9" rx="1.6"/><rect x="13.5" y="13.5" width="6.9" height="6.9" rx="1.6"/>',
        projects: '<rect x="3" y="7.6" width="18" height="12" rx="2.4"/><path d="M9 7.6V6.1A1.6 1.6 0 0 1 10.6 4.5h2.8A1.6 1.6 0 0 1 15 6.1v1.5"/><path d="M3 12.4h18"/>',
        leave: '<rect x="3.6" y="5.2" width="16.8" height="14.6" rx="2.4"/><path d="M8 3.2v4M16 3.2v4M3.6 9.9h16.8"/><path d="M9.7 15.1l1.8 1.8 3.3-3.5"/>',
        members: '<circle cx="9.1" cy="8.1" r="3.1"/><path d="M3.7 19.2c0-3 2.4-5 5.4-5s5.4 2 5.4 5"/><circle cx="17.2" cy="9.3" r="2.2"/><path d="M15.7 19.2c.1-2.2 1.2-3.6 2.8-4 1.4.3 2.1 1.4 2.1 2.5"/>',
        time: '<circle cx="12" cy="12" r="8.4"/><path d="M12 7.6V12l3.2 2"/>',
        workflows: '<circle cx="6.2" cy="6" r="2.2"/><circle cx="6.2" cy="18" r="2.2"/><circle cx="17.8" cy="12" r="2.2"/><path d="M8.4 6h4.5a2.4 2.4 0 0 1 2.4 2.4v1.5M8.4 18h4.5a2.4 2.4 0 0 0 2.4-2.4v-1.5"/>',
        payroll: '<circle cx="12" cy="12" r="8.4"/><path d="M9.1 8.6l2.9 3.9 2.9-3.9"/><path d="M12 12.6v3.3M9.9 13.7h4.2M9.9 15.8h4.2"/>',
        invoices: '<rect x="5" y="3.6" width="14" height="16.8" rx="2"/><path d="M9 8.4h6M9 12h6M9 15.6h3.6"/>',
        billing: '<rect x="3" y="6.2" width="18" height="11.6" rx="2.4"/><path d="M3 10.2h18"/><path d="M6.4 14.8h2.6"/>',
        company: '<rect x="4.2" y="4" width="15.6" height="16.6" rx="2"/><rect x="7.6" y="7.7" width="2.2" height="2.2" rx=".7"/><rect x="14.2" y="7.7" width="2.2" height="2.2" rx=".7"/><rect x="7.6" y="12.1" width="2.2" height="2.2" rx=".7"/><rect x="14.2" y="12.1" width="2.2" height="2.2" rx=".7"/><path d="M10.4 20.6v-3.3h3.2v3.3"/>',
        help: '<circle cx="12" cy="12" r="8.4"/><path d="M9.7 9.8a2.4 2.4 0 1 1 3.1 2.3c-.5.2-.8.6-.8 1.2"/><circle cx="12" cy="16.4" r=".75"/>',
        settings: '<circle cx="12" cy="12" r="3"/><path d="M12 3.6v1.9M12 18.5v1.9M3.6 12h1.9M18.5 12h1.9M6 6l1.3 1.3M16.7 16.7L18 18M18 6l-1.3 1.3M7.3 16.7L6 18"/>',
        search: '<circle cx="10.4" cy="10.4" r="6"/><path d="M14.9 14.9l4 4"/>',
        plus: '<path d="M12 5.4v13.2M5.4 12h13.2"/>',
        bell: '<path d="M18 15.4V11a6 6 0 1 0-12 0v4.4L4.4 18h15.2z"/><path d="M10 20.4a2 2 0 0 0 4 0"/>',
        gift: '<rect x="3.6" y="9.4" width="16.8" height="11.2" rx="2"/><path d="M3.6 13.4h16.8M12 9.4v11.2"/><path d="M12 9.4c-.9-2.5-2.5-3.7-3.9-3.1-1.3.6-1 2.3 1.3 3.1zM12 9.4c.9-2.5 2.5-3.7 3.9-3.1 1.3.6 1 2.3-1.3 3.1z"/>',
        spark: '<path d="M12 4.2l1.5 4.2 4.2 1.5-4.2 1.5L12 15.6l-1.5-4.2L6.3 9.9 10.5 8.4z"/><path d="M18 15l.6 1.7 1.7.6-1.7.6-.6 1.7-.6-1.7-1.7-.6 1.7-.6z"/>',
        filter: '<path d="M3.9 5.4h16.2l-6.3 7.3v4.7l-3.6 1.8v-6.5z"/>',
        left: '<path d="M14.4 6.6L9 12l5.4 5.4"/>',
        right: '<path d="M9.6 6.6L15 12l-5.4 5.4"/>',
        down: '<path d="M6.6 9.6L12 15l5.4-5.4"/>',
        updown: '<path d="M8.2 9.6L12 5.8l3.8 3.8M15.8 14.4L12 18.2l-3.8-3.8"/>',
        close: '<path d="M6.4 6.4l11.2 11.2M17.6 6.4L6.4 17.6"/>',
        check: '<path d="M5.2 12.4l4.4 4.4L18.8 7.4"/>',
        edit: '<path d="M4.6 19.4h4L19 9a2.4 2.4 0 0 0-3.4-3.4L5 16z"/><path d="M14.4 6.8l2.8 2.8"/>',
        trash: '<path d="M4.8 7h14.4M9.4 7V5.4A1.4 1.4 0 0 1 10.8 4h2.4A1.4 1.4 0 0 1 14.6 5.4V7M6.4 7l.9 12.1A1.6 1.6 0 0 0 2.5 1.5h5.4a1.6 1.6 0 0 0 1.6-1.5L17.6 7"/>',
        logout: '<path d="M14.6 4.8H6.4A1.8 1.8 0 0 0 4.6 6.6v10.8A1.8 1.8 0 0 0 6.4 19.2h8.2"/><path d="M17 8.6l3.4 3.4-3.4 3.4M10.4 12h10"/>',
        upload: '<path d="M12 16.4V6.4M7.8 10.6L12 6.4l4.2 4.2"/><path d="M4.8 16v2.6A1.8 1.8 0 0 0 6.6 20.4h10.8a1.8 1.8 0 0 0 1.8-1.8V16"/>',
        calendar: '<rect x="3.6" y="5.4" width="16.8" height="14.6" rx="2.2"/><path d="M8 3.4v3.4M16 3.4v3.4M3.6 10h16.8"/>',
        users: '<circle cx="9.1" cy="8.1" r="3.1"/><path d="M3.7 19.2c0-3 2.4-5 5.4-5s5.4 2 5.4 5"/><circle cx="17.2" cy="9.3" r="2.2"/><path d="M15.7 19.2c.1-2.2 1.2-3.6 2.8-4 1.4.3 2.1 1.4 2.1 2.5"/>',
        wallet: '<rect x="3.4" y="6.4" width="17.2" height="11.6" rx="2.4"/><path d="M3.4 10h17.2M15.6 14.4h2"/>',
        hold: '<rect x="3.6" y="5" width="16.8" height="14" rx="2.4" stroke-dasharray="3 3"/><path d="M12 9.2v4.4M12 16.4v.1"/>',
        dots: '<circle cx="5.6" cy="12" r="1.2"/><circle cx="12" cy="12" r="1.2"/><circle cx="18.4" cy="12" r="1.2"/>',
        clock: '<circle cx="12" cy="12" r="8.4"/><path d="M12 7.2V12l3.4 2.1"/>',
        checkin: '<path d="M3.6 12l3.6 3.6 7.2-7.2"/><rect x="3.6" y="3.6" width="16.8" height="16.8" rx="2.4"/><path d="M3.6 8.4h16.8"/>',
        chart: '<path d="M4 18V10M10 18V6M16 18v-8M22 18H3.6"/>'

    };

    var HIcon = {
        props: { n: { type: String, default: 'dashboard' } },
        computed: {
            markup: function () { return ICONS[this.n] || ICONS.hold; }
        },
        template: '<svg class="icsvg" viewBox="0 0 24 24" v-html="markup"></svg>'
    };

    /* =================================================================
       2. 通用工具
       ================================================================= */
    var WEEK_CN = ['日', '一', '二', '三', '四', '五', '六'];

    function pad(n) { return n < 10 ? '0' + n : '' + n; }

    function ymd(d) {
        return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
    }

    function parseDate(v) {
        if (!v) return null;
        if (v instanceof Date) return v;
        var s = String(v).replace('T', ' ');
        var m = s.match(/(\d{4})[-/](\d{1,2})[-/](\d{1,2})/);
        if (!m) return null;
        return new Date(+m[1], +m[2] - 1, +m[3]);
    }

    function dtText(v) {
        if (!v) return '—';
        return String(v).replace('T', ' ').slice(0, 16);
    }

    function dateText(v) {
        if (!v) return '—';
        return String(v).replace('T', ' ').slice(0, 10);
    }

    function timeText(v) {
        var s = String(v || '').replace('T', ' ');
        var m = s.match(/(\d{1,2}):(\d{2})/);
        return m ? m[0] : '';
    }

    function fmtInt(v) {
        try { return Number(v || 0).toLocaleString('zh-CN'); } catch (e) { return String(v || 0); }
    }

    function fmtMoney(v) {
        if (v === null || v === undefined || v === '') return '—';
        var n = Number(v);
        if (isNaN(n)) return String(v);
        return '¥' + n.toLocaleString('zh-CN', { maximumFractionDigits: 0 });
    }

    function ratio(a, b) {
        if (!b) return 0;
        return Math.round((a / b) * 100);
    }

    function monthKey(v) {
        var s = String(v || '').replace('T', ' ');
        return s.slice(0, 7);
    }

    function toSql(v) {
        if (!v) return '';
        var s = String(v).replace('T', ' ');
        if (s.length === 16) s += ':00';
        return s;
    }

    function toLocalInput(v) {
        if (!v) return '';
        return String(v).replace('T', ' ').slice(0, 16).replace(' ', 'T');
    }

    function decidePager(current, total) {
        var out = [];
        if (!total) return out;
        var start = Math.max(1, current - 2);
        var end = Math.min(total, start + 4);
        if (end - start < 4) start = Math.max(1, end - 4);
        for (var i = start; i <= end; i++) out.push(i);
        return out;
    }

    var AVA_BG = ['#ECF1F8', '#F2EDFB', '#EAF5EE', '#FBF0E7', '#F1F0E9', '#E9F4F4', '#F6EDF2'];

    function avaStyleOf(u) {
        var s = String((u && (u.realName || u.username)) || '?');
        var h = 0;
        for (var i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) % 997;
        return { background: AVA_BG[h % AVA_BG.length] };
    }

    function initialOf(u) {
        var s = String((u && (u.realName || u.username)) || '?');
        return s.charAt(0).toUpperCase();
    }

    function sortByCreateTimeDesc(a, b) {
        var ta = a.createTime || a.create_time || a.id || 0;
        var tb = b.createTime || b.create_time || b.id || 0;
        if (typeof ta === 'string') ta = new Date(ta).getTime() || 0;
        if (typeof tb === 'string') tb = new Date(tb).getTime() || 0;
        return tb - ta;
    }

    /* ---------------- 审批状态 ---------------- */
    function auditInfo(status) {
        var v = (status === null || status === undefined || status === '') ? 'pending' : String(status).trim().toLowerCase();
        if (['1', 'pass', 'passed', 'approve', 'approved', 'agree', 'ok', '通过', '已通过', '审批通过'].indexOf(v) > -1) {
            return { text: '已通过', tone: 'pill-green', key: 'approved' };
        }
        if (['2', '3', 'reject', 'rejected', 'refuse', 'refused', 'deny', '驳回', '拒绝', '已驳回'].indexOf(v) > -1) {
            return { text: '已驳回', tone: 'pill-red', key: 'rejected' };
        }
        if (['-1', 'cancel', 'cancelled', 'revoke', '撤销', '已撤销'].indexOf(v) > -1) {
            return { text: '已撤销', tone: 'pill-gray', key: 'cancel' };
        }
        return { text: '待审批', tone: 'pill-amber', key: 'pending' };
    }

    function empInfo(u) {
        if (!u) return { text: '—', tone: 'pill-gray' };
        if (u.resignDate) return { text: '离职', tone: 'pill-red' };
        if (u.status === 0) return { text: '停用', tone: 'pill-gray' };
        if (!u.formalDate) return { text: '试用', tone: 'pill-violet' };
        return { text: '在职', tone: 'pill-green' };
    }

    var app = createApp({
        setup: function () {
            /* ============ 基础状态 ============ */
            var railCollapsed = ref(false);
            var route = ref('dashboard');
            var sub = ref('');
            var loading = ref(true);
            var offline = ref(false);
            var toasts = ref([]);

            // 员工门户：只保留自助业务（申请、通讯录、我的资料）
            // 管理类业务（员工增删改、组织维护、审批）在 hrm-admin 管理端
            var nav = [
                { key: 'dashboard', label: '工作台', icon: 'dashboard' },
                {
                    key: 'members', label: '通讯录', icon: 'members',
                    children: [{ key: 'roster', label: '员工名册' }, { key: 'org', label: '组织架构' }]
                },
                {
                    key: 'attendance', label: '考勤', icon: 'clock',
                    children: [
                        { key: 'records', label: '考勤记录' },
                        { key: 'leave', label: '请假申请' },
                        { key: 'repair', label: '补卡申请' }
                    ]
                },
                {
                    key: 'time', label: '我的申请', icon: 'time',
                    children: [
                        { key: 'overtime', label: '加班申请' },
                        { key: 'trips', label: '出差记录' },
                        { key: 'resignation', label: '离职申请' }
                    ]
                }
            ];
            var openKeys = reactive({ members: false, attendance: false, time: false, company: false });

            var me = reactive({ id: null, username: '', realName: '', avatar: '', roleKey: '' });
            var profile = ref(null);

            var directory = ref([]);
            var userTotal = ref(0);
            var depts = ref([]);
            var posts = ref([]);
            var overtimeAllList = ref([]);
            var overtimeMineList = ref([]);
            var tripsAll = ref([]);
            var tripsAllTotal = ref(0);
            var resignationAllList = ref([]);
            var resignationMineList = ref([]);
            var resignationStatus = ref('');
            var resignationFormOpen = ref(false);
            var resignationFormError = ref('');
            var resignationSaving = ref(false);
            var resignationForm = reactive({
                id: null, title: '', resignType: '主动', expectLeaveDate: '',
                handoverPersonId: null, reason: ''
            });

            /* ============ 请假 / 补卡 ============ */
            var LEAVE_TYPES = ['年假', '事假', '病假', '调休', '婚假', '丧假', '产假', '陪产假'];

            var leaveFormError = ref('');

            var repairFormError = ref('');

            /* ============ 考勤相关 ============ */
            var todayAttendance = ref(null);
            var todayClockLogs = ref([]);
            var clockLoading = ref(false);
            var clockNowLoading = ref(false);
            var attendanceList = ref([]);
            var attendanceSummary = ref({});
            var attendanceMonth = ref(new Date().toISOString().slice(0, 7));
            var attendanceLoading = ref(false);
            var leaveList = ref([]);
            var leaveStatus = ref('');
            var leaveLoading = ref(false);
            var leaveForm = reactive({ leaveType: '事假', startTime: '', endTime: '', reason: '' });
            var leaveSaving = ref(false);
            var repairList = ref([]);
            var repairLoading = ref(false);
            var repairForm = reactive({ targetDate: '', clockType: 'IN', targetTime: '', reason: '' });
            var repairSaving = ref(false);

            /* ============ 顶栏 ============ */
            var q = ref('');
            var searchFocused = ref(false);
            var notifOpen = ref(false);
            var orgMenuOpen = ref(false);
            var aiOpen = ref(false);

            /* ============ 工作台 ============ */
            var weekAnchor = ref(new Date());
            var selDay = ref(ymd(new Date()));
            var chartRange = ref('6');
            var chartScope = ref('mine');
            var empSearch = ref('');
            var empStatus = ref('');

            /* ============ 成员 ============ */
            var memberQuery = ref('');
            var memberStatus = ref('');
            var memberPage = ref(1);
            var memberSize = ref(10);
            var memberTotal = ref(0);
            var memberPages = ref(1);
            var memberRows = ref([]);
            var memberLoading = ref(false);

            var memberFormOpen = ref(false);
            var memberFormMode = ref('add');
            var memberFormError = ref('');
            var memberSaving = ref(false);
            var memberForm = reactive({
                id: null, username: '', password: '', realName: '', empNo: '',
                sex: 2, phone: '', email: '', deptId: '', postId: '',
                hireDate: '', formalDate: '', resignDate: '', status: 1
            });

            /* ============ 抽屉 / 确认框 ============ */
            var drawer = ref(null);
            var drawerLoading = ref(false);
            var confirmBox = ref(null);

            /* ============ 考勤工时 ============ */
            var otScope = ref('mine');
            var otStatus = ref('');
            var otFormOpen = ref(false);
            var otFormError = ref('');
            var otSaving = ref(false);
            var otForm = reactive({ id: null, title: '', start: '', end: '', location: '', reason: '' });

            var tripsPaged = ref([]);
            var tripsPage = ref(1);
            var tripsPages = ref(1);
            var tripsTotal = ref(0);
            var tripsLoading = ref(false);
            var tripStatus = ref('');

            var tripFormOpen = ref(false);
            var tripFormError = ref('');
            var tripSaving = ref(false);
            var tripForm = reactive({
                id: null, title: '', destination: '', transportType: '',
                start: '', end: '', reason: '',
                hotelFee: null, transportFee: null
            });

            /* ============ 审批流 ============ */
            var flowType = ref('');
            var flowStatus = ref('');

            /* ============ 设置 ============ */
            var profileForm = reactive({
                id: null, username: '', realName: '', empNo: '', sex: 2, phone: '', email: '',
                emergencyContact: '', emergencyPhone: '', deptName: '', postName: '', hireDate: '', formalDate: ''
            });
            var profileSaving = ref(false);
            var avatarUploading = ref(false);
            var fileInput = ref(null);

            /* ============ 打卡 ============ */
            var clockNow = ref(new Date());
            var clockLogs = ref([]);
            var attendanceToday = ref(null);
            var clockTickTimer = null;


            /* ============ 提示 ============ */
            function toast(msg, type) {
                var id = Date.now() + Math.random();
                toasts.value.push({ id: id, msg: msg, type: type || 'ok' });
                setTimeout(function () {
                    toasts.value = toasts.value.filter(function (t) { return t.id !== id; });
                }, 2400);
            }
            window.hrmToast = toast;

            /* ============ 路由 ============ */
            function applyRoute(key, child) {
                route.value = key;
                var item = null;
                nav.forEach(function (n) { if (n.key === key) item = n; });
                if (item && item.children && item.children.length) {
                    var kids = item.children;
                    var chosen = child || (kids[0] && kids[0].key);
                    sub.value = chosen || '';
                    var has = kids.some(function (k) { return k.key === sub.value; });
                    if (!has) sub.value = kids[0].key;
                    openKeys[key] = true;
                } else {
                    sub.value = child || '';
                }
                var hash = '#/' + key + (sub.value ? '/' + sub.value : '');
                try { history.replaceState(null, '', hash); } catch (e) { /* ignore */ }
            }

            function go(key, child) {
                applyRoute(key, child);
                onRouteChanged();
            }

            function clickNav(item) {
                if (item.children && item.children.length) {
                    if (route.value === item.key) {
                        openKeys[item.key] = !openKeys[item.key];
                    } else {
                        openKeys[item.key] = true;
                        go(item.key, item.children[0].key);
                    }
                } else {
                    go(item.key);
                }
            }

            function isActive(key) { return route.value === key; }
            function subActive(key, child) { return route.value === key && sub.value === child; }

            /* ============ 顶栏问候 ============ */
            var greeting = computed(function () {
                var h = new Date().getHours();
                var word = h < 6 ? '夜深了' : h < 11 ? '早上好' : h < 13 ? '中午好' : h < 18 ? '下午好' : '晚上好';
                return word;
            });
            var todayLabel = computed(function () {
                var d = new Date();
                return d.getFullYear() + ' 年 ' + (d.getMonth() + 1) + ' 月 ' + d.getDate() + ' 日 · 星期' + WEEK_CN[d.getDay()];
            });
            var roleText = computed(function () {
                var k = String(me.roleKey || '');
                if (k.indexOf('admin') > -1) return '系统管理员';
                if (k.indexOf('hr') > -1) return '人事专员';
                if (k.indexOf('leader') > -1) return '部门主管';
                if (k.indexOf('emp') > -1) return '员工';
                return '员工';
            });

            /* ============ 员工索引 ============ */
            function deptNameOf(u) {
                if (!u) return '未分配';
                if (u.deptName) return u.deptName;
                var find = depts.value.filter(function (d) { return Number(d.id) === Number(u.deptId); })[0];
                return find ? find.deptName : '未分配';
            }
            function postNameOf(u) {
                if (!u) return '—';
                if (u.postName) return u.postName;
                var find = posts.value.filter(function (p) { return Number(p.id) === Number(u.postId); })[0];
                return find ? find.postName : '—';
            }
            function nameOf(userId) {
                var u = directory.value.filter(function (x) { return Number(x.id) === Number(userId); })[0];
                return u ? (u.realName || u.username) : ('员工 #' + userId);
            }
            function userOf(userId) {
                return directory.value.filter(function (x) { return Number(x.id) === Number(userId); })[0] || null;
            }

            /* ============ 工作台：日历 ============ */
            var weekDays = computed(function () {
                var anchor = weekAnchor.value;
                var start = new Date(anchor.getFullYear(), anchor.getMonth(), anchor.getDate());
                start.setDate(start.getDate() - start.getDay());
                var todayK = ymd(new Date());
                var out = [];
                for (var i = 0; i < 7; i++) {
                    var d = new Date(start.getFullYear(), start.getMonth(), start.getDate() + i);
                    var key = ymd(d);
                    out.push({
                        key: key,
                        w: WEEK_CN[d.getDay()],
                        n: pad(d.getDate()),
                        today: key === todayK,
                        has: schedItems.value.some(function (it) { return it.date === key; })
                    });
                }
                return out;
            });

            var weekTitle = computed(function () {
                var a = weekAnchor.value;
                return a.getFullYear() + ' 年 ' + (a.getMonth() + 1) + ' 月';
            });

            function shiftWeek(days) {
                var a = weekAnchor.value;
                var next = new Date(a.getFullYear(), a.getMonth(), a.getDate() + days);
                weekAnchor.value = next;
                selDay.value = ymd(next);
            }

            var selDayLabel = computed(function () {
                var d = parseDate(selDay.value);
                if (!d) return '';
                return d.getFullYear() + '年' + (d.getMonth() + 1) + '月' + d.getDate() + '日 · 星期' + WEEK_CN[d.getDay()];
            });

            var schedItems = computed(function () {
                var out = [];
                overtimeAllList.value.forEach(function (o) {
                    var info = auditInfo(o.auditStatus);
                    out.push({
                        type: 'ot',
                        id: o.id,
                        raw: o,
                        date: dateText(o.startTime),
                        title: o.title || '加班申请',
                        desc: o.reason || o.overtimeLocation || '未填写加班说明',
                        time: (timeText(o.startTime) || '—') + ' – ' + (timeText(o.endTime) || '—'),
                        status: info.text,
                        tone: info.tone
                    });
                });
                tripsAll.value.forEach(function (t) {
                    var info = auditInfo(t.auditStatus);
                    out.push({
                        type: 'trip',
                        id: t.id,
                        raw: t,
                        date: dateText(t.startTime),
                        title: t.title || '出差申请',
                        desc: (t.destination || '未填写目的地') + ' · ' + (t.transportType || '未填写交通方式'),
                        time: (timeText(t.startTime) || '—') + ' – ' + (timeText(t.endTime) || '—'),
                        status: info.text,
                        tone: info.tone
                    });
                });
                return out;
            });

            var dayItems = computed(function () {
                return schedItems.value.filter(function (it) { return it.date === selDay.value; });
            });

            /* ============ 工作台：趋势 ============ */
            var chartData = computed(function () {
                var months = [];
                var count = Number(chartRange.value) || 6;
                var now = new Date();
                for (var i = count - 1; i >= 0; i--) {
                    var d = new Date(now.getFullYear(), now.getMonth() - i, 1);
                    months.push({
                        key: d.getFullYear() + '-' + pad(d.getMonth() + 1),
                        label: (d.getMonth() + 1) + '月',
                        ot: 0,
                        trip: 0
                    });
                }
                var scopeMine = chartScope.value === 'mine';
                overtimeAllList.value.forEach(function (o) {
                    if (scopeMine && Number(o.userId) !== Number(me.id)) return;
                    var k = monthKey(o.startTime);
                    months.forEach(function (m) { if (m.key === k) m.ot++; });
                });
                tripsAll.value.forEach(function (t) {
                    if (scopeMine && Number(t.userId) !== Number(me.id)) return;
                    var k = monthKey(t.startTime);
                    months.forEach(function (m) { if (m.key === k) m.trip++; });
                });
                var max = 1;
                months.forEach(function (m) { max = Math.max(max, m.ot, m.trip); });
                months.forEach(function (m) {
                    m.h1 = m.ot ? Math.max(6, Math.round((m.ot / max) * 100)) : 0;
                    m.h2 = m.trip ? Math.max(6, Math.round((m.trip / max) * 100)) : 0;
                });
                return months;
            });

            var chartEmpty = computed(function () {
                return chartData.value.every(function (m) { return !m.ot && !m.trip; });
            });

            /* ============ 工作台：指标 ============ */
            function monthOf(v) {
                var s = String(v || '').slice(0, 7);
                var now = new Date();
                return s === (now.getFullYear() + '-' + pad(now.getMonth() + 1));
            }

            var stats = computed(function () {
                var mine = overtimeMineList.value;
                var otMonth = mine.filter(function (o) { return monthOf(o.startTime); });
                var hours = 0;
                otMonth.forEach(function (o) { hours += Number(otHours(o)) || 0; });
                var pending = mine.filter(function (o) { return auditInfo(o.auditStatus).key === 'pending'; }).length;
                var approved = mine.filter(function (o) { return auditInfo(o.auditStatus).key === 'approved'; }).length;
                return [
                    { label: '本月加班', value: (Math.round(hours * 10) / 10) + '', delta: otMonth.length, icon: 'time', unit: '小时 · 本月提交' },
                    { label: '待审批', value: fmtInt(pending), delta: 0, icon: 'workflows', unit: '条 · 等待处理' },
                    { label: '已通过', value: fmtInt(approved), delta: 0, icon: 'check', unit: '条 · 历史累计' }
                ];
            });

            var employment = computed(function () {
                var ot = overtimeMineList.value.length;
                var trip = tripsAll.value.filter(function (t) { return me.id !== null && Number(t.userId) === Number(me.id); }).length;
                var other = leaveList.value.length + repairList.value.length;
                var total = ot + trip + other || 1;
                return [
                    { name: '加班申请', count: ot, pct: ratio(ot, total), color: 'green' },
                    { name: '出差记录', count: trip, pct: ratio(trip, total), color: 'amber' },
                    { name: '请假 / 补卡', count: other, pct: ratio(other, total), color: 'sand' }
                ].map(function (s) {
                    s.dots = Math.max(0, Math.min(30, Math.round((s.count / total) * 30)));
                    return s;
                });
            });

            var dashUsers = computed(function () {
                var kw = empSearch.value.trim().toLowerCase();
                var st = empStatus.value;
                var list = directory.value.filter(function (u) {
                    if (kw) {
                        var hay = [u.realName, u.username, u.empNo, u.phone, u.email].join(' ').toLowerCase();
                        if (hay.indexOf(kw) === -1) return false;
                    }
                    if (st === '1' && !(u.status === 1 && !u.resignDate)) return false;
                    if (st === '0' && u.status !== 0) return false;
                    if (st === 'probation' && !(!u.formalDate && !u.resignDate && u.status === 1)) return false;
                    if (st === 'resign' && !u.resignDate) return false;
                    return true;
                });
                return list.slice(0, 6);
            });

            /* ============ 成员：概览数字 ============ */
            var memberKpis = computed(function () {
                var list = directory.value;
                var total = userTotal.value || list.length;
                var active = list.filter(function (u) { return u.status === 1 && !u.resignDate; }).length;
                var probation = list.filter(function (u) { return !u.formalDate && !u.resignDate && u.status === 1; }).length;
                var left = list.filter(function (u) { return !!u.resignDate || u.status === 0; }).length;
                return { total: total, active: active, probation: probation, left: left };
            });

            /* ============ 顶栏搜索 ============ */
            var searchResults = computed(function () {
                var kw = q.value.trim().toLowerCase();
                if (!kw) return [];
                // 只按姓名匹配：员工端不拿工号、手机号、邮箱做检索
                return directory.value.filter(function (u) {
                    return String(u.realName || u.username || '').toLowerCase().indexOf(kw) > -1;
                }).slice(0, 6);
            });

            function focusSearch() {
                var el = document.getElementById('globalSearch');
                if (el) el.focus();
            }

            function pickSearchUser(u) {
                q.value = '';
                searchFocused.value = false;
                go('members', 'roster');
                openMember(u);
            }

            /* ============ 待审批（只看我自己的申请） ============ */
            var pendingList = computed(function () {
                var out = [];
                overtimeMineList.value.forEach(function (o) {
                    if (auditInfo(o.auditStatus).key === 'pending') {
                        out.push({ kind: '加班', title: o.title || '加班申请', who: '我', time: dtText(o.createTime) });
                    }
                });
                return out;
            });
            var pendingCount = computed(function () { return pendingList.value.length; });

            /* ============ AI 数据速览（只统计我自己的数据） ============ */
            var aiSummary = computed(function () {
                var mine = overtimeMineList.value;
                var mon = mine.filter(function (o) { return monthOf(o.startTime); });
                var hours = 0;
                mon.forEach(function (o) { hours += Number(otHours(o)) || 0; });
                var pending = mine.filter(function (o) { return auditInfo(o.auditStatus).key === 'pending'; }).length;
                var approved = mine.filter(function (o) { return auditInfo(o.auditStatus).key === 'approved'; }).length;
                var lines = [];
                lines.push('你本月提交加班 ' + mon.length + ' 条，合计 ' + (Math.round(hours * 10) / 10) + ' 小时。');
                lines.push('当前待审批 ' + pending + ' 条，历史已通过 ' + approved + ' 条。');
                lines.push('请假记录 ' + leaveList.value.length + ' 条，补卡记录 ' + repairList.value.length + ' 条。');
                return {
                    mine: mine.length, pending: pending, approved: approved,
                    monthHours: Math.round(hours * 10) / 10, monthCount: mon.length,
                    leave: leaveList.value.length, repair: repairList.value.length,
                    lines: lines
                };
            });

            /* =================================================================
               数据加载
               ================================================================= */
            function fillMeFromToken() {
                var token = localStorage.getItem(API.TOKEN_KEY);
                if (!token) return false;
                var payload = API.decodeToken(token);
                me.id = payload.userId || Number(localStorage.getItem('userId')) || null;
                me.username = payload.username || localStorage.getItem('username') || '';
                me.realName = localStorage.getItem('realName') || me.username;
                me.roleKey = payload.roleKey || '';
                me.avatar = localStorage.getItem('avatar') || '';
                return true;
            }

            function loadTripsAll() {
                return API.tripPage(1, 200).then(function (d) {
                    tripsAll.value = (d && d.list) || [];
                    tripsAllTotal.value = (d && d.total) || tripsAll.value.length;
                });
            }

            function loadCore() {
                loading.value = true;
                // 离线 / 详情接口失败时，先用登录身份兜底，避免资料页空白
                if (!profileForm.username) profileForm.username = me.username || '';
                if (!profileForm.realName) profileForm.realName = me.realName || '';
                var tasks = [];
                tasks.push(API.userList({ pageNum: 1, pageSize: 500 }).then(function (d) {
                    directory.value = (d && d.list) || [];
                    userTotal.value = (d && d.total) || directory.value.length;
                }).catch(function () { offline.value = true; }));
                tasks.push(API.deptList().then(function (d) { depts.value = d || []; }).catch(function () {}));
                tasks.push(API.postList().then(function (d) { posts.value = d || []; }).catch(function () {}));
                tasks.push(API.overtimeAll().then(function (d) { overtimeAllList.value = (d || []).sort(sortByCreateTimeDesc); }).catch(function () {}));
                tasks.push(loadTripsAll().catch(function () {}));
                tasks.push(API.resignationAll().then(function (d) { resignationAllList.value = (d || []).sort(sortByCreateTimeDesc); }).catch(function () {}));
                if (me.id) {
                    tasks.push(API.overtimeMine(me.id).then(function (d) { overtimeMineList.value = (d || []).sort(sortByCreateTimeDesc); }).catch(function () {}));
                    tasks.push(API.resignationMine(me.id).then(function (d) { resignationMineList.value = (d || []).sort(sortByCreateTimeDesc); }).catch(function () {}));
                    tasks.push(API.userDetail(me.id).then(function (u) {
                        profile.value = u;
                        if (u) {
                            if (u.avatar) { me.avatar = u.avatar; localStorage.setItem('avatar', u.avatar); }
                            if (u.realName) { me.realName = u.realName; localStorage.setItem('realName', u.realName); }
                            fillProfileForm(u);
                        }
                    }).catch(function () {}));
                    tasks.push(loadTodayClock().catch(function () {}));
                    tasks.push(loadTodayAttendance().catch(function () {}));
                    tasks.push(loadLeaveList().catch(function () {}));
                    tasks.push(loadRepairList().catch(function () {}));
                }
                Promise.allSettled ? Promise.allSettled(tasks).then(function () { loading.value = false; })
                    : Promise.all(tasks).then(function () { loading.value = false; }).catch(function () { loading.value = false; });
            }

            function reloadOvertime() {
                API.overtimeAll().then(function (d) { overtimeAllList.value = (d || []).sort(sortByCreateTimeDesc); }).catch(function () {});
                if (me.id) API.overtimeMine(me.id).then(function (d) { overtimeMineList.value = (d || []).sort(sortByCreateTimeDesc); }).catch(function () {});
            }

            function reloadResignation() {
                API.resignationAll().then(function (d) { resignationAllList.value = (d || []).sort(sortByCreateTimeDesc); }).catch(function () {});
                if (me.id) API.resignationMine(me.id).then(function (d) { resignationMineList.value = (d || []).sort(sortByCreateTimeDesc); }).catch(function () {});
            }

            /* =================================================================
               打卡
               ================================================================= */

            function loadTodayClock() {
                if (!me.id) return Promise.resolve();
                var today = ymd(new Date());
                return Promise.all([
                    API.attendanceOne(me.id, today).then(function (d) { attendanceToday.value = d || null; }).catch(function () { attendanceToday.value = null; }),
                    API.attendanceClockList(me.id, today).then(function (d) { clockLogs.value = d || []; }).catch(function () { clockLogs.value = []; })
                ]);
            }

            var clockDisplay = computed(function () {
                var d = clockNow.value;
                return pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds());
            });

            var clockDateLabel = computed(function () {
                var d = clockNow.value;
                return (d.getMonth() + 1) + '月' + d.getDate() + '日 · 周' + WEEK_CN[d.getDay()];
            });

            var clockDoneCount = computed(function () {
                return clockLogs.value ? clockLogs.value.length : 0;
            });

            var nextClockType = computed(function () {
                var logs = clockLogs.value || [];
                if (logs.length >= 4) return null;
                var hasIn = logs.filter(function (l) { return String(l.clockType) === 'IN'; }).length;
                var hasOut = logs.filter(function (l) { return String(l.clockType) === 'OUT'; }).length;
                if (hasIn === hasOut) return 'IN';
                return 'OUT';
            });

            var clockSlots = computed(function () {
                var logs = clockLogs.value || [];
                var count = logs.length;
                var slots = [];
                var order = ['IN', 'OUT', 'IN', 'OUT'];
                var labels = ['上班', '午休下班', '午休上班', '下班'];
                for (var i = 0; i < 4; i++) {
                    var log = logs[i] || null;
                    var remark = '';
                    if (log) {
                        if (log.status === 'LATE') remark = '迟到';
                        else if (log.status === 'EARLY') remark = '早退';
                        else if (log.status === 'NORMAL') remark = '正常';
                        else remark = log.remark || '';
                    }
                    slots.push({
                        seq: i,
                        type: order[i],
                        label: labels[i],
                        done: !!log,
                        time: log ? timeText(log.clockTime) : '',
                        remark: remark,
                        isNext: i === count
                    });
                }
                return slots;
            });

            var clockNextTip = computed(function () {
                if (clockDoneCount.value >= 4) return '今日已完成全部打卡';
                var t = nextClockType.value;
                if (t === 'IN') return '下一次：上班打卡';
                if (t === 'OUT') return '下一次：下班打卡';
                return '';
            });

            var canClock = computed(function () {
                return clockDoneCount.value < 4 && !clockLoading.value;
            });

            function doClock(evt) {
                if (!canClock.value || !me.id) return;
                var type = nextClockType.value;
                if (!type) return;
                clockLoading.value = true;
                var payload = {
                    userId: me.id,
                    clockType: type,
                    location: '员工门户'
                };
                API.attendanceClock(payload).then(function (res) {
                    clockLoading.value = false;
                    loadTodayClock().then(function () {
                        if (evt && evt.target) {
                            var btn = evt.target.closest('.clock-btn');
                            if (btn) {
                                var r = document.createElement('span');
                                r.className = 'ripple';
                                var rect = btn.getBoundingClientRect();
                                var size = Math.max(rect.width, rect.height);
                                r.style.width = r.style.height = size + 'px';
                                r.style.left = (evt.clientX - rect.left - size / 2) + 'px';
                                r.style.top = (evt.clientY - rect.top - size / 2) + 'px';
                                btn.appendChild(r);
                                setTimeout(function () { if (r.parentNode) r.parentNode.removeChild(r); }, 560);
                            }
                        }
                    });
                    if (res && res.message) toast(res.message, 'ok');
                    else toast('打卡成功', 'ok');
                }).catch(function (err) {
                    clockLoading.value = false;
                    toast(err.message || '打卡失败', 'err');
                });
            }

            /* =================================================================


               成员
               ================================================================= */
            function loadMembers(page) {
                var p = page || 1;
                memberLoading.value = true;
                var params = { pageNum: p, pageSize: memberSize.value };
                if (memberStatus.value !== '') params.status = Number(memberStatus.value);
                var kw = memberQuery.value.trim();
                if (kw) {
                    if (/^\d{4,}$/.test(kw)) params.phone = kw;
                    else params.realName = kw;
                }
                return API.userList(params).then(function (d) {
                    memberRows.value = (d && d.list) || [];
                    memberTotal.value = (d && d.total) || 0;
                    memberPages.value = (d && d.pages) || 1;
                    memberPage.value = (d && d.pageNum) || p;
                    memberLoading.value = false;
                }).catch(function (err) {
                    memberLoading.value = false;
                    toast(err.message || '加载员工列表失败', 'err');
                });
            }

            function openMember(u) {
                if (!u) return;
                drawerLoading.value = true;
                drawer.value = { type: 'member', title: '员工详情', data: u };
                if (u.id) {
                    API.userDetail(u.id).then(function (detail) {
                        if (drawer.value && drawer.value.type === 'member') {
                            drawer.value.data = detail || u;
                        }
                        drawerLoading.value = false;
                    }).catch(function () { drawerLoading.value = false; });
                } else {
                    drawerLoading.value = false;
                }
            }

            function closeDrawer() { drawer.value = null; }

            function resetMemberForm() {
                memberForm.id = null;
                memberForm.username = '';
                memberForm.password = '';
                memberForm.realName = '';
                memberForm.empNo = '';
                memberForm.sex = 2;
                memberForm.phone = '';
                memberForm.email = '';
                memberForm.deptId = '';
                memberForm.postId = '';
                memberForm.hireDate = '';
                memberForm.formalDate = '';
                memberForm.resignDate = '';
                memberForm.status = 1;
                memberFormError.value = '';
            }

            function openMemberForm(mode, u) {
                resetMemberForm();
                memberFormMode.value = mode || 'add';
                if (mode === 'edit' && u) {
                    var apply = function (src) {
                        memberForm.id = src.id;
                        memberForm.username = src.username || '';
                        memberForm.realName = src.realName || '';
                        memberForm.empNo = src.empNo || '';
                        memberForm.sex = (src.sex === 0 || src.sex === 1) ? src.sex : 2;
                        memberForm.phone = src.phone || '';
                        memberForm.email = src.email || '';
                        memberForm.deptId = src.deptId || '';
                        memberForm.postId = src.postId || '';
                        memberForm.hireDate = dateText(src.hireDate) === '—' ? '' : String(src.hireDate || '').slice(0, 10);
                        memberForm.formalDate = src.formalDate ? String(src.formalDate).slice(0, 10) : '';
                        memberForm.resignDate = src.resignDate ? String(src.resignDate).slice(0, 10) : '';
                        memberForm.status = src.status === 0 ? 0 : 1;
                    };
                    apply(u);
                    API.userDetail(u.id).then(function (detail) {
                        if (detail) apply(detail);
                    }).catch(function () {});
                    if (drawer.value) drawer.value = null;
                }
                memberFormOpen.value = true;
            }

            function saveMember() {
                var f = memberForm;
                memberFormError.value = '';
                if (!f.username) return (memberFormError.value = '请填写登录账号');
                if (memberFormMode.value === 'add' && !f.password) return (memberFormError.value = '请填写初始密码（至少 6 位）');
                if (f.password && f.password.length < 6) return (memberFormError.value = '密码至少 6 位');
                if (!f.realName) return (memberFormError.value = '请填写真实姓名');
                if (f.phone && !/^1[3-9]\d{9}$/.test(f.phone)) return (memberFormError.value = '手机号格式不正确');
                if (f.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(f.email)) return (memberFormError.value = '邮箱格式不正确');

                var payload = {
                    username: f.username.trim(),
                    realName: f.realName.trim(),
                    sex: Number(f.sex),
                    status: Number(f.status),
                    empNo: f.empNo || null,
                    phone: f.phone || null,
                    email: f.email || null,
                    deptId: f.deptId === '' ? null : Number(f.deptId),
                    postId: f.postId === '' ? null : Number(f.postId),
                    hireDate: f.hireDate || null,
                    formalDate: f.formalDate || null,
                    resignDate: f.resignDate || null
                };
                if (f.password) payload.password = f.password;
                if (memberFormMode.value === 'edit') payload.id = f.id;

                memberSaving.value = true;
                var req = memberFormMode.value === 'edit' ? API.userUpdate(payload) : API.userAdd(payload);
                req.then(function () {
                    memberSaving.value = false;
                    memberFormOpen.value = false;
                    toast(memberFormMode.value === 'edit' ? '员工信息已更新' : '员工已新增');
                    loadMembers(memberFormMode.value === 'edit' ? memberPage.value : 1);
                    loadCore();
                }).catch(function (err) {
                    memberSaving.value = false;
                    memberFormError.value = err.message || '保存失败';
                });
            }

            function deleteMember(u) {
                if (!u) return;
                confirmBox.value = {
                    title: '删除员工',
                    text: '将把「' + (u.realName || u.username) + '」从员工名册中移除（后端为逻辑删除，可恢复）。',
                    danger: true,
                    onOk: function () {
                        API.userDelete(u.id).then(function () {
                            toast('已删除该员工');
                            if (drawer.value) drawer.value = null;
                            loadMembers(memberPage.value);
                            loadCore();
                        }).catch(function (err) { toast(err.message || '删除失败', 'err'); });
                    }
                };
            }

            function runConfirm() {
                var c = confirmBox.value;
                confirmBox.value = null;
                if (c && typeof c.onOk === 'function') c.onOk();
            }

            /* =================================================================
               请假 / 补卡（后端 Controller 为空，先做静态页：数据只落本机）
               ================================================================= */
            function nowStamp() {
                var d = new Date();
                return ymd(d) + ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes());
            }

            var leaveDays = computed(function () {
                var s = parseDate(leaveForm.startTime);
                var e = parseDate(leaveForm.endTime || leaveForm.startTime);
                if (!s || !e) return 0;
                var n = Math.round((e - s) / 86400000) + 1;
                return n > 0 ? n : 0;
            });

            var leaveStat = computed(function () {
                var days = 0;
                leaveList.value.forEach(function (r) { days += Number(r.totalDay) || 0; });
                return { count: leaveList.value.length, days: days };
            });

            var leaveMinDate = computed(function () {
                var d = new Date();
                return ymd(d) + 'T00:00';
            });

            var monthLeaveCount = computed(function () {
                var now = new Date();
                var y = now.getFullYear();
                var m = now.getMonth();
                return leaveList.value.filter(function (r) {
                    if (!r.createTime) return false;
                    var d = new Date(r.createTime.indexOf('T') > -1 ? r.createTime.replace('T', ' ') : r.createTime);
                    return d.getFullYear() === y && d.getMonth() === m;
                }).length;
            });

            var LEAVE_MONTH_LIMIT = 3;

            var repairStat = computed(function () {
                return { count: repairList.value.length };
            });

            function loadTodayAttendance() {
                if (!me.id) return Promise.resolve();
                clockLoading.value = true;
                var today = ymd(new Date());
                return Promise.all([
                    API.attendanceToday(me.id).then(function (d) {
                        todayAttendance.value = d;
                    }).catch(function () { todayAttendance.value = null; }),
                    API.clockList(me.id, today).then(function (list) {
                        todayClockLogs.value = list || [];
                    }).catch(function () { todayClockLogs.value = []; })
                ]).finally(function () { clockLoading.value = false; });
            }

            function loadAttendanceMonth() {
                if (!me.id || !attendanceMonth.value) return Promise.resolve();
                attendanceLoading.value = true;
                var ym = attendanceMonth.value;
                var parts = ym.split('-');
                var y = Number(parts[0]), m = Number(parts[1]);
                var start = ym + '-01';
                var end = ym + '-' + pad(new Date(y, m, 0).getDate());
                return Promise.all([
                    API.attendanceRange(me.id, start, end).then(function (list) {
                        attendanceList.value = list || [];
                    }).catch(function () { attendanceList.value = []; }),
                    API.attendanceSummary(me.id, start, end).then(function (s) {
                        attendanceSummary.value = s || {};
                    }).catch(function () { attendanceSummary.value = {}; })
                ]).finally(function () { attendanceLoading.value = false; });
            }

            function shiftMonth(delta) {
                var parts = attendanceMonth.value.split('-');
                var y = Number(parts[0]), m = Number(parts[1]);
                m += delta;
                if (m < 1) { m = 12; y--; }
                if (m > 12) { m = 1; y++; }
                attendanceMonth.value = y + '-' + pad(m);
                loadAttendanceMonth();
            }

            var attendanceStatusMap = {
                '正常': { text: '正常', tone: 'pill-green' },
                '迟到': { text: '迟到', tone: 'pill-amber' },
                '早退': { text: '早退', tone: 'pill-amber' },
                '缺卡': { text: '缺卡', tone: 'pill-red' },
                '请假': { text: '请假', tone: 'pill-violet' },
                '出差': { text: '出差', tone: 'pill-green' },
                '补卡': { text: '补卡', tone: 'pill-blue' },
                '加班': { text: '加班', tone: 'pill-amber' },
                '休息': { text: '休息', tone: 'pill-gray' }
            };

            function attendanceStatusInfo(status) {
                return attendanceStatusMap[String(status || '').trim()]
                    || { text: status || '—', tone: 'pill-gray' };
            }

            function loadLeaveList() {
                if (!me.id) return Promise.resolve();
                leaveLoading.value = true;
                return API.leaveMine(me.id).then(function (list) {
                    leaveList.value = (list || []).filter(function (r) {
                        if (!leaveStatus.value) return true;
                        return (r.auditStatus || '').toLowerCase() === leaveStatus.value.toLowerCase();
                    }).sort(sortByCreateTimeDesc);
                }).catch(function () { leaveList.value = []; }).finally(function () { leaveLoading.value = false; });
            }

            function submitLeave() {
                leaveFormError.value = '';
                if (!leaveForm.startTime) { leaveFormError.value = '请选择开始时间'; return; }
                if (!leaveForm.endTime) { leaveFormError.value = '请选择结束时间'; return; }
                if (leaveDays.value <= 0) { leaveFormError.value = '结束时间不能早于开始时间'; return; }
                if (!leaveForm.reason || !leaveForm.reason.trim()) { leaveFormError.value = '请填写请假事由'; return; }

                var now = new Date();
                var startD = new Date(leaveForm.startTime);
                var endD = new Date(leaveForm.endTime);
                var today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
                if (startD < today) { leaveFormError.value = '开始时间不能早于今天'; return; }
                if (endD < today) { leaveFormError.value = '结束时间不能早于今天'; return; }
                if (monthLeaveCount.value >= LEAVE_MONTH_LIMIT) {
                    leaveFormError.value = '每月最多申请 ' + LEAVE_MONTH_LIMIT + ' 次请假，本月已用完'; return;
                }

                leaveSaving.value = true;
                var apply = {
                    userId: me.id,
                    leaveType: leaveForm.leaveType,
                    title: leaveForm.leaveType + '申请',
                    startTime: toSql(leaveForm.startTime),
                    endTime: toSql(leaveForm.endTime),
                    totalDay: leaveDays.value,
                    reason: leaveForm.reason.trim()
                };
                API.leaveApply(apply).then(function () {
                    toast('请假申请已提交');
                    leaveForm.startTime = '';
                    leaveForm.endTime = '';
                    leaveForm.reason = '';
                    loadLeaveList();
                }).catch(function (err) {
                    toast('提交失败：' + (err.message || '未知错误'), 'err');
                }).finally(function () { leaveSaving.value = false; });
            }

            function removeLeave(row) {
                confirmBox.value = {
                    title: '撤销请假申请',
                    text: '将撤销 ' + dateText(row.startTime) + ' 至 ' + dateText(row.endTime) + ' 的「' + row.leaveType + '」申请。',
                    danger: true,
                    onOk: function () {
                        if (row.id) {
                            API.leaveAudit(row.id, '-1', me.id).then(function () {
                                toast('已撤销该申请');
                                loadLeaveList();
                            }).catch(function (err) { toast(err.message || '撤销失败', 'err'); });
                        } else {
                            toast('记录无效');
                        }
                    }
                };
            }

            function loadRepairList() {
                if (!me.id) return Promise.resolve();
                repairLoading.value = true;
                return API.repairMine(me.id).then(function (list) {
                    repairList.value = (list || []).sort(sortByCreateTimeDesc);
                }).catch(function () { repairList.value = []; }).finally(function () { repairLoading.value = false; });
            }

            function submitRepair() {
                repairFormError.value = '';
                if (!repairForm.targetDate) { repairFormError.value = '请选择补卡日期'; return; }
                if (!repairForm.targetTime) { repairFormError.value = '请选择补卡时间'; return; }
                if (!repairForm.reason || !repairForm.reason.trim()) { repairFormError.value = '请填写补卡原因'; return; }

                repairSaving.value = true;
                var apply = {
                    userId: me.id,
                    title: repairForm.clockType === 'OUT' ? '补下班卡' : '补上班卡',
                    targetClockTime: repairForm.targetDate + 'T' + repairForm.targetTime + ':00',
                    clockType: repairForm.clockType,
                    reason: repairForm.reason.trim()
                };
                API.repairApply(apply).then(function () {
                    toast('补卡申请已提交');
                    repairForm.targetDate = '';
                    repairForm.targetTime = '';
                    repairForm.reason = '';
                    loadRepairList();
                }).catch(function (err) {
                    toast('提交失败：' + (err.message || '未知错误'), 'err');
                }).finally(function () { repairSaving.value = false; });
            }

            function removeRepair(row) {
                confirmBox.value = {
                    title: '撤销补卡申请',
                    text: '将撤销 ' + dateText(row.targetClockTime) + ' 的「' + (row.clockType === 'OUT' ? '下班' : '上班') + '」补卡申请。',
                    danger: true,
                    onOk: function () {
                        if (row.id) {
                            API.repairAudit(row.id, '-1', me.id).then(function () {
                                toast('已撤销该申请');
                                loadRepairList();
                            }).catch(function (err) { toast(err.message || '撤销失败', 'err'); });
                        } else {
                            toast('记录无效');
                        }
                    }
                };
            }

            /* =================================================================
               加班 / 出差
               ================================================================= */
            var otRows = computed(function () {
                var src = otScope.value === 'mine' ? overtimeMineList.value : overtimeAllList.value;
                var st = otStatus.value;
                return src.filter(function (o) {
                    if (st && auditInfo(o.auditStatus).key !== st) return false;
                    return true;
                }).sort(sortByCreateTimeDesc);
            });

            function otHours(o) {
                if (o.overtimeHours !== null && o.overtimeHours !== undefined && o.overtimeHours !== '') return Number(o.overtimeHours);
                var s = new Date(String(o.startTime).replace('T', ' '));
                var e = new Date(String(o.endTime).replace('T', ' '));
                if (isNaN(s.getTime()) || isNaN(e.getTime())) return null;
                return Math.round(((e - s) / 3600000) * 10) / 10;
            }

            function resetOtForm() {
                otForm.id = null;
                otForm.title = '';
                otForm.start = '';
                otForm.end = '';
                otForm.location = '';
                otForm.reason = '';
                otFormError.value = '';
            }

            function openOtForm(row) {
                resetOtForm();
                if (row && row.id) {
                    otForm.id = row.id;
                    otForm.title = row.title || '';
                    otForm.start = toLocalInput(row.startTime);
                    otForm.end = toLocalInput(row.endTime);
                    otForm.location = row.overtimeLocation || '';
                    otForm.reason = row.reason || '';
                    if (drawer.value) drawer.value = null;
                } else {
                    var now = new Date();
                    var d = ymd(now);
                    otForm.start = d + 'T18:00';
                    otForm.end = d + 'T21:00';
                }
                otFormOpen.value = true;
            }

            var otFormHours = computed(function () {
                if (!otForm.start || !otForm.end) return '';
                var s = new Date(otForm.start.replace('T', ' '));
                var e = new Date(otForm.end.replace('T', ' '));
                if (isNaN(s.getTime()) || isNaN(e.getTime())) return '';
                var h = (e - s) / 3600000;
                if (h <= 0) return '时间区间不正确';
                return '合计 ' + (Math.round(h * 10) / 10) + ' 小时';
            });

            function saveOt() {
                otFormError.value = '';
                if (!otForm.title) return (otFormError.value = '请填写申请标题');
                if (!otForm.start || !otForm.end) return (otFormError.value = '请选择开始与结束时间');
                var s = new Date(otForm.start.replace('T', ' '));
                var e = new Date(otForm.end.replace('T', ' '));
                if (e <= s) return (otFormError.value = '结束时间必须晚于开始时间');
                if (!otForm.reason) return (otFormError.value = '请填写加班原因');

                var hours = Math.round(((e - s) / 3600000) * 10) / 10;
                var payload = {
                    userId: me.id,
                    title: otForm.title.trim(),
                    startTime: toSql(otForm.start),
                    endTime: toSql(otForm.end),
                    overtimeHours: hours,
                    overtimeLocation: otForm.location || null,
                    reason: otForm.reason.trim()
                };
                if (otForm.id) payload.id = otForm.id;

                otSaving.value = true;
                var req = otForm.id ? API.overtimeReedit(payload) : API.overtimeApply(payload);
                req.then(function () {
                    otSaving.value = false;
                    otFormOpen.value = false;
                    toast(otForm.id ? '加班申请已更新' : '加班申请已提交');
                    reloadOvertime();
                }).catch(function (err) {
                    otSaving.value = false;
                    otFormError.value = err.message || '提交失败';
                });
            }

            function cancelOt(row) {
                if (!row) return;
                confirmBox.value = {
                    title: '撤销申请',
                    text: '确认撤销「' + (row.title || '加班申请') + '」？撤销后该记录将从列表中移除。',
                    danger: true,
                    onOk: function () {
                        API.overtimeCancel(row.id).then(function () {
                            toast('已撤销该申请');
                            if (drawer.value) drawer.value = null;
                            reloadOvertime();
                        }).catch(function (err) { toast(err.message || '撤销失败', 'err'); });
                    }
                };
            }

            function openOtDetail(row) {
                if (!row) return;
                drawer.value = { type: 'ot', title: '加班申请详情', data: row };
                API.overtimeDetail(row.id).then(function (d) {
                    if (d && drawer.value && drawer.value.type === 'ot') drawer.value.data = d;
                }).catch(function () {});
            }

            function openTrip(row) {
                if (!row) return;
                drawer.value = { type: 'trip', title: '出差申请详情', data: row };
                API.tripDetail(row.id).then(function (d) {
                    if (d && drawer.value && drawer.value.type === 'trip') drawer.value.data = d;
                }).catch(function () {});
            }

            function resetTripForm() {
                tripForm.id = null;
                tripForm.title = '';
                tripForm.destination = '';
                tripForm.transportType = '';
                tripForm.start = '';
                tripForm.end = '';
                tripForm.reason = '';
                tripForm.hotelFee = null;
                tripForm.transportFee = null;
                tripFormError.value = '';
            }

            function openTripForm(row) {
                resetTripForm();
                if (row && row.id) {
                    tripForm.id = row.id;
                    tripForm.title = row.title || '';
                    tripForm.destination = row.destination || '';
                    tripForm.transportType = row.transportType || '';
                    tripForm.start = toLocalInput(row.startTime);
                    tripForm.end = toLocalInput(row.endTime);
                    tripForm.reason = row.reason || '';
                    tripForm.hotelFee = row.hotelFee != null ? Number(row.hotelFee) : null;
                    tripForm.transportFee = row.transportFee != null ? Number(row.transportFee) : null;
                    if (drawer.value) drawer.value = null;
                } else {
                    var now = new Date();
                    var d = ymd(now);
                    tripForm.start = d + 'T09:00';
                    tripForm.end = d + 'T18:00';
                }
                tripFormOpen.value = true;
            }

            var tripFormDays = computed(function () {
                if (!tripForm.start || !tripForm.end) return '';
                var s = new Date(tripForm.start.replace('T', ' '));
                var e = new Date(tripForm.end.replace('T', ' '));
                if (isNaN(s.getTime()) || isNaN(e.getTime()) || e <= s) return '';
                var days = Math.round((((e - s) / 86400000) * 10 + 10) / 10 * 10) / 10;
                var totalDays = Math.ceil((e - s) / 86400000) + 1;
                return '共 ' + totalDays + ' 天';
            });

            var tripFormTotalFee = computed(function () {
                var h = tripForm.hotelFee != null ? Number(tripForm.hotelFee) : 0;
                var t = tripForm.transportFee != null ? Number(tripForm.transportFee) : 0;
                if (!h && !t) return '';
                return '¥ ' + (h + t).toFixed(2);
            });

            function saveTrip() {
                tripFormError.value = '';
                if (!tripForm.title) return (tripFormError.value = '请填写申请标题');
                if (!tripForm.destination) return (tripFormError.value = '请填写出差目的地');
                if (!tripForm.start || !tripForm.end) return (tripFormError.value = '请选择开始与结束时间');
                var s = new Date(tripForm.start.replace('T', ' '));
                var e = new Date(tripForm.end.replace('T', ' '));
                if (e <= s) return (tripFormError.value = '结束时间必须晚于开始时间');
                if (!tripForm.reason) return (tripFormError.value = '请填写出差事由');

                var totalDays = Math.ceil((e - s) / 86400000) + 1;
                var payload = {
                    userId: me.id,
                    title: tripForm.title.trim(),
                    destination: tripForm.destination.trim(),
                    transportType: tripForm.transportType || null,
                    startTime: toSql(tripForm.start),
                    endTime: toSql(tripForm.end),
                    totalDay: totalDays,
                    reason: tripForm.reason.trim(),
                    hotelFee: tripForm.hotelFee != null ? Number(tripForm.hotelFee) : null,
                    transportFee: tripForm.transportFee != null ? Number(tripForm.transportFee) : null
                };
                if (tripForm.id) payload.id = tripForm.id;

                tripSaving.value = true;
                var req = tripForm.id ? API.tripReedit(payload) : API.tripApply(payload);
                req.then(function () {
                    tripSaving.value = false;
                    tripFormOpen.value = false;
                    toast(tripForm.id ? '出差申请已更新' : '出差申请已提交');
                    reloadTrip();
                }).catch(function (err) {
                    tripSaving.value = false;
                    tripFormError.value = err.message || '提交失败';
                });
            }

            function cancelTrip(row) {
                if (!row) return;
                confirmBox.value = {
                    title: '撤销申请',
                    text: '确认撤销「' + (row.title || '出差申请') + '」？撤销后该记录将从列表中移除。',
                    danger: true,
                    onOk: function () {
                        API.tripCancel(row.id).then(function () {
                            toast('已撤销该申请');
                            if (drawer.value) drawer.value = null;
                            reloadTrip();
                        }).catch(function (err) { toast(err.message || '撤销失败', 'err'); });
                    }
                };
            }

            function reloadTrip() {
                if (me.id) API.tripMine(me.id).then(function (d) {
                    tripsPaged.value = d || [];
                    tripsTotal.value = tripsPaged.value.length;
                }).catch(function () {});
            }

            function loadTrips(page) {
                var p = page || 1;
                tripsLoading.value = true;
                API.tripMine(me.id).then(function (d) {
                    var all = d || [];
                    tripsTotal.value = all.length;
                    tripsPages.value = Math.max(1, Math.ceil(all.length / 8));
                    tripsPage.value = Math.min(Math.max(1, p), tripsPages.value);
                    var from = (tripsPage.value - 1) * 8;
                    tripsPaged.value = all.slice(from, from + 8);
                    tripsLoading.value = false;
                }).catch(function (err) {
                    tripsLoading.value = false;
                    toast(err.message || '出差列表加载失败', 'err');
                });
            }

            var tripRows = computed(function () {
                var st = tripStatus.value;
                return tripsPaged.value.filter(function (t) {
                    if (st && auditInfo(t.auditStatus).key !== st) return false;
                    return true;
                }).sort(sortByCreateTimeDesc);
            });

            var resignationRows = computed(function () {
                var st = resignationStatus.value;
                return resignationMineList.value.filter(function (r) {
                    if (st && auditInfo(r.auditStatus).key !== st) return false;
                    return true;
                }).sort(sortByCreateTimeDesc);
            });

            var activeDirectory = computed(function () {
                return directory.value.filter(function (u) {
                    return u.status === 1 && !u.resignDate;
                });
            });

            function resetResignationForm() {
                resignationForm.id = null;
                resignationForm.title = '';
                resignationForm.resignType = '主动';
                resignationForm.expectLeaveDate = '';
                resignationForm.handoverPersonId = null;
                resignationForm.reason = '';
                resignationFormError.value = '';
            }

            function openResignationForm(row) {
                resetResignationForm();
                if (row && row.id) {
                    resignationForm.id = row.id;
                    resignationForm.title = row.title || '';
                    resignationForm.resignType = row.resignType || '主动';
                    resignationForm.expectLeaveDate = row.expectLeaveDate || '';
                    resignationForm.handoverPersonId = row.handoverPersonId || null;
                    resignationForm.reason = row.reason || '';
                    if (drawer.value) drawer.value = null;
                }
                resignationFormOpen.value = true;
            }

            function saveResignation() {
                resignationFormError.value = '';
                if (!resignationForm.title) return (resignationFormError.value = '请填写申请标题');
                if (!resignationForm.expectLeaveDate) return (resignationFormError.value = '请选择期望离职日期');
                var expectDate = new Date(resignationForm.expectLeaveDate + 'T00:00:00');
                var today = new Date(); today.setHours(0, 0, 0, 0);
                if (isNaN(expectDate.getTime()) || expectDate < today) {
                    return (resignationFormError.value = '期望离职日期不能早于今天');
                }
                if (!resignationForm.reason) return (resignationFormError.value = '请填写离职原因');

                var payload = {
                    userId: me.id,
                    title: resignationForm.title.trim(),
                    resignType: resignationForm.resignType,
                    expectLeaveDate: resignationForm.expectLeaveDate,
                    applyDate: resignationForm.expectLeaveDate,
                    handoverPersonId: resignationForm.handoverPersonId || null,
                    reason: resignationForm.reason.trim()
                };
                if (resignationForm.id) payload.id = resignationForm.id;

                resignationSaving.value = true;
                var req = resignationForm.id ? API.resignationReedit(payload) : API.resignationApply(payload);
                req.then(function () {
                    resignationSaving.value = false;
                    resignationFormOpen.value = false;
                    toast(resignationForm.id ? '离职申请已更新' : '离职申请已提交');
                    reloadResignation();
                }).catch(function (err) {
                    resignationSaving.value = false;
                    resignationFormError.value = err.message || '提交失败';
                });
            }

            function cancelResignation(row) {
                if (!row) return;
                confirmBox.value = {
                    title: '撤销离职申请',
                    text: '确认撤销「' + (row.title || '离职申请') + '」？撤销后该记录将从列表中移除。',
                    danger: true,
                    onOk: function () {
                        API.resignationCancel(row.id).then(function () {
                            toast('已撤销该申请');
                            if (drawer.value) drawer.value = null;
                            reloadResignation();
                        }).catch(function (err) { toast(err.message || '撤销失败', 'err'); });
                    }
                };
            }

            function openResignationDetail(row) {
                if (!row) return;
                drawer.value = { type: 'resignation', title: '离职申请详情', data: row };
                API.resignationDetail(row.id).then(function (d) {
                    if (d && drawer.value && drawer.value.type === 'resignation') drawer.value.data = d;
                }).catch(function () {});
            }

            /* =================================================================
               审批流
               ================================================================= */
            var flowRows = computed(function () {
                var out = [];
                overtimeAllList.value.forEach(function (o) {
                    out.push({
                        type: 'ot', typeLabel: '加班', icon: 'time',
                        title: o.title || '加班申请',
                        who: nameOf(o.userId),
                        time: dtText(o.createTime),
                        info: auditInfo(o.auditStatus),
                        raw: o
                    });
                });
                tripsAll.value.forEach(function (t) {
                    out.push({
                        type: 'trip', typeLabel: '出差', icon: 'projects',
                        title: t.title || '出差申请',
                        who: nameOf(t.userId),
                        time: dtText(t.createTime),
                        info: auditInfo(t.auditStatus),
                        raw: t
                    });
                });
                var filtered = out.filter(function (r) {
                    if (flowType.value && r.type !== flowType.value) return false;
                    if (flowStatus.value && r.info.key !== flowStatus.value) return false;
                    return true;
                });
                return filtered.sort(function (a, b) {
                    return String(b.time).localeCompare(String(a.time));
                });
            });

            var flowCounts = computed(function () {
                var c = { pending: 0, approved: 0, rejected: 0, total: 0 };
                overtimeAllList.value.forEach(function (o) {
                    var k = auditInfo(o.auditStatus).key;
                    c.total++;
                    if (c[k] !== undefined) c[k]++;
                });
                tripsAll.value.forEach(function (t) {
                    var k = auditInfo(t.auditStatus).key;
                    c.total++;
                    if (c[k] !== undefined) c[k]++;
                });
                return c;
            });

            /* =================================================================
               组织 / 岗位
               ================================================================= */
            var deptCards = computed(function () {
                return depts.value.map(function (d) {
                    var members = directory.value.filter(function (u) { return Number(u.deptId) === Number(d.id); });
                    return {
                        id: d.id,
                        name: d.deptName,
                        leader: d.leaderId ? nameOf(d.leaderId) : '未设置',
                        phone: d.phone || '—',
                        count: members.length,
                        members: members.slice(0, 3)
                    };
                });
            });

            var postRows = computed(function () {
                return posts.value.map(function (p) {
                    var count = directory.value.filter(function (u) { return Number(u.postId) === Number(p.id); }).length;
                    return {
                        id: p.id,
                        name: p.postName,
                        desc: p.description || '—',
                        count: count
                    };
                });
            });

            /* =================================================================
               设置 / 个人资料
               ================================================================= */
            function fillProfileForm(u) {
                if (!u) return;
                profileForm.id = u.id;
                profileForm.username = u.username || '';
                profileForm.realName = u.realName || '';
                profileForm.empNo = u.empNo || '';
                profileForm.sex = (u.sex === 0 || u.sex === 1) ? u.sex : 2;
                profileForm.phone = u.phone || '';
                profileForm.email = u.email || '';
                profileForm.emergencyContact = u.emergencyContact || '';
                profileForm.emergencyPhone = u.emergencyPhone || '';
                profileForm.deptName = u.deptName || '';
                profileForm.postName = u.postName || '';
                profileForm.hireDate = u.hireDate ? String(u.hireDate).slice(0, 10) : '';
                profileForm.formalDate = u.formalDate ? String(u.formalDate).slice(0, 10) : '';
            }

            function saveProfile() {
                if (!profileForm.id) return toast('未获取到当前用户信息', 'err');
                if (profileForm.phone && !/^1[3-9]\d{9}$/.test(profileForm.phone)) return toast('手机号格式不正确', 'err');
                if (profileForm.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(profileForm.email)) return toast('邮箱格式不正确', 'err');
                profileSaving.value = true;
                var payload = {
                    id: profileForm.id,
                    realName: profileForm.realName,
                    sex: Number(profileForm.sex),
                    phone: profileForm.phone || null,
                    email: profileForm.email || null,
                    emergencyContact: profileForm.emergencyContact || null,
                    emergencyPhone: profileForm.emergencyPhone || null
                };
                API.userUpdate(payload).then(function () {
                    profileSaving.value = false;
                    localStorage.setItem('realName', profileForm.realName);
                    me.realName = profileForm.realName;
                    toast('个人资料已保存');
                    loadCore();
                }).catch(function (err) {
                    profileSaving.value = false;
                    toast(err.message || '保存失败', 'err');
                });
            }

            function pickAvatar() {
                if (fileInput.value) fileInput.value.click();
            }

            function onAvatarChange(e) {
                var file = e.target.files && e.target.files[0];
                if (!file) return;
                if (!/^image\//.test(file.type)) { toast('请选择图片文件', 'err'); return; }
                avatarUploading.value = true;
                API.uploadAvatar(file).then(function (dataUrl) {
                    avatarUploading.value = false;
                    if (typeof dataUrl === 'string') {
                        me.avatar = dataUrl;
                        localStorage.setItem('avatar', dataUrl);
                    }
                    toast('头像已更新');
                }).catch(function (err) {
                    avatarUploading.value = false;
                    toast(err.message || '头像上传失败', 'err');
                });
                e.target.value = '';
            }

            var accountInfo = computed(function () {
                var token = localStorage.getItem(API.TOKEN_KEY) || '';
                var payload = API.decodeToken(token);
                var exp = payload.exp ? new Date(payload.exp * 1000) : null;
                return {
                    username: me.username || '—',
                    role: roleText.value,
                    expire: exp ? (exp.getFullYear() + '-' + pad(exp.getMonth() + 1) + '-' + pad(exp.getDate()) + ' ' + pad(exp.getHours()) + ':' + pad(exp.getMinutes())) : '—',
                    tokenLen: token ? token.length : 0
                };
            });

            function logout() {
                API.logout().catch(function () {});
                localStorage.removeItem(API.TOKEN_KEY);
                localStorage.removeItem('username');
                localStorage.removeItem('realName');
                localStorage.removeItem('avatar');
                location.href = '/pages/login.html';
            }

            /* =================================================================
               页面切换的副作用
               ================================================================= */
            function onRouteChanged() {
                if (route.value === 'members') {
                    loadMembers(memberPage.value || 1);
                }
                if (route.value === 'time' && sub.value === 'trips') {
                    loadTrips(tripsPage.value || 1);
                }
                if (route.value === 'time' && sub.value === 'resignation') {
                    reloadResignation();
                }
                if (route.value === 'attendance') {
                    if (!sub.value || sub.value === 'records') {
                        loadAttendanceMonth();
                    } else if (sub.value === 'leave') {
                        loadLeaveList();
                    } else if (sub.value === 'repair') {
                        loadRepairList();
                    }
                }
            }

            /* =================================================================
               生命周期
               ================================================================= */
            onMounted(function () {
                if (!fillMeFromToken() || API.tokenExpired(localStorage.getItem(API.TOKEN_KEY))) {
                    localStorage.removeItem(API.TOKEN_KEY);
                    location.href = '/pages/login.html';
                    return;
                }

                // 恢复路由
                var hash = (location.hash || '').replace(/^#\/?/, '');
                var parts = hash.split('/');
                if (parts[0]) applyRoute(parts[0], parts[1]);

                loadCore();
                loadMembers(1);

                clockNow.value = new Date();
                clockTickTimer = setInterval(function () { clockNow.value = new Date(); }, 1000);

                var keyHandler = function (e) {
                    if ((e.metaKey || e.ctrlKey) && (e.key === 'k' || e.key === 'K')) {
                        e.preventDefault();
                        focusSearch();
                    }
                    if (e.key === 'Escape') {
                        notifOpen.value = false;
                        orgMenuOpen.value = false;
                        aiOpen.value = false;
                        searchFocused.value = false;
                        if (drawer.value) drawer.value = null;
                        if (confirmBox.value) confirmBox.value = null;
                        if (otFormOpen.value) otFormOpen.value = false;
                        if (tripFormOpen.value) tripFormOpen.value = false;
                        if (memberFormOpen.value) memberFormOpen.value = false;
                    }
                };
                document.addEventListener('keydown', keyHandler);

                document.addEventListener('click', function (e) {
                    if (!e.target.closest || !e.target.closest('.pop-host')) {
                        notifOpen.value = false;
                        orgMenuOpen.value = false;
                    }
                    if (!e.target.closest || !e.target.closest('.search')) {
                        searchFocused.value = false;
                    }
                });
            });

            /* =================================================================
               静态内容
               ================================================================= */
            var helpItems = [
                { title: '门户能做什么', desc: '查看员工名册与组织架构、提交加班申请、查看出差记录与审批状态。' },
                { title: '加班申请怎么提交', desc: '工作台「新建申请」或「考勤工时 → 加班申请」，填写起止时间与原因即可，时长自动计算。' },
                { title: '数据为什么是空的', desc: '列表全部来自 hrm-client 接口。后端未启动或数据库无数据时，页面只展示空态，不会伪造记录。' },
                { title: '账号与权限', desc: '登录使用 /auth/login，角色由 sys_user_role 决定；登录失效会跳回登录页。' }
            ];

            return {
                // 布局
                railCollapsed: railCollapsed, route: route, sub: sub, nav: nav, openKeys: openKeys,
                loading: loading, offline: offline,
                me: me, profile: profile, roleText: roleText,
                toasts: toasts,
                greeting: greeting, todayLabel: todayLabel,
                isActive: isActive, subActive: subActive, clickNav: clickNav, go: go,
                // 顶栏
                q: q, searchFocused: searchFocused, searchResults: searchResults,
                notifOpen: notifOpen, orgMenuOpen: orgMenuOpen, aiOpen: aiOpen,
                pendingList: pendingList, pendingCount: pendingCount, aiSummary: aiSummary,
                focusSearch: focusSearch, pickSearchUser: pickSearchUser,
                // 工作台
                weekDays: weekDays, weekTitle: weekTitle, selDay: selDay, selDayLabel: selDayLabel,
                shiftWeek: shiftWeek, dayItems: dayItems,
                chartRange: chartRange, chartScope: chartScope, chartData: chartData, chartEmpty: chartEmpty,
                stats: stats, employment: employment,
                dashUsers: dashUsers, empSearch: empSearch, empStatus: empStatus,
                // 打卡
                clockNow: clockNow, clockDisplay: clockDisplay, clockDateLabel: clockDateLabel,
                clockLogs: clockLogs, attendanceToday: attendanceToday, clockLoading: clockLoading,
                clockDoneCount: clockDoneCount, clockSlots: clockSlots, nextClockType: nextClockType,
                clockNextTip: clockNextTip, canClock: canClock,
                doClock: doClock, loadTodayClock: loadTodayClock,
                // 成员
                memberKpis: memberKpis,
                memberQuery: memberQuery, memberStatus: memberStatus, memberPage: memberPage,
                memberSize: memberSize, memberTotal: memberTotal, memberPages: memberPages,
                memberRows: memberRows, memberLoading: memberLoading,
                loadMembers: loadMembers, openMember: openMember,
                memberFormOpen: memberFormOpen, memberFormMode: memberFormMode, memberForm: memberForm,
                memberFormError: memberFormError, memberSaving: memberSaving,
                openMemberForm: openMemberForm, saveMember: saveMember, deleteMember: deleteMember,
                // 抽屉 / 确认
                drawer: drawer, drawerLoading: drawerLoading, closeDrawer: closeDrawer,
                confirmBox: confirmBox, runConfirm: runConfirm,
                // 加班 / 出差
                otScope: otScope, otStatus: otStatus, otRows: otRows, otHours: otHours,
                otFormOpen: otFormOpen, otForm: otForm, otFormError: otFormError, otSaving: otSaving,
                otFormHours: otFormHours, openOtForm: openOtForm, saveOt: saveOt, cancelOt: cancelOt,
                openOtDetail: openOtDetail, openTrip: openTrip,
                tripsPaged: tripsPaged, tripsPage: tripsPage, tripsPages: tripsPages, tripsTotal: tripsTotal,
                tripsLoading: tripsLoading, tripStatus: tripStatus, tripRows: tripRows, loadTrips: loadTrips,
                tripFormOpen: tripFormOpen, tripForm: tripForm, tripFormError: tripFormError,
                tripSaving: tripSaving, tripFormDays: tripFormDays, tripFormTotalFee: tripFormTotalFee,
                openTripForm: openTripForm, saveTrip: saveTrip, cancelTrip: cancelTrip,
                // 离职
                resignationStatus: resignationStatus, resignationRows: resignationRows,
                resignationFormOpen: resignationFormOpen, resignationForm: resignationForm,
                resignationFormError: resignationFormError, resignationSaving: resignationSaving,
                openResignationForm: openResignationForm, saveResignation: saveResignation,
                cancelResignation: cancelResignation, openResignationDetail: openResignationDetail,
                // 考勤
                todayAttendance: todayAttendance, todayClockLogs: todayClockLogs,
                clockNowLoading: clockNowLoading,
                loadTodayAttendance: loadTodayAttendance,
                attendanceList: attendanceList, attendanceSummary: attendanceSummary,
                attendanceMonth: attendanceMonth, attendanceLoading: attendanceLoading,
                loadAttendanceMonth: loadAttendanceMonth, shiftMonth: shiftMonth,
                attendanceStatusInfo: attendanceStatusInfo,
                LEAVE_TYPES: LEAVE_TYPES,
                leaveList: leaveList, leaveStatus: leaveStatus, leaveLoading: leaveLoading,
                leaveForm: leaveForm, leaveFormError: leaveFormError, leaveSaving: leaveSaving,
                leaveDays: leaveDays, leaveStat: leaveStat,
                leaveMinDate: leaveMinDate, monthLeaveCount: monthLeaveCount,
                LEAVE_MONTH_LIMIT: LEAVE_MONTH_LIMIT,
                loadLeaveList: loadLeaveList, submitLeave: submitLeave, removeLeave: removeLeave,
                repairList: repairList, repairLoading: repairLoading, repairStat: repairStat,
                repairForm: repairForm, repairFormError: repairFormError, repairSaving: repairSaving,
                loadRepairList: loadRepairList, submitRepair: submitRepair, removeRepair: removeRepair,

                // 审批流
                flowType: flowType, flowStatus: flowStatus, flowRows: flowRows, flowCounts: flowCounts,
                // 组织
                depts: depts, posts: posts, directory: directory, activeDirectory: activeDirectory, deptCards: deptCards, postRows: postRows,
                // 设置
                profileForm: profileForm, profileSaving: profileSaving, avatarUploading: avatarUploading,
                fileInput: fileInput, saveProfile: saveProfile, pickAvatar: pickAvatar,
                onAvatarChange: onAvatarChange, accountInfo: accountInfo, logout: logout,
                helpItems: helpItems,
                // 工具
                loadCore: loadCore,
                ICONS: ICONS, deptNameOf: deptNameOf, postNameOf: postNameOf, nameOf: nameOf,
                auditInfo: auditInfo, empInfo: empInfo,
                initial: initialOf, avaStyle: avaStyleOf,
                fmtInt: fmtInt, fmtMoney: fmtMoney, dtText: dtText, dateText: dateText, timeText: timeText,
                decidePager: decidePager,
                onRouteChanged: onRouteChanged
            };
        }
    });

    app.component('h-ic', HIcon);
    app.mount('#app');

    // 路由切换副作用（watch 需在 mount 前注册；用 hashchange 兜底）
    window.addEventListener('hashchange', function () {
        /* 由 go() 自行处理，此处不重复触发 */
    });
})();