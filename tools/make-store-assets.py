#!/usr/bin/env python3
"""Playストア掲載用アセット生成（アップロードは手作業）。
生成物: preview/store-assets/{icon-512,feature-graphic,screenshot-1,screenshot-2}.png
Run: python3 tools/make-store-assets.py
"""
import math
import os
import sys

import importlib.util  # noqa: E402

_spec = importlib.util.spec_from_file_location(
    "make_icons", os.path.join(os.path.dirname(os.path.abspath(__file__)),
                               "make-icons.py"))
_mod = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(_mod)
draw_umbrella = _mod.draw_umbrella
from PIL import Image, ImageDraw, ImageFont  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
OUT = os.path.join(ROOT, "preview", "store-assets")
NAVY = (0x23, 0x2F, 0x3E)
BLUE = (0x2E, 0x7F, 0xC2)
ORANGE = (0xE0, 0x7B, 0x24)
GREY = (0x6B, 0x76, 0x84)
LIGHT = (0xDC, 0xE0, 0xE4)
BG = (0xF7, 0xF8, 0xFA)
WHITE = (255, 255, 255)
BOLD = "/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc"
REG = "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc"


def font(size, bold=False):
    return ImageFont.truetype(BOLD if bold else REG, size)


def text_w(d, s, f):
    return d.textbbox((0, 0), s, font=f)[2]


def draw_clothing(d, cx, top, u, stage):
    """服装シルエット（Draw.java の簡略再現）。stage 0=ダウン 1=コート"""
    color = NAVY if stage <= 1 else (0x3E, 0x6B, 0x8C)
    half = (24 if stage == 0 else 20) * u
    bottom = top + (92 if stage == 1 else 84) * u
    # 袖
    for sgn in (-1, 1):
        d.polygon([(cx + sgn * half * 0.55, top + 6 * u),
                   (cx + sgn * (half + 14 * u), top + 34 * u),
                   (cx + sgn * (half + 6 * u), top + 44 * u),
                   (cx + sgn * half * 0.8, top + 26 * u)], fill=color)
    # 身頃
    d.rounded_rectangle([cx - half, top, cx + half, bottom],
                        radius=8 * u, fill=color)
    # 襟
    d.polygon([(cx - 9 * u, top), (cx + 9 * u, top), (cx, top + 14 * u)],
              fill=WHITE)
    if stage == 0:  # ダウンのキルティング
        for i in range(1, 4):
            y = top + i * 20 * u
            d.line([cx - half + 3 * u, y, cx + half - 3 * u, y],
                   fill=WHITE, width=max(2, round(2.4 * u)))
    else:  # コートのボタンとベルト
        for i in range(3):
            y = top + (26 + i * 16) * u
            r = 2.6 * u
            d.ellipse([cx - r, y - r, cx + r, y + r], fill=(0x10, 0x16, 0x1F))
        y = top + 62 * u
        d.line([cx - half + 2 * u, y, cx + half - 2 * u, y],
               fill=WHITE, width=max(2, round(3 * u)))


def draw_folding(d, cx, top, u):
    """畳んだ傘（小さく畳まれた傘＋短い柄とベルト）"""
    d.polygon([(cx, top), (cx - 13 * u, top + 52 * u),
               (cx + 13 * u, top + 52 * u)], fill=BLUE)
    d.line([cx - 13 * u, top + 40 * u, cx + 13 * u, top + 40 * u],
           fill=NAVY, width=max(2, round(5 * u)))
    d.line([cx, top + 52 * u, cx, top + 74 * u], fill=NAVY,
           width=max(2, round(4 * u)))
    hook = [(cx - 5.5 * u + 5.5 * u * math.cos(math.radians(a)),
             top + 74 * u + 5.5 * u * math.sin(math.radians(a)))
            for a in range(0, 181, 10)]
    d.line(hook, fill=NAVY, width=max(2, round(4 * u)), joint="curve")


def card(d, box, radius=36):
    d.rounded_rectangle(box, radius=radius, fill=WHITE, outline=LIGHT, width=3)


