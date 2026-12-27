# -*- coding: utf-8 -*-
"""用 Mermaid（标准流程图工具）渲染「系统主要业务流程图」。
思路：两张独立的 mermaid 流程图（管理员链 / 用户链）→ HTML 左右并排 → 整体截图。
本地 mermaid.min.js + Playwright Chromium。
输出：G:\\zm\\work\\ssm-stock\\docs\\业务流程图-手绘.png（沿用同一路径，fill_shixun1.py 直接取）
"""
import pathlib
from playwright.sync_api import sync_playwright

OUT = r'G:\zm\work\ssm-stock\docs\业务流程图-手绘.png'
HTML = r'G:\zm\work\ssm-stock\docs\_flow.html'

S1 = r'''flowchart TD
    A1["管理员登录后台 /login"] --> A2["点「立即抓取」<br/>或每天 17:30 定时"]
    A2 --> A3["遍历 stock 表<br/>沪深 300 成分股 300 只"]
    A3 --> A4["调行情接口<br/>东财 push2his（失败熔断 → 腾讯 fqkline）"]
    A4 --> A5["解析 Kline → batchUpsert<br/>写入 stock_daily"]
    A5 --> A6["fetch_task 记 total / ok / failed"]
'''

S2 = r'''flowchart TD
    U1["用户登录 /login<br/>BCrypt 校验 · Session"] --> U2["/index 搜索 600519<br/>→ /chart?code=600519"]
    U2 --> U3["GET /api/kline<br/>?code=600519&indicator=ma"]
    U3 --> U4["KlineService 读 500 根<br/>→ IndicatorService 现算"]
    U4 --> U5["返回 {dates, kline[], series{}}<br/>→ lightweight-charts 渲染"]
    U5 --> U6["切 MA / MACD / RSI / BOLL<br/>/screen 选股 → 命中列表"]
'''

html = """<!DOCTYPE html>
<html><head><meta charset="utf-8">
<style>
body{margin:0;background:#ffffff;font-family:"Microsoft YaHei","SimHei",sans-serif}
#out{display:inline-block;padding:18px}
.cols{display:flex;gap:26px;align-items:flex-start}
.t{text-align:center;font-size:20px;font-weight:700;margin-bottom:6px}
.note{margin-top:10px;font-size:14px;color:#333}
</style>
</head><body>
<div id="out">
  <div class="cols">
    <div><div class="t">管理员（ADMIN）</div><div id="g1"></div></div>
    <div><div class="t">用户（USER）</div><div id="g2"></div></div>
  </div>
  <div class="note">注：用户侧的 K 线、指标与选股都读管理员写入的 stock_daily（131,500 行）。</div>
</div>
<script src="file:///G:/zm/work/vendor/mermaid.min.js"></script>
<script>
const S1 = String.raw`%s`;
const S2 = String.raw`%s`;
mermaid.initialize({ startOnLoad: false, theme: 'default', securityLevel: 'loose',
                     flowchart: { useMaxWidth: false, htmlLabels: true } });
window.__render = async function () {
  const r1 = await mermaid.render('m1', S1);
  document.getElementById('g1').innerHTML = r1.svg;
  const r2 = await mermaid.render('m2', S2);
  document.getElementById('g2').innerHTML = r2.svg;
  return true;
};
</script></body></html>
""" % (S1.replace('`', "'"), S2.replace('`', "'"))

pathlib.Path(HTML).write_text(html, encoding='utf-8')

with sync_playwright() as p:
    b = p.chromium.launch()
    page = b.new_page(viewport={'width': 1800, 'height': 1400}, device_scale_factor=2)
    page.goto(pathlib.Path(HTML).as_uri())
    page.wait_for_function("typeof mermaid !== 'undefined'")
    page.evaluate("window.__render()")
    page.wait_for_timeout(400)
    el = page.query_selector('#out')
    print('box', el.bounding_box())
    el.screenshot(path=OUT)
    b.close()

print('saved', OUT)
