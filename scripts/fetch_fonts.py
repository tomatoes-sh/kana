import os
import struct
import urllib.request

FONT_DIR = r"c:\Users\gpart\Downloads\antigravity\kana-app\app\src\main\res\font"
os.makedirs(FONT_DIR, exist_ok=True)

FONTS = {
    "zen_maru_gothic_regular.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/zenmarugothic/ZenMaruGothic-Regular.ttf",
    "zen_maru_gothic_medium.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/zenmarugothic/ZenMaruGothic-Medium.ttf",
    "zen_maru_gothic_bold.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/zenmarugothic/ZenMaruGothic-Bold.ttf",
    "zen_maru_gothic_black.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/zenmarugothic/ZenMaruGothic-Black.ttf",
    "zen_kaku_gothic_new_regular.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/zenkakugothicnew/ZenKakuGothicNew-Regular.ttf",
    "zen_kaku_gothic_new_medium.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/zenkakugothicnew/ZenKakuGothicNew-Medium.ttf",
    "zen_kaku_gothic_new_bold.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/zenkakugothicnew/ZenKakuGothicNew-Bold.ttf",
    "klee_one_regular.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/kleeone/KleeOne-Regular.ttf",
    "klee_one_semibold.ttf": "https://raw.githubusercontent.com/google/fonts/main/ofl/kleeone/KleeOne-SemiBold.ttf",
}

for filename, url in FONTS.items():
    dst = os.path.join(FONT_DIR, filename)
    if os.path.exists(dst) and os.path.getsize(dst) > 500_000:
        print(f"SKIP {filename} ({os.path.getsize(dst)//1024} KB)")
        continue
    print(f"GET  {filename} ...")
    req = urllib.request.Request(url, headers={"User-Agent": "kana-app-builder/1.0"})
    with urllib.request.urlopen(req, timeout=60) as resp:
        data = resp.read()
    magic = data[:4]
    if magic not in (b"\x00\x01\x00\x00", b"OTTO", b"true"):
        raise RuntimeError(f"Invalid font header for {filename}: {magic!r}")
    with open(dst, "wb") as f:
        f.write(data)
    print(f"OK   {filename} ({len(data)//1024} KB)")