def make_icon():
    img = Image.new("RGBA", (512, 512), WHITE + (255,))
    img.alpha_composite(draw_umbrella(512))
    img.save(os.path.join(OUT, "icon-512.png"))


def make_feature():
    img = Image.new("RGB", (1024, 500), WHITE)
    d = ImageDraw.Draw(img)
    glyph = draw_umbrella(430)
    img.paste(glyph, (40, 35), glyph)
    d = ImageDraw.Draw(img)
    x = 480
    d.text((x, 120), "傘と服装", font=font(104, True), fill=NAVY)
    sub = ["今日は長傘か折りたたみ傘か、",
           "何を着ていくかが一目で分かる"]
    for i, line in enumerate(sub):
        d.text((x + 4, 270 + i * 58), line, font=font(36), fill=GREY)
    img.save(os.path.join(OUT, "feature-graphic.png"))


def graph(d, x, y, w, h):
    """雨量棒＋体感温度線（6時〜21時）"""
    hours = list(range(6, 22))
    rain = [0, 0, .2, .5, 1.2, 2.4, 3.0, 2.2, 1.0, .4, .1, 0, 0, 0, 0, 0]
    temp = [4, 4, 5, 6, 7, 8, 9, 10, 10, 9, 9, 8, 7, 7, 6, 6]
    top = 3.6
    bw = w / len(hours)
    # 1mm/h ライン
    ly = y + h - h * 1.0 / top
    for xx in range(int(x), int(x + w), 18):
        d.line([xx, ly, xx + 10, ly], fill=(0x9F, 0xC3, 0xE0), width=3)
    d.text((x + 560, ly - 44), "1mm/h＝長傘の目安", font=font(30),
           fill=(0x5B, 0x8C, 0xB8))
    for i, r in enumerate(rain):
        if r <= 0:
            continue
        bh = h * r / top
        d.rectangle([x + i * bw + 4, y + h - bh, x + (i + 1) * bw - 4, y + h],
                    fill=BLUE)
    # 体感温度線（2〜12℃をグラフ高さに対応）
    pts = [(x + (i + .5) * bw, y + h - h * (t - 2) / 10) for i, t in enumerate(temp)]
    d.line(pts, fill=ORANGE, width=7, joint="curve")
    for i in range(0, len(hours), 3):
        px, py = pts[i]
        d.ellipse([px - 9, py - 9, px + 9, py + 9], fill=ORANGE)
        s = f"{temp[i]}℃"
        d.text((px - text_w(d, s, font(34, True)) / 2, py - 58), s,
               font=font(34, True), fill=(0xC4, 0x6A, 0x1B))
        s = f"{hours[i]}時"
        d.text((px - text_w(d, s, font(32)) / 2, y + h + 14), s,
               font=font(32), fill=GREY)
    # 外出・帰宅・現在マーカー
    for hour, label, color in [(8, "外出", (0xC4, 0x6A, 0x1B)),
                               (20, "帰宅", (0xC4, 0x6A, 0x1B)),
                               (7, "現在", (0xB3, 0x26, 0x1E))]:
        px = x + (hour - 6 + .5) * bw
        for yy in range(int(y), int(y + h), 16):
            d.line([px, yy, px, yy + 9], fill=color, width=3)
        off = -34 if label == "現在" else 34 if label == "外出" else 0
        d.text((px + off - text_w(d, label, font(30, True)) / 2, y - 46), label,
               font=font(30, True), fill=color)


