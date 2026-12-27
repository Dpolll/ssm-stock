# -*- coding: utf-8 -*-
"""画一张“手绘风格”的系统主要业务流程图（任务2 配图）。
- 线条抖动：matplotlib path.sketch
- 字体：楷体（simkai.ttf），看起来像手写
输出：G:\\zm\\work\\ssm-stock\\docs\\业务流程图-手绘.png
"""
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch
from matplotlib.font_manager import FontProperties

OUT = r'G:\zm\work\ssm-stock\docs\业务流程图-手绘.png'
KAI = FontProperties(fname=r'C:\Windows\Fonts\simkai.ttf')

plt.rcParams['path.sketch'] = (1.0, 100, 2)      # 手绘抖动：scale, length, randomness
plt.rcParams['axes.unicode_minus'] = False

fig, ax = plt.subplots(figsize=(10, 12.6), dpi=200)
fig.patch.set_facecolor('#fffdf5')
ax.set_facecolor('#fffdf5')
ax.set_xlim(0, 100)
ax.set_ylim(0, 100)
ax.axis('off')

W, H = 42, 7.6
LX, RX = 24, 76
YS = [88, 76, 64, 52, 40, 28]

INK = '#1a1a1a'


def box(cx, cy, w, h, text, fs=12.2):
    x, y = cx - w / 2, cy - h / 2
    ax.add_patch(FancyBboxPatch((x, y), w, h,
                                boxstyle="round,pad=0,rounding_size=1.4",
                                linewidth=1.9, edgecolor=INK, facecolor='white'))
    ax.text(cx, cy, text, ha='center', va='center', fontproperties=KAI,
            fontsize=fs, color=INK, linespacing=1.45)


def arrow(p1, p2, rad=0.0, ls='solid', lw=1.7):
    ax.add_patch(FancyArrowPatch(p1, p2, arrowstyle='-|>', mutation_scale=15,
                                 linewidth=lw, color=INK, linestyle=ls,
                                 shrinkA=0, shrinkB=0,
                                 connectionstyle='arc3,rad=%s' % rad))


ADMIN = [
    "管理员登录后台\n（/login，角色 ADMIN）",
    "点「立即抓取」\n（或每天 17:30 定时）",
    "遍历 stock 表\n沪深 300 成分股 300 只",
    "调行情接口\n东财 push2his（失败熔断 → 腾讯 fqkline）",
    "解析 Kline → batchUpsert\n写入 stock_daily",
    "fetch_task 记账\n total / ok / failed",
]

USER = [
    "用户登录 /login\n（BCrypt 校验，Session）",
    "/index 搜索 600519\n→ /chart?code=600519",
    "GET /api/kline\n?code=600519&indicator=ma",
    "KlineService 读库 500 根\n→ IndicatorService 现算",
    "返回 {dates, kline[], series{}}\n→ lightweight-charts 渲染",
    "切 MA / MACD / RSI / BOLL\n/screen 选股 → 命中列表",
]

for cx, ys, texts, title in ((LX, YS, ADMIN, '管理员（ADMIN）'),
                             (RX, YS, USER, '用户（USER）')):
    ax.text(cx, 96.3, title, ha='center', va='center', fontproperties=KAI,
            fontsize=15, color=INK)
    ax.plot([cx - 15, cx + 15], [93.9, 93.9], color=INK, linewidth=1.6)
    arrow((cx, 93.3), (cx, ys[0] + H / 2 + 0.4))
    for i, y in enumerate(ys):
        box(cx, y, W, H, texts[i])
        if i < len(ys) - 1:
            arrow((cx, y - H / 2 - 0.4), (cx, ys[i + 1] + H / 2 + 0.4))

# 数据依赖：管理员写 stock_daily → 用户读 stock_daily（虚线）
arrow((LX + W / 2 + 0.6, YS[4]), (RX - W / 2 - 0.6, YS[3]), rad=-0.12, ls=(0, (5, 4)))
ax.text(50, 55.5, 'stock_daily\n131,500 行', ha='center', va='center',
        fontproperties=KAI, fontsize=10.5, color=INK, linespacing=1.25)

# 图注
ax.text(50, 5.5, '注：实线为业务流程，虚线为数据依赖（stock_daily 写 → 读）',
        ha='center', va='center', fontproperties=KAI, fontsize=10, color='#444444')

plt.subplots_adjust(0, 0, 1, 1)
plt.savefig(OUT, dpi=200, facecolor=fig.get_facecolor())
print('saved', OUT)
