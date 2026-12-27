"""端到端：登录 → K 线页 → 切 4 个指标 → 截图 + 收集 console 错误。

用法：python scripts/e2e_chart.py
前提：Tomcat 8080 已起，/ssm-stock 已部署，库里有 600519 日线。
"""
from playwright.sync_api import sync_playwright

BASE = 'http://localhost:8080/ssm-stock'
SHOT_DIR = 'G:/zm/work/ssm-stock/scripts'

logs = []

with sync_playwright() as p:
    browser = p.chromium.launch(headless=True)
    ctx = browser.new_context(viewport={'width': 1440, 'height': 900})
    page = ctx.new_page()
    page.on('console', lambda m: logs.append((m.type, m.text)))
    page.on('pageerror', lambda e: logs.append(('pageerror', str(e))))

    # 1) 登录
    page.goto(BASE + '/login')
    page.fill('#username', 'admin')
    page.fill('#password', 'admin123')
    page.click('button[type=submit]')
    page.wait_for_load_state('networkidle')
    print('after login url :', page.url)
    print('index title     :', page.title())
    print('index rows      :', page.locator('table.grid tbody tr').count())

    # 2) K 线页
    page.goto(BASE + '/chart?code=600519')
    page.wait_for_load_state('networkidle')
    page.wait_for_timeout(1000)

    print('chart title     :', page.inner_text('#stock-title'))
    print('legend          :', page.inner_text('#legend'))
    print('canvas count    :', page.locator('#chart canvas').count())
    page.screenshot(path=SHOT_DIR + '/shot-ma.png', full_page=True)

    # 3) 切指标
    for ind in ('macd', 'rsi', 'boll'):
        page.click('.ind-tabs button[data-ind="%s"]' % ind)
        page.wait_for_timeout(1200)
        print('indicator %-5s : canvas=%d' % (ind, page.locator('#chart canvas').count()))
        page.screenshot(path=SHOT_DIR + '/shot-%s.png' % ind, full_page=True)

    # 4) console
    print('--- console ---')
    errs = [x for x in logs if x[0] in ('error', 'pageerror')]
    for t, txt in logs[-20:]:
        print(' ', t, '|', txt[:200])
    print('console errors  :', len(errs))

    browser.close()
