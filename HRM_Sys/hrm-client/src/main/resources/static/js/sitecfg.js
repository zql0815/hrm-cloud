/**
 * 端地址配置：改端口只改这里一处
 *   - 想换端口，直接改下面的 adminPort / clientPort（或在使用前设置 window.HRM_ADMIN_PORT）
 *   - 域名跟着当前访问地址走，不用写死 localhost
 */
(function () {
    var proto = String(location.protocol || '').indexOf('http') === 0 ? location.protocol : 'http:';
    var host = location.hostname || 'localhost';
    window.HRM = window.HRM || {};
    window.HRM.adminPort = window.HRM_ADMIN_PORT || 8081;
    window.HRM.clientPort = window.HRM_CLIENT_PORT || 8080;
    window.HRM.adminBase = proto + '//' + host + ':' + window.HRM.adminPort;
    window.HRM.clientBase = proto + '//' + host + ':' + window.HRM.clientPort;
})();
