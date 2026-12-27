<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>选股 · 股票 K 线分析与选股系统</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/app.css?v=2">
</head>
<body>
<%@ include file="_nav.jspf" %>

<div class="wrap">
  <div class="page-head">
    <h1>选股筛选</h1>
    <span class="sub">对沪深 300 只跑预置策略，命中的按今日涨跌幅排序</span>
  </div>

  <div class="grid g4" id="strategies"></div>

  <div class="card" style="margin-top:14px">
    <div style="display:flex;align-items:baseline;gap:12px;margin-bottom:6px">
      <h3 id="sc-title" style="margin:0">筛选结果</h3>
      <span class="muted" style="font-size:12px" id="sc-meta"></span>
    </div>
    <table class="t">
      <thead><tr><th>代码</th><th>名称</th><th>最新</th><th>涨跌幅</th><th>命中详情</th><th></th></tr></thead>
      <tbody id="sc-body"></tbody>
    </table>
  </div>
</div>

<script>window.CTX = '${pageContext.request.contextPath}';</script>
<script src="${pageContext.request.contextPath}/static/js/app.js?v=2"></script>
<script>
(function () {
  function hitRow(h) {
    return '<tr>' +
      '<td class="mono">' + h.code + '</td>' +
      '<td>' + esc(h.name) + '</td>' +
      '<td class="mono">' + fmtNum(h.close) + '</td>' +
      '<td class="mono ' + pctCls(h.pctChg) + '">' + fmtPct(h.pctChg) + '</td>' +
      '<td class="muted">' + esc(h.detail) + '</td>' +
      '<td><a href="' + CTX + '/chart?code=' + h.code + '">看 K 线</a></td>' +
      '</tr>';
  }

  function run(key) {
    Array.prototype.forEach.call(document.querySelectorAll('.strat'), function (el) {
      el.classList.toggle('on', el.getAttribute('data-key') === key);
    });
    document.getElementById('sc-title').textContent = '筛选结果';
    document.getElementById('sc-meta').textContent = '运行中…';
    api('/api/screen?strategy=' + encodeURIComponent(key)).then(function (d) {
      document.getElementById('sc-title').textContent = d.name + ' · ' + d.count + ' 只命中';
      document.getElementById('sc-meta').textContent =
        '共扫描 ' + d.total + ' 只 · 数据日 ' + (d.date || '—');
      document.getElementById('sc-body').innerHTML =
        (d.list || []).map(hitRow).join('') ||
        '<tr><td colspan="6" class="empty">这个策略今天没有命中的股票</td></tr>';
    }).catch(function (e) {
      document.getElementById('sc-meta').textContent = e.message;
    });
  }

  api('/api/screen/strategies').then(function (list) {
    document.getElementById('strategies').innerHTML = list.map(function (s) {
      return '<div class="card strat" data-key="' + s.key + '">' +
        '<div class="strat-n">' + esc(s.name) + '</div>' +
        '<div class="strat-d">' + esc(s.desc) + '</div></div>';
    }).join('');
    Array.prototype.forEach.call(document.querySelectorAll('.strat'), function (el) {
      el.onclick = function () { run(el.getAttribute('data-key')); };
    });
    if (list.length) run(list[0].key);
  });
})();
</script>
</body>
</html>
