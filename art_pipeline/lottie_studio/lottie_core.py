"""Core Bodymovin / Lottie 5.12 JSON compiler primitives for Kana v4.0.0.

Strictly enforces app-motion-animation Gates 3-6 (M07, M11, M12, M13):
- Clamped [0.0..1.0] Bezier easing handles ONLY (0 y>1.0 handles; explicit overshoot keyframes).
- Zero linear [0,0,1,1] easing on UI/character motion (supports Bodymovin "h": 1 hold cuts).
- First-key "ty" ordering on every shape dict + "ty": "tr" last in every "gr" "it" list.
- Minified JSON output with <= 2 decimal coordinate rounding for ultra-compact payloads
  (<= 5 KB Micro-UI bursts, <= 30 KB Cast/Spot rigs).
- Pure lineless Duolingo Feather flat geometric shapes (<= 12 vertices per path).
"""
from __future__ import annotations

import json
import math
from pathlib import Path
from typing import Any, Sequence


# Clamped [0..1] Duolingo motion curves matching gate1_to_3_motion_specs.md
EASE_FAST_OUT = (0.16, 1.0, 0.30, 1.0)
EASE_DECEL = (0.22, 1.0, 0.36, 1.0)
EASE_SETTLE = (0.40, 0.0, 0.20, 1.0)
EASE_SINE = (0.45, 0.05, 0.55, 0.95)
EASE_EXIT_ACCEL = (0.40, 0.0, 1.0, 1.0)
EASE_PINPOINT = (0.55, 0.0, 1.0, 0.45)

# Backward-compatible aliases (all strictly clamped to [0..1])
EASE_SMOOTH = EASE_SINE
EASE_OUT_SNAPPY = EASE_FAST_OUT
EASE_IN_ANTICIPATE = EASE_SETTLE

CAST_MARKERS_30FPS: list[dict[str, Any]] = [
    {"cm": "idle", "tm": 0, "dr": 72},
    {"cm": "speak", "tm": 72, "dr": 24},
    {"cm": "celebrate", "tm": 96, "dr": 27},
    {"cm": "miss", "tm": 123, "dr": 12},
]

CHEST_MARKERS_30FPS: list[dict[str, Any]] = [
    {"cm": "idle", "tm": 0, "dr": 48},
    {"cm": "celebrate", "tm": 48, "dr": 33},
    {"cm": "miss", "tm": 81, "dr": 12},
]


def hex_rgb(color_hex: str) -> list[float]:
    h = color_hex.lstrip("#")
    return [
        round(int(h[0:2], 16) / 255.0, 3),
        round(int(h[2:4], 16) / 255.0, 3),
        round(int(h[4:6], 16) / 255.0, 3),
        1.0,
    ]


def _num(v: float, dec: int = 2) -> int | float:
    r = round(float(v), dec)
    if r == int(r):
        return int(r)
    return r


def static_prop(val: Any) -> dict[str, Any]:
    if isinstance(val, (int, float)):
        return {"a": 0, "k": _num(val)}
    if isinstance(val, list):
        return {"a": 0, "k": [_num(x, 3) if isinstance(x, (int, float)) else x for x in val]}
    return {"a": 0, "k": val}


def _to_vec(v: Any) -> list[int | float]:
    if isinstance(v, (int, float)):
        return [_num(v)]
    return [_num(x) for x in v]


def _clamp01(v: float) -> int | float:
    return _num(max(0.0, min(1.0, float(v))), 2)


def anim_prop(
    keyframes: Sequence[tuple[float, Any, tuple[float, float, float, float] | str | None]],
) -> dict[str, Any]:
    """Build a Bodymovin keyframed property from [(frame, value, ease_or_'hold'_or_None), ...].

    Pass ease="hold" for instant zero-ghosting discrete state cuts (Bodymovin "h": 1).
    All cubic-bezier handles are strictly clamped to [0.0..1.0] (M13).
    """
    if len(keyframes) == 1:
        v = keyframes[0][1]
        return static_prop(v if isinstance(v, (int, float)) else _to_vec(v))

    kfs: list[dict[str, Any]] = []
    for idx, (t, val, ease) in enumerate(keyframes):
        s_vec = _to_vec(val)
        kf: dict[str, Any] = {"t": _num(t), "s": s_vec}
        if idx < len(keyframes) - 1:
            if ease == "hold":
                kf["h"] = 1
            else:
                ox, oy, ix, iy = ease if ease is not None else EASE_SINE
                ox, oy, ix, iy = _clamp01(ox), _clamp01(oy), _clamp01(ix), _clamp01(iy)
                if (ox, oy, ix, iy) == (0.0, 0.0, 1.0, 1.0):
                    ox, oy, ix, iy = EASE_SETTLE
                dim = len(s_vec)
                if dim == 1:
                    kf["o"] = {"x": [ox], "y": [oy]}
                    kf["i"] = {"x": [ix], "y": [iy]}
                else:
                    kf["o"] = {"x": [ox] * dim, "y": [oy] * dim}
                    kf["i"] = {"x": [ix] * dim, "y": [iy] * dim}
        kfs.append(kf)
    return {"a": 1, "k": kfs}


