/* =====================================================================
   HRM 员工门户 · 接口层
   所有请求均按 hrm-client（端口 8080）现有 Controller 约定：
   - 统一响应 { code, message, data }，成功 code = "200"
   - 鉴权通过请求头 token 传递（登录后写入 sessionStorage）
   - code 以 8 开头代表登录态失效，跳转登录页
   ===================================================================== */
(function () {
    'use strict';

    var TOKEN_KEY = 'token';

    var http = axios.create({
        baseURL: '',
        timeout: 20000
    });

    http.interceptors.request.use(function (cfg) {
        var token = sessionStorage.getItem(TOKEN_KEY);
        if (token) cfg.headers.token = token;
        return cfg;
    }, function (err) {
        return Promise.reject(err);
    });

    var redirecting = false;

    http.interceptors.response.use(function (res) {
        var body = res.data;

        // 非统一响应体（例如静态资源）直接返回
        if (!body || typeof body !== 'object' || !('code' in body)) return body;

        var code = String(body.code);

        if (code === '200') return body.data;

        if (code.charAt(0) === '8') {
            if (!redirecting) {
                redirecting = true;
                try {
                    sessionStorage.setItem('hrm_auth_msg', body.message || '登录状态已失效，请重新登录');
                } catch (e) { /* ignore */ }
                setTimeout(function () {
                    sessionStorage.removeItem(TOKEN_KEY);
                    sessionStorage.removeItem('username');
                    sessionStorage.removeItem('realName');
                    sessionStorage.removeItem('userId');
                    location.href = '/pages/login.html';
                }, 1200);
            }
            return new Promise(function () { /* 中止后续 then */ });
        }

        var e = new Error(body.message || '请求失败');
        e.code = code;
        return Promise.reject(e);
    }, function (error) {
        var msg = '网络异常，请确认后端服务已启动';
        if (error && error.response) msg = '请求失败（HTTP ' + error.response.status + '）';
        var e = new Error(msg);
        e.code = '-1';
        e.original = error;
        return Promise.reject(e);
    });

    /* ---------------- 登录态工具 ---------------- */
    function decodeToken(token) {
        try {
            var part = String(token || '').split('.')[1];
            if (!part) return {};
            var b64 = part.replace(/-/g, '+').replace(/_/g, '/');
            while (b64.length % 4) b64 += '=';
            var text = atob(b64);
            return JSON.parse(text);
        } catch (e) {
            return {};
        }
    }

    function tokenExpired(token) {
        var payload = decodeToken(token);
        if (!payload.exp) return true;
        return payload.exp * 1000 <= Date.now();
    }

    /* ---------------- 业务接口 ---------------- */

    // 登录 / 注册
    function login(username, password, remember) {
        return http.post('/auth/login', { username: username, password: password, remember: !!remember });
    }
    function logout() {
        return http.post('/auth/logout', {});
    }
    function sendEmailCode(email) {
        return http.post('/auth/sendEmailCode', { email: email });
    }
    function register(payload) {
        return http.post('/auth/register', payload);
    }
    function sendResetCode(email) {
        return http.post('/auth/sendResetCode', { email: email });
    }
    function resetPassword(payload) {
        return http.post('/auth/resetPassword', payload);
    }

    // 员工
    function userList(params) {
        return http.get('/system/user/list', { params: params || {} });
    }
    function userDetail(id) {
        return http.get('/system/user/' + id);
    }
    function userAdd(user) {
        return http.post('/system/user/add', user);
    }
    function userUpdate(user) {
        return http.put('/system/user', user);
    }
    function userDelete(id) {
        return http.delete('/system/user/' + id);
    }
    function uploadAvatar(file) {
        var fd = new FormData();
        fd.append('avatar', file);
        return http.post('/system/user/avatar', fd, { headers: { 'Content-Type': 'multipart/form-data' } });
    }

    // 部门 / 岗位
    function deptList() {
        return http.get('/system/dept/list');
    }
    function postList() {
        return http.get('/system/post/list');
    }
    function postListByDept(deptId) {
        return http.get('/system/post/byDept', { params: { deptId: deptId } });
    }

    // 加班
    function overtimeAll() {
        return http.get('/overtime/all/list');
    }
    function overtimeMine(userId) {
        return http.get('/overtime/self/list', { params: { userId: userId } });
    }
    function overtimeDetail(id) {
        return http.get('/overtime/' + id);
    }
    function overtimeApply(apply) {
        return http.post('/overtime/apply', apply);
    }
    function overtimeReedit(apply) {
        return http.put('/overtime/reedit', apply);
    }
    function overtimeCancel(id) {
        return http.post('/overtime/cancel', { id: id });
    }

    // 出差
    function tripPage(pageNum, pageSize) {
        return http.get('/trip/all/list', { params: { pageNum: pageNum, pageSize: pageSize } });
    }
    function attendanceOne(userId, date) {
        return http.get('/attendance/today', { params: { userId: userId, date: date } });
    }
    function attendanceClockList(userId, date) {
        return http.get('/attendanceClockLog/list', { params: { userId: userId, date: date } });
    }
    function attendanceClock(payload) {
        return http.post('/attendanceClockLog/clock', payload);
    }

    function tripMine(userId) {
        return http.get('/trip/mine', { params: { userId: userId } });
    }
    function tripDetail(id) {
        return http.get('/trip/' + id);
    }
    function tripApply(apply) {
        return http.post('/trip/apply', apply);
    }
    function tripReedit(apply) {
        return http.put('/trip/reedit', apply);
    }
    function tripDelete(id) {
        return http.delete('/trip/' + id);
    }
    function tripAll() {
        return http.get('/trip/all');
    }
    function tripAudit(id, auditStatus, auditorId) {
        return http.put('/trip/audit', null, { params: { id: id, auditStatus: auditStatus, auditorId: auditorId } });
    }

    // 考勤打卡
    function clockAdd(log) {
        return http.post('/attendanceClockLog', log);
    }
    function clockList(userId, date) {
        return http.get('/attendanceClockLog/list', { params: { userId: userId, date: date } });
    }

    // 考勤汇总
    function attendanceToday(userId) {
        return http.get('/attendance/today', { params: { userId: userId } });
    }
    function attendanceSchedule(userId) {
        return http.get('/attendance/schedule', { params: { userId: userId } });
    }
    function attendanceRange(userId, start, end) {
        return http.get('/attendance/range', { params: { userId: userId, start: start, end: end } });
    }
    function attendanceSummary(userId, start, end) {
        return http.get('/attendance/summary', { params: { userId: userId, start: start, end: end } });
    }
    function attendanceRecalc(userId, date) {
        return http.post('/attendance/recalc', null, { params: { userId: userId, date: date } });
    }

    // 我的排班（按日期区间逐天返回当天班次）
    function scheduleWeek(userId, startDate, endDate) {
        return http.get('/userSchedule/week', { params: { userId: userId, startDate: startDate, endDate: endDate } });
    }

    // 我的排班（整月，给考勤页日历用）
    function scheduleMonth(userId, yearMonth) {
        return http.get('/userSchedule/month', { params: { userId: userId, yearMonth: yearMonth } });
    }

    // 工作日历（排班）：返回该用户部门生效的日历记录（部门覆盖全局，只有被调整过的日期才有记录）
    function workCalendarMonth(yearMonth) {
        return http.get('/workCalendar/month', { params: { yearMonth: yearMonth } });
    }

    // 请假
    function leaveApply(apply) {
        return http.post('/leaveApply/apply', apply);
    }
    function leaveMine(userId) {
        return http.get('/leaveApply/mine', { params: { userId: userId } });
    }
    function leaveAll() {
        return http.get('/leaveApply/all');
    }
    function leaveDetail(id) {
        return http.get('/leaveApply/' + id);
    }
    function leaveAudit(id, status, rejectReason, auditorId) {
        return http.put('/leaveApply/audit', null, { params: { id: id, status: status, rejectReason: rejectReason, auditorId: auditorId } });
    }
    function leaveReedit(apply) {
        return http.put('/leaveApply/reedit', apply);
    }
    function leaveCancel(id) {
        return http.post('/leaveApply/cancel/' + id);
    }
    function leaveUpdateCert(id, file) {
        var fd = new FormData();
        fd.append('file', file);
        return http.post('/leaveApply/cert?id=' + encodeURIComponent(id), fd, { headers: { 'Content-Type': 'multipart/form-data' } });
    }

    // 审批流（员工端只读自己的申请节点）
    function approvalRecords(applyType, applyId) {
        return http.get('/approval/records', { params: { applyType: applyType, applyId: applyId } });
    }

    // 消息中心
    function messageList(userId) {
        return http.get('/message/list', { params: { userId: userId } });
    }
    function messageUnread(userId) {
        return http.get('/message/unread', { params: { userId: userId } });
    }
    function messageRead(id) {
        return http.post('/message/read/' + id, null);
    }
    function messageReadAll(userId) {
        return http.post('/message/readAll', null, { params: { userId: userId } });
    }
    function messageReadByBiz(userId, bizType, bizId) {
        return http.post('/message/readByBiz', null, { params: { userId: userId, bizType: bizType, bizId: bizId } });
    }
    function messageDelete(id) {
        return http.delete('/message/' + id);
    }
    function messageDeleteAll(userId) {
        return http.delete('/message/all', { params: { userId: userId } });
    }
    function messageDeleteRead(userId) {
        return http.delete('/message/read', { params: { userId: userId } });
    }

    // 公告
    function noticePublished() {
        return http.get('/notice/published');
    }
    function noticeDetail(id) {
        return http.get('/notice/' + id);
    }

    function noticePublished() {
        return http.get('/notice/published');
    }
    function noticeDetail(id) {
        return http.get('/notice/' + id);
    }

    // 补卡
    function repairApply(apply) {
        return http.post('/clockRepairApply/apply', apply);
    }
    function repairMine(userId) {
        return http.get('/clockRepairApply/mine', { params: { userId: userId } });
    }
    function repairAll() {
        return http.get('/clockRepairApply/all');
    }
    function repairDetail(id) {
        return http.get('/clockRepairApply/' + id);
    }
    function repairAudit(id, status, auditorId) {
        return http.put('/clockRepairApply/audit', null, { params: { id: id, auditStatus: status, auditorId: auditorId } });
    }
    function repairReedit(apply) {
        return http.put('/clockRepairApply/reedit', apply);
    }
    function repairCancel(id) {
        return http.post('/clockRepairApply/cancel/' + id);
    }

    function resignationMine(userId) {
        return http.get('/resignationApply/mine', { params: { userId: userId } });
    }
    function resignationApply(apply) {
        return http.post('/resignationApply/apply', apply);
    }
    function resignationReedit(apply) {
        return http.put('/resignationApply/reedit', apply);
    }
    function resignationDelete(id) {
        return http.delete('/resignationApply/' + id);
    }

    function reimburseSubmit(reimburse) {
        return http.post('/reimburse/trip/submit', reimburse);
    }
    function reimburseMine(userId) {
        return http.get('/reimburse/trip/mine', { params: { userId: userId } });
    }
    function reimburseDetail(id) {
        return http.get('/reimburse/trip/' + id);
    }
    function reimburseEdit(reimburse) {
        return http.put('/reimburse/trip/edit', reimburse);
    }
    function reimburseDelete(id) {
        return http.delete('/reimburse/trip/' + id);
    }
    function reimburseAll() {
        return http.get('/reimburse/trip/all');
    }

    window.API = {
        TOKEN_KEY: TOKEN_KEY,
        http: http,
        decodeToken: decodeToken,
        tokenExpired: tokenExpired,
        login: login,
        logout: logout,
        sendEmailCode: sendEmailCode,
        register: register,
        sendResetCode: sendResetCode,
        resetPassword: resetPassword,
        userList: userList,
        userDetail: userDetail,
        userAdd: userAdd,
        userUpdate: userUpdate,
        userDelete: userDelete,
        uploadAvatar: uploadAvatar,
        deptList: deptList,
        postList: postList,
        postListByDept: postListByDept,
        overtimeAll: overtimeAll,
        overtimeMine: overtimeMine,
        overtimeDetail: overtimeDetail,
        overtimeApply: overtimeApply,
        overtimeReedit: overtimeReedit,
        overtimeCancel: overtimeCancel,
        tripPage: tripPage,
        attendanceOne: attendanceOne,
        attendanceClockList: attendanceClockList,
        attendanceClock: attendanceClock,
        tripMine: tripMine,
        tripDetail: tripDetail,
        tripApply: tripApply,
        tripReedit: tripReedit,
        tripDelete: tripDelete,
        tripAll: tripAll,
        tripAudit: tripAudit,
        clockAdd: clockAdd,
        clockList: clockList,
        attendanceToday: attendanceToday,
        attendanceSchedule: attendanceSchedule,
        attendanceRange: attendanceRange,
        attendanceSummary: attendanceSummary,
        attendanceRecalc: attendanceRecalc,
        scheduleWeek: scheduleWeek,
        scheduleMonth: scheduleMonth,
        workCalendarMonth: workCalendarMonth,
        leaveApply: leaveApply,
        leaveMine: leaveMine,
        leaveAll: leaveAll,
        leaveDetail: leaveDetail,
        leaveAudit: leaveAudit,
        leaveReedit: leaveReedit,
        leaveCancel: leaveCancel,
        leaveUpdateCert: leaveUpdateCert,
        repairApply: repairApply,
        repairMine: repairMine,
        repairAll: repairAll,
        repairDetail: repairDetail,
        repairAudit: repairAudit,
        repairReedit: repairReedit,
        repairCancel: repairCancel,
        resignationMine: resignationMine,
        resignationApply: resignationApply,
        resignationReedit: resignationReedit,
        resignationDelete: resignationDelete,
        reimburseSubmit: reimburseSubmit,
        reimburseMine: reimburseMine,
        reimburseDetail: reimburseDetail,
        reimburseEdit: reimburseEdit,
        reimburseDelete: reimburseDelete,
        reimburseAll: reimburseAll,
        approvalRecords: approvalRecords,
        messageList: messageList,
        messageUnread: messageUnread,
        messageRead: messageRead,
        messageReadAll: messageReadAll,
        messageReadByBiz: messageReadByBiz,
        messageDelete: messageDelete,
        messageDeleteAll: messageDeleteAll,
        messageDeleteRead: messageDeleteRead,
        noticePublished: noticePublished,
        noticeDetail: noticeDetail
    };
})();