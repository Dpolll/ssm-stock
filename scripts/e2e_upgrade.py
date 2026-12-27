"""升级后前端端到端：登录 → 行情首页 → 选股 → 自选（增/删）→ 后台 → K线。"""
from playwright.sync_api import sync_playwright

BASE = 'http://localhost:8080/ssm-stock'
SHOT = 'G:/zm/work/ssm-stock/scripts/'
logs = []

with sync_playwright() as p:
    b = p.chromium.launch(headless=True)
    page = b.new_context(viewport={'width': 1440, 'height': 920}).new_page()
    page.on('console', lambda m: logs.append((m.type, m.text)))
    page.on('pageerror', lambda e: logs.append(('pageerror', str(e))))

    # 登录
    page.goto(BASE + '/login')
    page.fill('#username', 'admin')
    page.fill('#password', 'admin123')
    page.click('button[type=submit]')
    page.wait_for_load_state('networkidle')
    page.wait_for_timeout(800)
    print('index url  :', page.url)
    print('ov-date    :', page.inner_text('#ov-date'))
    print('ov-total/up/down/flat:', page.inner_text('#ov-total'), page.inner_text('#ov-up'),
          page.inner_text('#ov-down'), page.inner_text('#ov-flat'))
    print('gainer rows:', page.locator('#gainers tr').count(), '| loser rows:', page.locator('#losers tr').count())
    print('stock rows :', page.locator('#stock-body tr').count(), '| pager:', page.inner_text('#page-info'))
    page.screenshot(path=SHOT + 'ui-index.png', full_page=True)

    # 选股
    page.goto(BASE + '/screen')
    page.wait_for_load_state('networkidle')
    page.wait_for_timeout(1000)
    print('strat cards:', page.locator('.strat').count(), '| title:', page.inner_text('#sc-title'),
          '|', page.inner_text('#sc-meta'))
    print('screen rows:', page.locator('#sc-body tr').count())
    page.click('.strat[data-key="rsi_oversold"]')
    page.wait_for_timeout(1200)
    print('after click :', page.inner_text('#sc-title'), '|', page.inner_text('#sc-meta'))
    page.screenshot(path=SHOT + 'ui-screen.png', full_page=True)

    # 自选
    page.goto(BASE + '/watchlist')
    page.wait_for_load_state('networkidle')
    page.wait_for_timeout(500)
    page.fill('#wl-code', '600519')
    page.click('#wl-add')
    page.wait_for_timeout(1200)
    print('watch rows after add:', page.locator('#wl-body tr').count(), '|', page.inner_text('#wl-msg'))
    print('watch first row    :', page.inner_text('#wl-body tr:first-child').replace('\n', ' ')[:120])
    page.screenshot(path=SHOT + 'ui-watchlist.png', full_page=True)
    page.click('a[data-del="600519"]')
    page.wait_for_timeout(1000)
    print('after del rows:', page.locator('#wl-body tr').count(), '|', page.inner_text('#wl-msg'))

    # 后台
    page.goto(BASE + '/admin')
    page.wait_for_load_state('networkidle')
    page.wait_for_timeout(800)
    print('admin stats:', page.inner_text('#ad-stocks'), page.inner_text('#ad-date'),
          page.inner_text('#ad-ok'), page.inner_text('#ad-failed'))
    print('task rows  :', page.locator('#ad-body tr').count())
    page.screenshot(path=SHOT + 'ui-admin.png', full_page=True)

    # K线
    page.goto(BASE + '/chart?code=600519')
    page.wait_for_load_state('networkidle')
    page.wait_for_timeout(1000)
    print('chart title:', page.inner_text('#stock-title'), '| sub:', page.inner_text('#stock-sub'))
    print('canvas     :', page.locator('#chart canvas').count())
    page.screenshot(path=SHOT + 'ui-chart.png', full_page=True)

    errs = [x for x in logs if x[0] in ('error', 'pageerror')]
    print('console errors:', len(errs))
    for t, m in errs[:10]:
        print('   ', t, m[:200])
    b.close()