def hold_visibility(active_spans: Sequence[tuple[int, int]], op: int) -> dict[str, Any]:
    """Create crisp zero-ghosting discrete opacity holds ("h": 1) for active [start, end) spans."""
    if not active_spans:
        return static_prop(0)
    pts: list[tuple[float, float, str | None]] = []
    cur = 0
    for start, end in sorted(active_spans):
        start = max(0, min(op, start))
        end = max(start, min(op, end))
        if start > cur:
            if not pts:
                pts.append((0, 0, "hold"))
            pts.append((start, 100, "hold"))
        else:
            if not pts:
                pts.append((0, 100, "hold"))
            elif pts[-1][1] != 100:
                pts.append((start, 100, "hold"))
        if end < op:
            pts.append((end, 0, "hold"))
        cur = end
    if pts[-1][0] < op:
        pts.append((op, pts[-1][1], None))
    else:
        pts[-1] = (pts[-1][0], pts[-1][1], None)
    return anim_prop(pts)


def make_transform(
    p: Any = (0.0, 0.0),
    a: Any = (0.0, 0.0),
    s: Any = (100.0, 100.0),
    r: Any = 0.0,
    o: Any = 100.0,
) -> dict[str, Any]:
    def wrap(v: Any) -> dict[str, Any]:
        if isinstance(v, dict) and "a" in v:
            return v
        if isinstance(v, (int, float)):
            return static_prop(_num(v))
        return static_prop([_num(x) for x in v])

    return {
        "o": wrap(o),
        "r": wrap(r),
        "p": wrap(p),
        "a": wrap(a),
        "s": wrap(s),
    }


def sh_ellipse(w: float, h: float, cx: float = 0.0, cy: float = 0.0, name: str = "El") -> dict[str, Any]:
    return {
        "ty": "el",
        "d": 1,
        "p": static_prop([round(cx, 1), round(cy, 1)]),
        "s": static_prop([round(w, 1), round(h, 1)]),
        "nm": name,
    }


def sh_rect(
    w: float,
    h: float,
    r: float = 0.0,
    cx: float = 0.0,
    cy: float = 0.0,
    name: str = "Rc",
) -> dict[str, Any]:
    return {
        "ty": "rc",
        "d": 1,
        "p": static_prop([round(cx, 1), round(cy, 1)]),
        "s": static_prop([round(w, 1), round(h, 1)]),
        "r": static_prop(round(r, 1)),
        "nm": name,
    }


def sh_star(
    outer_r: float,
    inner_r: float,
    points: int = 4,
    cx: float = 0.0,
    cy: float = 0.0,
    rot: float = 0.0,
    outer_round: float = 24.0,
    inner_round: float = 18.0,
    name: str = "Sr",
) -> dict[str, Any]:
    return {
        "ty": "sr",
        "sy": 1,
        "d": 1,
        "pt": static_prop(points),
        "p": static_prop([round(cx, 1), round(cy, 1)]),
        "r": static_prop(round(rot, 1)),
        "ir": static_prop(round(inner_r, 1)),
        "is": static_prop(round(inner_round, 1)),
        "or": static_prop(round(outer_r, 1)),
        "os": static_prop(round(outer_round, 1)),
        "nm": name,
    }


