/**
 * K 线页逻辑：/api/kline → 蜡烛图 + 成交量 + 当前指标。
 * 依赖：lightweight-charts v4（standalone，全局 LightweightCharts）。
 * 口径：指标里的 null → 只传 {time} 的 whitespace 点，线会断开（不用 0 顶）。
 */
(function () {
  'use strict';

  var ctx = window.APP_CTX || '';
  var code = window.APP_CODE || '600519';
  var chartEl = document.getElementById('chart');
  var legendEl = document.getElementById('legend');
  var titleEl = document.getElementById('stock-title');

  var chart = LightweightCharts.createChart(chartEl, {
    width: chartEl.clientWidth || 900,
    height: 560,
    layout: { background: { color: '#0f1218' }, textColor: '#9aa4b2' },
    grid: {
      vertLines: { color: 'rgba(255,255,255,0.04)' },
      horzLines: { color: 'rgba(255,255,255,0.04)' }
    },
    rightPriceScale: { borderColor: 'rgba(255,255,255,0.08)' },
    timeScale: { borderColor: 'rgba(255,255,255,0.08)' },
    crosshair: { mode: LightweightCharts.CrosshairMode.Normal }
  });

  var candleSeries = chart.addCandlestickSeries({
    upColor: '#ef5350', downColor: '#26a69a',
    borderUpColor: '#ef5350', borderDownColor: '#26a69a',
    wickUpColor: '#ef5350', wickDownColor: '#26a69a'
  });

  var volSeries = chart.addHistogramSeries({
    priceFormat: { type: 'volume' },
    priceScaleId: 'vol'
  });
  chart.priceScale('vol').applyOptions({ scaleMargins: { top: 0.82, bottom: 0 } });

  // 当前指标的附加序列（切指标时要整体清掉）
  var extras = [];

  function removeExtras() {
    for (var i = 0; i < extras.length; i++) {
      chart.removeSeries(extras[i]);
    }
    extras = [];
  }

  function addLine(color, scaleId) {
    var s = chart.addLineSeries({
      color: color,
      lineWidth: 1,
      priceLineVisible: false,
      lastValueVisible: false,
      priceScaleId: scaleId || 'right'
    });
    extras.push(s);
    return s;
  }

  function addHist(scaleId) {
    var s = chart.addHistogramSeries({
      priceScaleId: scaleId,
      priceLineVisible: false,
      lastValueVisible: false
    });
    extras.push(s);
    return s;
  }

  // null → {time}（whitespace 点）→ 线断开
  function toPoints(values, dates) {
    var points = [];
    for (var i = 0; i < values.length; i++) {
      if (values[i] === null || values[i] === undefined) {
        points.push({ time: dates[i] });
      } else {
        points.push({ time: dates[i], value: values[i] });
      }
    }
    return points;
  }

  function fmt(n) {
    return (n === null || n === undefined) ? '-' : Number(n).toFixed(2);
  }

  function showLegend(bar) {
    if (!bar) {
      legendEl.textContent = '';
      return;
    }
    legendEl.textContent = '开 ' + fmt(bar.open) + '  高 ' + fmt(bar.high) +
      '  低 ' + fmt(bar.low) + '  收 ' + fmt(bar.close);
  }

  function render(data) {
    var dates = data.dates;
    var k = data.kline;
    var s = data.series || {};

    var candles = [];
    var vols = [];
    for (var i = 0; i < k.length; i++) {
      candles.push({
        time: dates[i], open: k[i].open, high: k[i].high, low: k[i].low, close: k[i].close
      });
      vols.push({
        time: dates[i],
        value: k[i].volume,
        color: k[i].close >= k[i].open ? 'rgba(239,83,80,0.45)' : 'rgba(38,166,154,0.45)'
      });
    }
    candleSeries.setData(candles);
    volSeries.setData(vols);
    removeExtras();

    var ind = data.indicator;

    if (ind === 'macd') {
      var h = [];
      for (i = 0; i < s.hist.length; i++) {
        if (s.hist[i] === null) {
          h.push({ time: dates[i] });
        } else {
          h.push({
            time: dates[i], value: s.hist[i],
            color: s.hist[i] >= 0 ? 'rgba(239,83,80,0.6)' : 'rgba(38,166,154,0.6)'
          });
        }
      }
      addHist('ind').setData(h);
      addLine('#f5c542', 'ind').setData(toPoints(s.dif, dates));
      addLine('#42a5f5', 'ind').setData(toPoints(s.dea, dates));
      chart.priceScale('ind').applyOptions({ scaleMargins: { top: 0.7, bottom: 0 } });

    } else if (ind === 'rsi') {
      var rsiSeries = addLine('#ab47bc', 'ind');
      rsiSeries.setData(toPoints(s.rsi, dates));
      rsiSeries.createPriceLine({
        price: 70, color: '#f85149', lineWidth: 1,
        lineStyle: LightweightCharts.LineStyle.Dashed, axisLabelVisible: true, title: '70'
      });
      rsiSeries.createPriceLine({
        price: 30, color: '#26a69a', lineWidth: 1,
        lineStyle: LightweightCharts.LineStyle.Dashed, axisLabelVisible: true, title: '30'
      });
      chart.priceScale('ind').applyOptions({ scaleMargins: { top: 0.7, bottom: 0 } });

    } else if (ind === 'boll') {
      addLine('#42a5f5').setData(toPoints(s.mid, dates));
      addLine('#f5c542').setData(toPoints(s.upper, dates));
      addLine('#26c6da').setData(toPoints(s.lower, dates));

    } else {
      addLine('#f5c542').setData(toPoints(s.ma5, dates));
      addLine('#42a5f5').setData(toPoints(s.ma10, dates));
      addLine('#ab47bc').setData(toPoints(s.ma20, dates));
      addLine('#26c6da').setData(toPoints(s.ma60, dates));
    }

    if (chart.timeScale) {
      chart.timeScale().fitContent();
    }
    if (candles.length) {
      showLegend(candles[candles.length - 1]);
    }
  }

  chart.subscribeCrosshairMove(function (param) {
    if (!param || !param.time || !param.seriesData) {
      return;
    }
    var bar = param.seriesData.get(candleSeries);
    if (bar) {
      showLegend(bar);
    }
  });

  function load(indicator) {
    var url = ctx + '/api/kline?code=' + encodeURIComponent(code) +
      '&indicator=' + encodeURIComponent(indicator);
    fetch(url, { credentials: 'same-origin' })
      .then(function (r) {
        if (r.status === 401) {
          window.location.href = ctx + '/login';
          throw new Error('未登录');
        }
        return r.json();
      })
      .then(function (j) {
        if (j.code !== 0) {
          alert(j.msg || '加载失败');
          return;
        }
        titleEl.textContent = j.data.code + '  ' + j.data.name;
        var bars = j.data.kline || [];
        var subEl = document.getElementById('stock-sub');
        if (subEl && bars.length) {
          var lastBar = bars[bars.length - 1];
          var prevBar = bars.length > 1 ? bars[bars.length - 2] : null;
          var pct = prevBar ? (lastBar.close - prevBar.close) / prevBar.close * 100 : 0;
          subEl.textContent = '最新 ' + Number(lastBar.close).toFixed(2) + '   ' +
            (pct > 0 ? '+' : '') + pct.toFixed(2) + '%';
          subEl.className = 'chart-sub ' + (pct > 0 ? 'up' : (pct < 0 ? 'down' : 'flat'));
        }
        render(j.data);
      })
      .catch(function (e) {
        console.error(e);
      });
  }

  var tabs = document.querySelectorAll('.ind-tabs button');
  Array.prototype.forEach.call(tabs, function (btn) {
    btn.addEventListener('click', function () {
      Array.prototype.forEach.call(tabs, function (b) { b.classList.remove('active'); });
      btn.classList.add('active');
      load(btn.getAttribute('data-ind'));
    });
  });

  window.addEventListener('resize', function () {
    chart.applyOptions({ width: chartEl.clientWidth });
  });

  load('ma');
})();
