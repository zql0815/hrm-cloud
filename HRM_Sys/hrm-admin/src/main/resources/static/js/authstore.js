/**
 * 管理端登录态存储（编码后存储，面板里看不到 token 明文）
 *
 *  规则（方案二：只允许「从登录流程进来」时继承登录态）：
 *  - 主存：当前标签页的 sessionStorage，键 hrm_admin_sess，整包编码
 *  - 镜像：localStorage，键 hrm_admin_cred，同样是编码串（F12 里只有一行看不懂的值）
 *  - 直接输入 / 新开标签打开 8081/index.html **不再自动继承**镜像，
 *    没有登录态就回统一登录页；只有 URL 带 ?from=login 或 ?adopt=1 时才继承
 *  - 正常登录走：8080 统一登录页 → 票据 → 8081/index.html?ticket=…，
 *    票据本身就带着登录态，不需要继承
 *  - 旧版本留下的明文键（token/username/roleKey/userId/avatar/realName）加载时自动清掉
 */
(function () {
    var S = window.sessionStorage;
    var L = window.localStorage;
    var COPY = ['token', 'username', 'roleKey', 'userId', 'avatar', 'realName'];
    var S_KEY = 'hrm_admin_sess';
    var L_KEY = 'hrm_admin_cred';
    var PHRASE = 'hrm#2026#adm';

    function enc(str) {
        var out = '';
        for (var i = 0; i < str.length; i++) {
            out += String.fromCharCode(str.charCodeAt(i) ^ PHRASE.charCodeAt(i % PHRASE.length));
        }
        return btoa(unescape(encodeURIComponent(out)));
    }

    function dec(box) {
        if (!box) return '';
        try {
            var raw = decodeURIComponent(escape(atob(box)));
            var out = '';
            for (var i = 0; i < raw.length; i++) {
                out += String.fromCharCode(raw.charCodeAt(i) ^ PHRASE.charCodeAt(i % PHRASE.length));
            }
            return out;
        } catch (e) { return ''; }
    }

    function read(storage, key) {
        var box = null;
        try { box = storage.getItem(key); } catch (e) { return {}; }
        if (!box) return {};
        try { return JSON.parse(dec(box) || '{}') || {}; } catch (e) { return {}; }
    }

    function write(storage, key, obj) {
        try { storage.setItem(key, enc(JSON.stringify(obj))); } catch (e) { /* 隐私模式等忽略 */ }
    }

    function sess() { return read(S, S_KEY); }
    function local() { return read(L, L_KEY); }
    function mirrored(k) { return COPY.indexOf(k) !== -1; }

    // 旧明文键 → 编码包（迁移），然后删掉明文
    (function migrateLegacy() {
        if (!sess().token) {
            var so = {}, sFound = false;
            for (var i = 0; i < COPY.length; i++) {
                var sv = S.getItem(COPY[i]);
                if (sv !== null) { so[COPY[i]] = sv; sFound = true; }
            }
            if (sFound) write(S, S_KEY, so);
        }
        if (!local().token) {
            var lo = {}, lFound = false;
            for (var j = 0; j < COPY.length; j++) {
                var lv = L.getItem(COPY[j]);
                if (lv !== null) { lo[COPY[j]] = lv; lFound = true; }
            }
            if (lFound) write(L, L_KEY, lo);
        }
        for (var k = 0; k < COPY.length; k++) {
            try { S.removeItem(COPY[k]); } catch (e) { }
            try { L.removeItem(COPY[k]); } catch (e) { }
        }
    })();

    window.AuthStore = {
        getItem: function (k) {
            var o = sess();
            return o[k] === undefined || o[k] === null ? null : o[k];
        },
        setItem: function (k, v) {
            var val = v === undefined || v === null ? '' : String(v);
            var o = sess();
            o[k] = val;
            write(S, S_KEY, o);
            if (mirrored(k)) {
                var p = local();
                p[k] = val;
                write(L, L_KEY, p);
            }
        },
        removeItem: function (k) {
            var o = sess();
            delete o[k];
            write(S, S_KEY, o);
            if (mirrored(k)) {
                var p = local();
                delete p[k];
                write(L, L_KEY, p);
            }
        },
        clear: function () {
            try { S.removeItem(S_KEY); } catch (e) { }
            try { L.removeItem(L_KEY); } catch (e) { }
        },
        /**
         * 只在「从登录流程过来」时才把镜像接过来：
         *   8081/index.html?from=login 或 ?adopt=1
         * 直接输入地址、拖新标签打开，一律不继承 —— 没有登录态就回统一登录页
         */
        adoptMirror: function () {
            var q = String(window.location.search || '');
            if (q.indexOf('from=login') < 0 && q.indexOf('adopt=1') < 0) return false;
            if (sess().token) return false;
            var p = local();
            if (!p.token) return false;
            write(S, S_KEY, p);
            return true;
        }
    };
})();
