/* 公共小工具：api() / 转义 / 数字格式化。每个页面先设 window.CTX，再引本文件。 */
(function () {
  'use strict';
  window.CTX = window.CTX || '';

  window.api = function (path, opts) {
    opts = opts || {};
    opts.credentials = 'same-origin';
    return fetch(window.CTX + path, opts).then(function (r) {
      if (r.status === 401) {
        window.location.href = window.CTX + '/login';
        throw new Error('未登录');
      }
      return r.json();
    }).then(function (j) {
      if (j.code !== 0) {
        throw new Error(j.msg || '请求失败');
      }
      return j.data;
    });
  };

  window.esc = function (s) {
    return String(s === null || s === undefined ? '' : s)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
  };

  window.fmtPct = function (v) {
    if (v === null || v === undefined || isNaN(v)) return '-';
    var n = Number(v);
    return (n > 0 ? '+' : '') + n.toFixed(2) + '%';
  };

  window.pctCls = function (v) {
    if (v === null || v === undefined || v === '' || isNaN(v)) return 'flat';
    var n = Number(v);
    return n > 0 ? 'up' : (n < 0 ? 'down' : 'flat');
  };

  window.fmtNum = function (v, d) {
    if (v === null || v === undefined || isNaN(v)) return '-';
    return Number(v).toFixed(d === undefined ? 2 : d);
  };

  window.fmtAmt = function (v) {
    if (v === null || v === undefined || isNaN(v)) return '-';
    var n = Number(v);
    if (n >= 1e8) return (n / 1e8).toFixed(2) + ' 亿';
    if (n >= 1e4) return (n / 1e4).toFixed(1) + ' 万';
    return n.toFixed(0);
  };
})();
