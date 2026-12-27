<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>自选 · 股票 K 线分析与选股系统</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/app.css?v=2">
</head>
<body>
<%@ include file="_nav.jspf" %>

<div class="wrap">
  <div class="page-head">
    <h1>我的自选</h1>
    <span class="sub" id="wl-count"></span>
  </div>

  <div class="card">
    <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:10px">
      <input class="inp" id="wl-code" placeholder="输入 6 位代码，如 600519" style="width:220px" maxlength="6">
      <button class="btn btn-primary" id="wl-add">加入自选</button>
      <span class="muted" style="font-size:12px" id="wl-msg"></span>
    </div>

    <table class="t">
      <thead><tr><th>代码</th><th>名称</th><th>最新</th><th>涨跌幅</th><th>成交额</th><th>日期</th><th></th></tr></thead>
      <tbody id="wl-body"></tbody>
    </table>
  </div>
</div>

<script>window.CTX = '${pageContext.request.contextPath}';</script>
<script src="${pageContext.request.contextPath}/static/js/app.js?v=2"></script>
<script>
(function () {
  var msgEl = document.getElementById('wl-msg');

  function row(it) {
    return '<tr>' +
      '<td class="mono">' + it.code + '</td>' +
      '<td>' + esc(it.name) + '</td>' +
      '<td class="mono">' + (it.close !== undefined ? fmtNum(it.close) : '—') + '</td>' +
      '<td class="mono ' + pctCls(it.pctChg) + '">' + (it.pctChg !== undefined ? fmtPct(it.pctChg) : '—') + '</td>' +
      '<td class="mono">' + (it.amount !== undefined && Number(it.amount) > 0 ? fmtAmt(it.amount) : '—') + '</td>' +
      '<td class="muted">' + (it.date || '—') + '</td>' +
      '<td><a href="' + CTX + '/chart?code=' + it.code + '">K 线</a>　' +
      '<a href="#" class="btn-link" data-del="' + it.code + '">移除</a></td>' +
      '</tr>';
  }

  function load() {
    api('/api/watchlist').then(function (list) {
      document.getElementById('wl-count').textContent = '共 ' + list.length + ' 只';
      document.getElementById('wl-body').innerHTML =
        (list || []).map(row).join('') ||
        '<tr><td colspan="7" class="empty">还没有自选股 —— 上面输入代码加一只</td></tr>';
      Array.prototype.forEach.call(document.querySelectorAll('[data-del]'), function (a) {
        a.onclick = function (e) {
          e.preventDefault();
          var code = a.getAttribute('data-del');
          fetch(CTX + '/api/watchlist/' + code, { method: 'DELETE', credentials: 'same-origin' })
            .then(function (r) { return r.json(); })
            .then(function (j) {
              if (j.code !== 0) { msgEl.textContent = j.msg || '删除失败'; return; }
              msgEl.textContent = '已移除 ' + code;
              load();
            });
        };
      });
    }).catch(function (e) { msgEl.textContent = e.message; });
  }

  document.getElementById('wl-add').onclick = function () {
    var code = document.getElementById('wl-code').value.trim();
    if (!/^\d{6}$/.test(code)) { msgEl.textContent = '请输入 6 位股票代码'; return; }
    msgEl.textContent = '提交中…';
    fetch(CTX + '/api/watchlist', {
      method: 'POST', credentials: 'same-origin',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
      body: 'code=' + encodeURIComponent(code)
    }).then(function (r) { return r.json(); }).then(function (j) {
      if (j.code !== 0) { msgEl.textContent = j.msg || '添加失败'; return; }
      msgEl.textContent = '已加入 ' + code;
      document.getElementById('wl-code').value = '';
      load();
    }).catch(function (e) { msgEl.textContent = e.message; });
  };

  document.getElementById('wl-code').addEventListener('keydown', function (e) {
    if (e.key === 'Enter') document.getElementById('wl-add').click();
  });

  load();
})();
</script>
</body>
</html>
