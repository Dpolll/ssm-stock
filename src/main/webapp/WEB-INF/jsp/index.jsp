<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>行情 · 股票 K 线分析与选股系统</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/app.css?v=2">
</head>
<body>
<%@ include file="_nav.jspf" %>

<div class="wrap">
  <div class="page-head">
    <h1>沪深 300 行情</h1>
    <span class="sub" id="ov-date">最新交易日 —</span>
  </div>

  <div class="grid g4">
    <div class="card stat"><div class="num" id="ov-total">–</div><div class="lbl">股票数</div></div>
    <div class="card stat"><div class="num up" id="ov-up">–</div><div class="lbl">上涨</div></div>
    <div class="card stat"><div class="num down" id="ov-down">–</div><div class="lbl">下跌</div></div>
    <div class="card stat"><div class="num flat" id="ov-flat">–</div><div class="lbl">平盘</div></div>
  </div>

  <div class="grid g2" style="margin-top:14px">
    <div class="card">
      <h3>涨幅榜 TOP 8</h3>
      <table class="t">
        <thead><tr><th>代码</th><th>名称</th><th>最新</th><th>涨跌幅</th><th></th></tr></thead>
        <tbody id="gainers"></tbody>
      </table>
    </div>
    <div class="card">
      <h3>跌幅榜 TOP 8</h3>
      <table class="t">
        <thead><tr><th>代码</th><th>名称</th><th>最新</th><th>涨跌幅</th><th></th></tr></thead>
        <tbody id="losers"></tbody>
      </table>
    </div>
  </div>

  <div class="card" style="margin-top:14px">
    <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:8px">
      <h3 style="margin:0">股票列表</h3>
      <span class="muted" style="font-size:12px" id="list-total"></span>
      <span style="flex:1"></span>
      <input class="inp" id="kw" placeholder="代码 / 名称，如 600519 或 茅台" style="width:230px">
      <button class="btn btn-primary" id="btn-search">搜索</button>
    </div>
    <table class="t">
      <thead><tr><th>代码</th><th>名称</th><th>市场</th><th>标签</th><th></th></tr></thead>
      <tbody id="stock-body"></tbody>
    </table>
    <div class="pager">
      <button class="btn btn-sm" id="btn-prev">上一页</button>
      <span id="page-info">1 / 1</span>
      <button class="btn btn-sm" id="btn-next">下一页</button>
    </div>
  </div>
</div>

<script>window.CTX = '${pageContext.request.contextPath}';</script>
<script src="${pageContext.request.contextPath}/static/js/app.js?v=2"></script>
<script>
(function () {
  var page = 1, size = 20, keyword = '', pages = 1;

  function rankRow(q) {
    return '<tr>' +
      '<td class="mono">' + q.code + '</td>' +
      '<td>' + esc(q.name) + '</td>' +
      '<td class="mono">' + fmtNum(q.close) + '</td>' +
      '<td class="mono ' + pctCls(q.pctChg) + '">' + fmtPct(q.pctChg) + '</td>' +
      '<td><a href="' + CTX + '/chart?code=' + q.code + '">K 线</a></td>' +
      '</tr>';
  }

  function loadOverview() {
    api('/api/market/overview').then(function (d) {
      document.getElementById('ov-date').textContent = '最新交易日 ' + (d.date || '—');
      document.getElementById('ov-total').textContent = d.total;
      document.getElementById('ov-up').textContent = d.up;
      document.getElementById('ov-down').textContent = d.down;
      document.getElementById('ov-flat').textContent = d.flat;
      document.getElementById('gainers').innerHTML =
        (d.gainers || []).map(rankRow).join('') || '<tr><td colspan="5" class="empty">暂无</td></tr>';
      document.getElementById('losers').innerHTML =
        (d.losers || []).map(rankRow).join('') || '<tr><td colspan="5" class="empty">暂无</td></tr>';
    }).catch(function (e) { console.error(e); });
  }

  function stockRow(s) {
    return '<tr>' +
      '<td class="mono">' + s.code + '</td>' +
      '<td>' + esc(s.name) + '</td>' +
      '<td>' + (s.market === 1 ? '上交所' : '深交所') + '</td>' +
      '<td>' + (s.hs300 === 1 ? '<span class="tag">沪深300</span>' : '') + '</td>' +
      '<td><a href="' + CTX + '/chart?code=' + s.code + '">看 K 线 →</a></td>' +
      '</tr>';
  }

  function loadList() {
    var url = '/api/stocks?page=' + page + '&size=' + size +
      (keyword ? '&keyword=' + encodeURIComponent(keyword) : '');
    api(url).then(function (d) {
      document.getElementById('list-total').textContent = '共 ' + d.total + ' 只';
      document.getElementById('stock-body').innerHTML =
        (d.list || []).map(stockRow).join('') || '<tr><td colspan="5" class="empty">没有匹配的股票</td></tr>';
      pages = Math.max(1, Math.ceil(d.total / size));
      document.getElementById('page-info').textContent = page + ' / ' + pages;
      document.getElementById('btn-prev').disabled = page <= 1;
      document.getElementById('btn-next').disabled = page >= pages;
    }).catch(function (e) { console.error(e); });
  }

  document.getElementById('btn-search').onclick = function () {
    keyword = document.getElementById('kw').value.trim();
    page = 1;
    loadList();
  };
  document.getElementById('kw').onkeydown = function (e) {
    if (e.key === 'Enter') document.getElementById('btn-search').click();
  };
  document.getElementById('btn-prev').onclick = function () { if (page > 1) { page--; loadList(); } };
  document.getElementById('btn-next').onclick = function () { if (page < pages) { page++; loadList(); } };

  loadOverview();
  loadList();
})();
</script>
</body>
</html>