def bezier_path_data(
    vertices: Sequence[tuple[float, float]],
    in_tangents: Sequence[tuple[float, float]] | None = None,
    out_tangents: Sequence[tuple[float, float]] | None = None,
    closed: bool = True,
) -> dict[str, Any]:
    n = len(vertices)
    if n > 12:
        raise ValueError(f"Path exceeds <=12 vertex cap: got {n}")
    ins = in_tangents if in_tangents is not None else [(0.0, 0.0)] * n
    outs = out_tangents if out_tangents is not None else [(0.0, 0.0)] * n
    return {
        "c": closed,
        "v": [[_num(x, 1), _num(y, 1)] for x, y in vertices],
        "i": [[_num(x, 1), _num(y, 1)] for x, y in ins],
        "o": [[_num(x, 1), _num(y, 1)] for x, y in outs],
    }


def sh_path(
    vertices: Sequence[tuple[float, float]],
    in_tangents: Sequence[tuple[float, float]] | None = None,
    out_tangents: Sequence[tuple[float, float]] | None = None,
    closed: bool = True,
    name: str = "Sh",
) -> dict[str, Any]:
    return {
        "ty": "sh",
        "ks": static_prop(bezier_path_data(vertices, in_tangents, out_tangents, closed)),
        "nm": name,
    }


def sh_morph_path(
    keyframes: Sequence[tuple[float, dict[str, Any], tuple[float, float, float, float] | str | None]],
    name: str = "Mp",
) -> dict[str, Any]:
    if not keyframes:
        raise ValueError(f"Empty morph keyframes for {name}")
    v0 = len(keyframes[0][1]["v"])
    c0 = bool(keyframes[0][1]["c"])
    if v0 > 12:
        raise ValueError(f"MorphPath {name} exceeds <=12 vertex cap: {v0}")
    kfs: list[dict[str, Any]] = []
    for idx, (t, shape_dict, ease) in enumerate(keyframes):
        if len(shape_dict["v"]) != v0 or bool(shape_dict["c"]) != c0:
            raise ValueError(f"MorphPath {name} vertex/closed mismatch at f={t}")
        kf: dict[str, Any] = {"t": round(float(t), 2), "s": [shape_dict]}
        if idx < len(keyframes) - 1:
            if ease == "hold":
                kf["h"] = 1
            else:
                ox, oy, ix, iy = ease if ease is not None else EASE_SINE
                ox, oy, ix, iy = _clamp01(ox), _clamp01(oy), _clamp01(ix), _clamp01(iy)
                if (ox, oy, ix, iy) == (0.0, 0.0, 1.0, 1.0):
                    ox, oy, ix, iy = EASE_SETTLE
                kf["o"] = {"x": ox, "y": oy}
                kf["i"] = {"x": ix, "y": iy}
        kfs.append(kf)
    return {"ty": "sh", "ks": {"a": 1, "k": kfs}, "nm": name}


def rounded_polygon_path(
    pts: Sequence[tuple[float, float]],
    corner_radius: float = 12.0,
) -> dict[str, Any]:
    """Generate a Feather-style rounded polygon (strictly <= 12 vertices for <= 6 corners)."""
    n = len(pts)
    if n * 2 > 12:
        raise ValueError(f"rounded_polygon_path with {n} corners produces {n*2} > 12 vertices")
    verts: list[tuple[float, float]] = []
    ins: list[tuple[float, float]] = []
    outs: list[tuple[float, float]] = []
    k = 0.552
    for idx in range(n):
        p_prev = pts[(idx - 1) % n]
        p_curr = pts[idx]
        p_next = pts[(idx + 1) % n]
        v1x, v1y = p_prev[0] - p_curr[0], p_prev[1] - p_curr[1]
        v2x, v2y = p_next[0] - p_curr[0], p_next[1] - p_curr[1]
        l1 = math.hypot(v1x, v1y) or 1.0
        l2 = math.hypot(v2x, v2y) or 1.0
        rad = min(corner_radius, l1 * 0.42, l2 * 0.42)
        a = (p_curr[0] + v1x / l1 * rad, p_curr[1] + v1y / l1 * rad)
        b = (p_curr[0] + v2x / l2 * rad, p_curr[1] + v2y / l2 * rad)
        verts.append(a)
        ins.append((0.0, 0.0))
        outs.append(((p_curr[0] - a[0]) * k, (p_curr[1] - a[1]) * k))
        verts.append(b)
        ins.append(((p_curr[0] - b[0]) * k, (p_curr[1] - b[1]) * k))
        outs.append((0.0, 0.0))
    return bezier_path_data(verts, ins, outs, closed=True)


