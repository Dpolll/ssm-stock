# -*- coding: utf-8 -*-
"""手绘风格业务流程图（Pillow 版）。
线条：沿路径取点 + 随机抖动 + 轻微重描；字体：楷体 simkai.ttf。
输出：G:\\zm\\work\\ssm-stock\\docs\\业务流程图-手绘.png
"""
import math
import random
from PIL import Image, ImageDraw, ImageFont

OUT = r'G:\zm\work\ssm-stock\docs\业务流程图-手绘.png'
FONT = r'C:\Windows\Fonts\simkai.ttf'

W, H = 1800, 2280
INK = (26, 26, 26)
BG = (255, 252, 242)

random.seed(7)


def px(u):
    return u / 100.0 * W


def py(v):
    return (1.0 - v / 100.0) * H


img = Image.new('RGB', (W, H), BG)
d = ImageDraw.Draw(img)

f_box = ImageFont.truetype(FONT, 33)
f_title = ImageFont.truetype(FONT, 44)
f_small = ImageFont.truetype(FONT, 25)


# ---------- 手绘折线 ----------
def wobble(pts, amp=1.6):
    return [(x + random.uniform(-amp, amp), y + random.uniform(-amp, amp)) for x, y in pts]


def stroke(pts, width=4, color=INK, amp=1.6, double=True):
    p1 = wobble(pts, amp)
    d.line(p1, fill=color, width=width, joint='curve')
    if double:                      # 重描一笔，像手画时来回蹭
        p2 = wobble(pts, amp * 1.4)
        d.line(p2, fill=color, width=max(1, width - 2), joint='curve')


def rounded_rect_pts(x0, y0, x1, y1, r, seg=10):
    pts = []

    def arc(cx, cy, a0, a1):
        for i in range(seg + 1):
            a = math.radians(a0 + (a1 - a0) * i / seg)
            pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))

    pts.append((x0 + r, y0))
    pts.append((x1 - r, y0))
    arc(x1 - r, y0 + r, -90, 0)
    pts.append((x1, y1 - r))
    arc(x1 - r, y1 - r, 0, 90)
    pts.append((x0 + r, y1))
    arc(x0 + r, y1 - r, 90, 180)
    pts.append((x0, y0 + r))
    arc(x0 + r, y0 + r, 180, 270)
    pts.append(pts[0])
    return pts


def box(cx, cy, w, h, text):
    x0, y0 = px(cx - w / 2), py(cy + h / 2)
    x1, y1 = px(cx + w / 2), py(cy - h / 2)
    stroke(rounded_rect_pts(x0, y0, x1, y1, 22), width=4)
    # 文字居中（多行）
    lines = text.split('\n')
    line_h = f_box.size + 14
    total = line_h * len(lines)
    ty = (y0 + y1) / 2 - total / 2
    for ln in lines:
        bb = d.textbbox((0, 0), ln, font=f_box)
        d.text(((x0 + x1) / 2 - (bb[2] - bb[0]) / 2, ty), ln, font=f_box, fill=INK)
        ty += line_h


def arrow(p_from, p_to, rad=0.0, dash=None):
    """p_from / p_to 为像素坐标；rad 弧度弯曲量（0=直线）。"""
    x0, y0 = p_from
    x1, y1 = p_to
    mx, my = (x0 + x1) / 2, (y0 + y1) / 2
    dx, dy = x1 - x0, y1 - y0
    cx, cy = mx - dy * rad, my + dx * rad      # 控制点
    pts = []
    n = 28
    for i in range(n + 1):
        t = i / n
        xx = (1 - t) ** 2 * x0 + 2 * (1 - t) * t * cx + t ** 2 * x1
        yy = (1 - t) ** 2 * y0 + 2 * (1 - t) * t * cy + t ** 2 * y1
        pts.append((xx, yy))
    if dash:
        # 虚线：按段画
        for i in range(0, n - 1, 2):
            d.line(wobble(pts[i:i + 2], 1.2), fill=INK, width=4)
    else:
        stroke(pts, width=4, double=False)
    # 箭头（手画的 V 形）
    ang = math.atan2(y1 - pts[-3][1], x1 - pts[-3][0])
    for da in (math.radians(28), -math.radians(28)):
        ex = x1 - 26 * math.cos(ang + da)
        ey = y1 - 26 * math.sin(ang + da)
        d.line([(x1, y1), (ex, ey)], fill=INK, width=4)


# ---------- 版面 ----------
BW, BH = 42, 7.6
LX, RX = 24, 76
YS = [88, 76, 64, 52, 40, 28]

ADMIN = [
    "管理员登录后台\n（/login，角色 ADMIN）",
    "点「立即抓取」\n（或每天 17:30 定时）",
    "遍历 stock 表\n沪深 300 成分股 300 只",
    "调行情接口\n东财 push2his（失败熔断 → 腾讯 fqkline）",
    "解析 Kline → batchUpsert\n写入 stock_daily",
    "fetch_task 记账\ntotal / ok / failed",
]
USER = [
    "用户登录 /login\n（BCrypt 校验，Session）",
    "/index 搜索 600519\n→ /chart?code=600519",
    "GET /api/kline\n?code=600519&indicator=ma",
    "KlineService 读库 500 根\n→ IndicatorService 现算",
    "返回 {dates, kline[], series{}}\n→ lightweight-charts 渲染",
    "切 MA / MACD / RSI / BOLL\n/screen 选股 → 命中列表",
]

for cx, texts, title in ((LX, ADMIN, '管理员（ADMIN）'), (RX, USER, '用户（USER）')):
    bb = d.textbbox((0, 0), title, font=f_title)
    d.text((px(cx) - (bb[2] - bb[0]) / 2, py(96.6) - f_title.size / 2), title, font=f_title, fill=INK)
    stroke([(px(cx - 15), py(93.9)), (px(cx + 15), py(93.9))], width=4)
    arrow((px(cx), py(93.2)), (px(cx), py(YS[0] + BH / 2 + 0.5)))
    for i, y in enumerate(YS):
        box(cx, y, BW, BH, texts[i])
        if i < len(YS) - 1:
            arrow((px(cx), py(y - BH / 2 - 0.4)), (px(cx), py(YS[i + 1] + BH / 2 + 0.4)))

# 虚线：管理员写 stock_daily → 用户读 stock_daily
arrow((px(LX + BW / 2 + 0.8), py(YS[4])), (px(RX - BW / 2 - 0.8), py(YS[3])),
      rad=0.12, dash=True)
label = 'stock_daily\n131,500 行'
ty = py(57.5) - (f_small.size + 8)
for ln in label.split('\n'):
    bb = d.textbbox((0, 0), ln, font=f_small)
    d.text((px(50) - (bb[2] - bb[0]) / 2, ty), ln, font=f_small, fill=INK)
    ty += f_small.size + 8

note = '注：实线为业务流程，虚线为数据依赖（stock_daily 写 → 读）'
bb = d.textbbox((0, 0), note, font=f_small)
d.text((px(50) - (bb[2] - bb[0]) / 2, py(20.6)), note, font=f_small, fill=(70, 70, 70))

img.save(OUT)
print('saved', OUT, img.size)

# 裁掉底部空白（保留 30px 边）
from PIL import ImageChops
diff = ImageChops.difference(img, Image.new(img.mode, img.size, BG))
bb = diff.getbbox()
if bb:
    img = img.crop((max(0, bb[0] - 30), max(0, bb[1] - 30),
                    min(W, bb[2] + 30), min(H, bb[3] + 30)))
    img.save(OUT)
    print('cropped ->', img.size)
