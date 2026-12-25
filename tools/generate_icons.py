#!/usr/bin/env python3
"""Generate density-specific blue launcher fallbacks matching the adaptive icon."""

from pathlib import Path
from PIL import Image, ImageDraw


ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app" / "src" / "main" / "res"
DENSITIES = {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}
BLUE = (0, 122, 255, 255)
WHITE = (255, 255, 255, 255)


def draw_icon(size: int, round_icon: bool) -> Image.Image:
    scale = 4
    canvas_size = size * scale
    image = Image.new("RGBA", (canvas_size, canvas_size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    margin = canvas_size * 0.035
    box = (margin, margin, canvas_size - margin, canvas_size - margin)

    if round_icon:
        draw.ellipse(box, fill=BLUE)
    else:
        draw.rounded_rectangle(box, radius=canvas_size * 0.225, fill=BLUE)

    cx = canvas_size * 0.5
    cy = canvas_size * 0.43
    radius = canvas_size * 0.205
    tip_y = canvas_size * 0.79
    draw.ellipse((cx - radius, cy - radius, cx + radius, cy + radius), fill=WHITE)
    draw.polygon(
        [
            (cx - radius * 0.82, cy + radius * 0.46),
            (cx + radius * 0.82, cy + radius * 0.46),
            (cx, tip_y),
        ],
        fill=WHITE,
    )
    # Round the pin tip to avoid a hard polygon point.
    draw.ellipse(
        (cx - radius * 0.18, tip_y - radius * 0.18, cx + radius * 0.18, tip_y + radius * 0.18),
        fill=WHITE,
    )
    hole = canvas_size * 0.072
    draw.ellipse((cx - hole, cy - hole, cx + hole, cy + hole), fill=BLUE)
    return image.resize((size, size), Image.Resampling.LANCZOS)


def main() -> None:
    for density, size in DENSITIES.items():
        directory = RES / f"mipmap-{density}"
        directory.mkdir(parents=True, exist_ok=True)
        draw_icon(size, False).save(directory / "ic_launcher.png", optimize=True)
        draw_icon(size, True).save(directory / "ic_launcher_round.png", optimize=True)


if __name__ == "__main__":
    main()
