<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>K 线 · <c:out value="${code}"/></title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/app.css?v=2">
</head>
<body>
<%@ include file="_nav.jspf" %>

<div class="wrap">
  <div class="chart-head">
    <div>
      <h2 id="stock-title"><c:out value="${code}"/></h2>
      <div class="chart-sub" id="stock-sub"></div>
    </div>

    <div class="ind-tabs">
      <button data-ind="ma" class="active">MA</button>
      <button data-ind="macd">MACD</button>
      <button data-ind="rsi">RSI</button>
      <button data-ind="boll">BOLL</button>
    </div>

    <div id="legend" class="legend"></div>

    <div class="chart-actions">
      <button class="btn btn-sm" id="btn-watch">+ 加自选</button>
    </div>
  </div>

  <div id="chart" class="chart-box"></div>
</div>

<script>
  window.APP_CTX = '${pageContext.request.contextPath}';
  window.APP_CODE = '<c:out value="${code}"/>';
  window.CTX = '${pageContext.request.contextPath}';
</script>
<script src="${pageContext.request.contextPath}/static/js/lightweight-charts.standalone.production.js"></script>
<script src="${pageContext.request.contextPath}/static/js/chart.js?v=2"></script>
<script src="${pageContext.request.contextPath}/static/js/app.js?v=2"></script>
<script>
(function () {
  var btn = document.getElementById('btn-watch');
  if (!btn) { return; }
  btn.onclick = function () {
    fetch(CTX + '/api/watchlist', {
      method: 'POST', credentials: 'same-origin',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
      body: 'code=' + encodeURIComponent(APP_CODE)
    }).then(function (r) { return r.json(); }).then(function (j) {
      alert(j.code === 0 ? '已加入自选：' + APP_CODE : (j.msg || '操作失败'));
    }).catch(function (e) { alert(e.message); });
  };
})();
</script>
</body>
</html>