def screenshot1():
    img = Image.new("RGB", (1080, 1920), BG)
    d = ImageDraw.Draw(img)
    d.text((64, 70), "傘と服装", font=font(64, True), fill=NAVY)
    d.text((64, 160), "今日・東京都心付近", font=font(44), fill=GREY)
    card(d, (48, 250, 1032, 980))
    # 通勤グループ
    d.text((96, 300), "通勤", font=font(46, True), fill=NAVY)
    glyph = draw_umbrella(300)
    img.paste(glyph, (80, 380), glyph)
    d = ImageDraw.Draw(img)
    draw_clothing(d, 470, 410, 2.6, 1)
    for cx, label in [(230, "長傘"), (470, "コート 5℃")]:
        f = font(42, True)
        d.text((cx - text_w(d, label, f) / 2, 700), label, font=f, fill=NAVY)
    # 区切り
    d.line([580, 300, 580, 930], fill=LIGHT, width=3)
    # 今・近所グループ
    d.text((630, 300), "今・近所 7:15 雨", font=font(42, True), fill=NAVY)
    draw_folding(d, 720, 420, 3.4)
    draw_clothing(d, 930, 410, 2.6, 0)
    for cx, label in [(720, "折りたたみ傘"), (930, "ダウン 4℃")]:
        f = font(34, True)
        d.text((cx - text_w(d, label, f) / 2, 700), label, font=f, fill=NAVY)
    d.text((96, 810), "結論：長傘（雨 9時〜15時ごろ、最大 3.0mm/h）",
           font=font(40), fill=GREY)
    d.text((96, 875), "外出 8時の体感 5℃／帰宅時の体感 6℃",
           font=font(40), fill=GREY)
    # グラフカード
    card(d, (48, 1030, 1032, 1720))
    d.line([96, 1105, 170, 1105], fill=ORANGE, width=8)
    d.text((186, 1078), "体感温度", font=font(38), fill=GREY)
    d.rectangle([400, 1080, 440, 1130], fill=BLUE)
    d.text((456, 1078), "雨量　雨は最大 3.0mm/h（12時）", font=font(38), fill=GREY)
    graph(d, 96, 1230, 888, 360)
    d.text((64, 1780), "データ：Open-Meteo", font=font(36), fill=GREY)
    img.save(os.path.join(OUT, "screenshot-1.png"))


def button(d, box, label, primary=False):
    fill = NAVY if primary else WHITE
    d.rounded_rectangle(box, radius=24, fill=fill, outline=LIGHT, width=3)
    f = font(42, primary)
    d.text(((box[0] + box[2] - text_w(d, label, f)) / 2,
            (box[1] + box[3]) / 2 - 30), label, font=f,
           fill=WHITE if primary else NAVY)


def screenshot2():
    img = Image.new("RGB", (1080, 1920), BG)
    d = ImageDraw.Draw(img)
    d.text((64, 70), "設定", font=font(64, True), fill=NAVY)
    d.text((64, 160), "この端末だけの設定です。外出・帰宅の",
           font=font(40), fill=GREY)
    d.text((64, 215), "時刻と場所に合わせて設定できます。",
           font=font(40), fill=GREY)
    card(d, (48, 310, 1032, 1090))
    d.text((96, 360), "判定の設定", font=font(50, True), fill=NAVY)
    d.text((96, 445), "判定地点：東京都心付近", font=font(44), fill=GREY)
    button(d, (96, 530, 984, 640), "地名を検索して選ぶ")
    button(d, (96, 670, 984, 780), "現在地を使う")
    button(d, (96, 810, 984, 920), "外出時刻　8時")
    button(d, (96, 950, 984, 1060), "帰宅時間帯　19時〜21時")
    card(d, (48, 1100, 1032, 1620))
    d.text((96, 1150), "朝の通知", font=font(50, True), fill=NAVY)
    d.text((96, 1235), "傘が必要な日だけ、朝に通知します。",
           font=font(42), fill=GREY)
    button(d, (96, 1330, 984, 1440), "通知時刻　7:00")
    button(d, (96, 1470, 984, 1580), "ホーム画面にウィジェットを追加")
    button(d, (48, 1680, 1032, 1810), "レポートを送信", primary=True)
    img.save(os.path.join(OUT, "screenshot-2.png"))


def main():
    os.makedirs(OUT, exist_ok=True)
    make_icon()
    make_feature()
    screenshot1()
    screenshot2()
    print("store assets done")


if __name__ == "__main__":
    main()
