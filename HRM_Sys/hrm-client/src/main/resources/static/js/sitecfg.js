/**
 * 端地址配置：改端口只改这里一处
 *   - 想换端口，直接改下面的 adminPort / clientPort（或在使用前设置 window.HRM_ADMIN_PORT）
 *   - 域名跟着当前访问地址走，不用写死 localhost
 *   - 上云部署两端是不同域名：容器启动脚本会生成覆盖版 sitecfg.js，
 *     通过 window.HRM_ADMIN_BASE / HRM_CLIENT_BASE 注入完整地址
 */
(function () {
    var proto = String(location.protocol || '').indexOf('http') === 0 ? location.protocol : 'http:';
    var host = location.hostname || 'localhost';
    window.HRM = window.HRM || {};
    window.HRM.adminPort = window.HRM_ADMIN_PORT || 8081;
    window.HRM.clientPort = window.HRM_CLIENT_PORT || 8080;
    window.HRM.adminBase = window.HRM_ADMIN_BASE || (proto + '//' + host + ':' + window.HRM.adminPort);
    window.HRM.clientBase = window.HRM_CLIENT_BASE || (proto + '//' + host + ':' + window.HRM.clientPort);
})();
