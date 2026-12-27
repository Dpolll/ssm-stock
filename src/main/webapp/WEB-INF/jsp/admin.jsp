<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>后台 · 股票 K 线分析与选股系统</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/app.css?v=2">
</head>
<body>
<%@ include file="_nav.jspf" %>

<div class="wrap">
  <div class="page-head">
    <h1>管理后台</h1>
    <span class="sub">行情抓取 · 抓取任务</span>
  </div>

  <div class="grid g4">
    <div class="card stat"><div class="num" id="ad-stocks">–</div><div class="lbl">股票数</div></div>
    <div class="card stat"><div class="num" id="ad-date" style="font-size:20px;padding-top:6px">–</div><div class="lbl">最新交易日</div></div>
    <div class="card stat"><div class="num down" id="ad-ok">–</div><div class="lbl">最近任务成功</div></div>
    <div class="card stat"><div class="num up" id="ad-failed">–</div><div class="lbl">最近任务失败</div></div>
  </div>

  <div class="card" style="margin-top:14px">
    <h3>抓取行情</h3>
    <p class="muted" style="font-size:12px;margin:0 0 10px">
      每天 17:30 自动全量重抓（前复权，历史随除权重算）；也可以点下面按钮立刻跑一次（300 只，约 5~8 分钟）。
    </p>
    <button class="btn btn-primary" id="ad-fetch">立即抓取</button>
    <span class="muted" style="margin-left:10px;font-size:12px" id="ad-msg"></span>
  </div>

  <div class="card" style="margin-top:14px">
    <h3>抓取任务（最近 10 次）</h3>
    <table class="t">
      <thead>
      <tr><th>#</th><th>开始</th><th>结束</th><th>total</th><th>ok</th><th>failed</th><th>状态</th><th>备注</th></tr>
      </thead>
      <tbody id="ad-body"></tbody>
    </table>
  </div>
</div>

<script>window.CTX = '${pageContext.request.contextPath}';</script>
<script src="${pageContext.request.contextPath}/static/js/app.js?v=2"></script>
<script>
(function () {
  var msgEl = document.getElementById('ad-msg');
  var timer = null;

  function statusTag(s) {
    if (s === 'DONE') return '<span class="tag green">DONE</span>';
    if (s === 'FAILED') return '<span class="tag red">FAILED</span>';
    return '<span class="tag">' + esc(s || '-') + '</span>';
  }

  function taskRow(t) {
    return '<tr>' +
      '<td class="mono">' + t.id + '</td>' +
      '<td class="muted">' + (t.startedAt || '-') + '</td>' +
      '<td class="muted">' + (t.finishedAt || '-') + '</td>' +
      '<td class="mono">' + (t.total === null ? '-' : t.total) + '</td>' +
      '<td class="mono down">' + (t.ok === null ? '-' : t.ok) + '</td>' +
      '<td class="mono up">' + (t.failed === null ? '-' : t.failed) + '</td>' +
      '<td>' + statusTag(t.status) + '</td>' +
      '<td class="muted" style="max-width:320px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">' +
      esc(t.message || '') + '</td>' +
      '</tr>';
  }

  function loadOverview() {
    api('/api/market/overview').then(function (d) {
      document.getElementById('ad-stocks').textContent = d.total;
      document.getElementById('ad-date').textContent = d.date || '—';
    }).catch(function (e) { console.error(e); });
  }

  function loadTasks() {
    api('/api/admin/fetch/list').then(function (list) {
      list = list || [];
      document.getElementById('ad-body').innerHTML =
        list.map(taskRow).join('') || '<tr><td colspan="8" class="empty">还没有抓取记录</td></tr>';
      if (list.length) {
        document.getElementById('ad-ok').textContent = list[0].ok;
        document.getElementById('ad-failed').textContent = list[0].failed;
        var running = !!list[0].running;   // 看后端内存里的 running，而不是跑挂后残留的 status
        document.getElementById('ad-fetch').disabled = running;
        if (running) {
          msgEl.textContent = '抓取中…  ' + (list[0].ok || 0) + ' / ' + (list[0].total || 0);
          if (!timer) { timer = setInterval(function () { loadTasks(); }, 3000); }
        } else if (timer) {
          clearInterval(timer); timer = null;
          msgEl.textContent = '最近一次：' + list[0].status + '（ok ' + list[0].ok + ' / failed ' + list[0].failed + '）';
          loadOverview();
        }
      }
    }).catch(function (e) { msgEl.textContent = e.message; });
  }

  document.getElementById('ad-fetch').onclick = function () {
    msgEl.textContent = '提交中…';
    fetch(CTX + '/api/admin/fetch', { method: 'POST', credentials: 'same-origin' })
      .then(function (r) { return r.json(); })
      .then(function (j) {
        msgEl.textContent = j.code === 0 ? '已开始抓取' : (j.msg || '启动失败');
        loadTasks();
      })
      .catch(function (e) { msgEl.textContent = e.message; });
  };

  loadOverview();
  loadTasks();
})();
</script>
</body>
</html>