def sh_fill(color_hex: str, opacity: Any = 100.0, name: str = "Fl") -> dict[str, Any]:
    o_prop = opacity if isinstance(opacity, dict) else static_prop(round(float(opacity), 1))
    return {"ty": "fl", "c": static_prop(hex_rgb(color_hex)), "o": o_prop, "r": 1, "nm": name}


def sh_stroke(
    color_hex: str,
    width: float,
    opacity: Any = 100.0,
    line_cap: int = 2,
    line_join: int = 2,
    name: str = "St",
) -> dict[str, Any]:
    o_prop = opacity if isinstance(opacity, dict) else static_prop(round(float(opacity), 1))
    return {
        "ty": "st",
        "c": static_prop(hex_rgb(color_hex)),
        "o": o_prop,
        "w": static_prop(round(width, 1)),
        "lc": line_cap,
        "lj": line_join,
        "ml": 4,
        "nm": name,
    }


def sh_trim(start: Any = 0.0, end: Any = 100.0, offset: Any = 0.0, name: str = "Tm") -> dict[str, Any]:
    def w(v: Any) -> dict[str, Any]:
        return v if isinstance(v, dict) else static_prop(round(float(v), 1))

    return {"ty": "tm", "s": w(start), "e": w(end), "o": w(offset), "m": 1, "nm": name}


def sh_group(
    items: Sequence[dict[str, Any]],
    p: Any = (0.0, 0.0),
    a: Any = (0.0, 0.0),
    s: Any = (100.0, 100.0),
    r: Any = 0.0,
    o: Any = 100.0,
    name: str = "Gr",
) -> dict[str, Any]:
    # "ty" MUST be first key (lottie-android Moshi parser) AND "tr" MUST be last item in "it" (M12)
    tr: dict[str, Any] = {"ty": "tr", "nm": "Tr"}
    tr.update(make_transform(p=p, a=a, s=s, r=r, o=o))
    return {"ty": "gr", "it": list(items) + [tr], "nm": name}


def shape_layer(
    ind: int,
    name: str,
    shapes: Sequence[dict[str, Any]],
    op: int,
    p: Any = (160.0, 160.0),
    a: Any = (0.0, 0.0),
    s: Any = (100.0, 100.0),
    r: Any = 0.0,
    o: Any = 100.0,
    parent: int | None = None,
    ip: int = 0,
) -> dict[str, Any]:
    layer: dict[str, Any] = {
        "ddd": 0,
        "ind": ind,
        "ty": 4,
        "nm": name,
        "sr": 1,
        "ks": make_transform(p=p, a=a, s=s, r=r, o=o),
        "ao": 0,
        "shapes": list(shapes),
        "ip": ip,
        "op": op,
        "st": 0,
        "bm": 0,
    }
    if parent is not None:
        layer["parent"] = parent
    return layer


def null_layer(
    ind: int,
    name: str,
    op: int,
    p: Any = (160.0, 160.0),
    a: Any = (0.0, 0.0),
    s: Any = (100.0, 100.0),
    r: Any = 0.0,
    o: Any = 100.0,
    parent: int | None = None,
) -> dict[str, Any]:
    layer: dict[str, Any] = {
        "ddd": 0,
        "ind": ind,
        "ty": 3,
        "nm": name,
        "sr": 1,
        "ks": make_transform(p=p, a=a, s=s, r=r, o=o),
        "ao": 0,
        "ip": 0,
        "op": op,
        "st": 0,
        "bm": 0,
    }
    if parent is not None:
        layer["parent"] = parent
    return layer


def make_lottie(
    name: str,
    layers: Sequence[dict[str, Any]],
    op: int = 135,
    fr: int = 30,
    w: int = 320,
    h: int = 320,
    markers: Sequence[dict[str, Any]] | None = None,
) -> dict[str, Any]:
    comp: dict[str, Any] = {
        "v": "5.12.2",
        "fr": fr,
        "ip": 0,
        "op": op,
        "w": w,
        "h": h,
        "nm": name,
        "ddd": 0,
        "assets": [],
        "layers": list(layers),
    }
    if markers is not None:
        comp["markers"] = list(markers)
    return comp


def write_minified_lottie(path: Path, comp: dict[str, Any]) -> int:
    path.parent.mkdir(parents=True, exist_ok=True)
    text = json.dumps(comp, separators=(",", ":"), ensure_ascii=False)
    raw = text.encode("utf-8")
    path.write_bytes(raw)
    return len(raw)
