/**
 * 管理端入口守卫（同步执行，放在 <head> 最前面）
 *
 *  作用：还没渲染任何内容就先判断有没有登录态
 *   - 没有 token / 角色不是 admin、hr、leader → 立刻 replace 到统一登录页，页面一个像素都不画
 *   - 带 ?ticket= 进来的放行（票据由 index.html 去换正式 token，服务端会校验）
 *   - 通过检查后再把文档显示出来，避免白屏闪烁
 *
 *  依赖：本文件必须先加载 /js/authstore.js
 */
(function () {
    var root = document.documentElement;
    try { root.style.visibility = 'hidden'; } catch (e) { }

    function goLogin() {
        // 被嵌在管理端外壳的 iframe 里时，直接把最外层窗口送去登录页，
        // 避免登录页出现在右侧内容区
        if (window.top !== window.self) {
            try { window.top.location.replace('/pages/login.html'); return; } catch (e) { }
        }
        location.replace('/pages/login.html');
    }

    // 票据进场：交给 index.html 校验
    if (/[?&]ticket=/.test(String(location.search || ''))) {
        try { root.style.visibility = ''; } catch (e) { }
        return;
    }

    try {
        if (!window.AuthStore) { goLogin(); return; }
        var token = window.AuthStore.getItem('token');
        var role = String(window.AuthStore.getItem('roleKey') || '').toLowerCase();
        var okRole = role.split(',').map(function (r) { return r.trim(); })
            .some(function (r) { return r === 'admin' || r === 'hr' || r === 'leader'; });

        if (!token || !okRole) {
            try { window.AuthStore.clear(); } catch (e) { }
            goLogin();
            return;
        }
        root.style.visibility = '';
    } catch (e) {
        goLogin();
    }
})();
