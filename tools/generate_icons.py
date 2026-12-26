#!/usr/bin/env python3
"""Generate every launcher, notification, splash, and in-app brand asset."""

from pathlib import Path

from PIL import Image, ImageDraw


ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app" / "src" / "main" / "res"
WEB_ASSETS = ROOT / "app" / "src" / "main" / "assets" / "map"
MASTER = ROOT / "branding" / "logo-master.png"
DENSITIES = {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}


def source_image() -> Image.Image:
    return Image.open(MASTER).convert("RGBA")


def shape_mask(size: int, round_icon: bool) -> Image.Image:
    scale = 4
    mask = Image.new("L", (size * scale, size * scale), 0)
    draw = ImageDraw.Draw(mask)
    margin = size * scale * 0.035
    box = (
        margin,
        margin,
        size * scale - margin,
        size * scale - margin,
    )
    if round_icon:
        draw.ellipse(box, fill=255)
    else:
        draw.rounded_rectangle(box, radius=size * scale * 0.225, fill=255)
    return mask.resize((size, size), Image.Resampling.LANCZOS)


def full_icon(size: int, round_icon: bool = False, masked: bool = True) -> Image.Image:
    image = source_image().resize((size, size), Image.Resampling.LANCZOS)
    if masked:
        image.putalpha(shape_mask(size, round_icon))
    return image


def white_silhouette(size: int, content_ratio: float) -> Image.Image:
    source = source_image()
    width, height = source.size
    pixels = source.load()
    mask = Image.new("L", source.size, 0)
    mask_pixels = mask.load()
    for y in range(height):
        for x in range(width):
            red, green, _blue, _alpha = pixels[x, y]
            edge = min(red, green)
            alpha = max(0, min(255, round((edge - 150) * 255 / 85)))
            mask_pixels[x, y] = alpha
    box = mask.getbbox()
    if box is None:
        raise RuntimeError(f"No white logo shape found in {MASTER}")
    cropped = mask.crop(box)
    max_side = max(1, round(size * content_ratio))
    scale = min(max_side / cropped.width, max_side / cropped.height)
    target_width = max(1, round(cropped.width * scale))
    target_height = max(1, round(cropped.height * scale))
    cropped = cropped.resize((target_width, target_height), Image.Resampling.LANCZOS)
    alpha = Image.new("L", (size, size), 0)
    alpha.paste(
        cropped,
        ((size - target_width) // 2, (size - target_height) // 2),
    )
    out = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    out.putalpha(alpha)
    return out


def main() -> None:
    for density, size in DENSITIES.items():
        directory = RES / f"mipmap-{density}"
        directory.mkdir(parents=True, exist_ok=True)
        full_icon(size, round_icon=False).save(directory / "ic_launcher.png", optimize=True)
        full_icon(size, round_icon=True).save(
            directory / "ic_launcher_round.png", optimize=True
        )

    drawable = RES / "drawable-nodpi"
    drawable.mkdir(parents=True, exist_ok=True)
    full_icon(432, masked=False).save(
        drawable / "ic_launcher_foreground.png", optimize=True
    )
    white_silhouette(432, 0.68).save(
        drawable / "ic_launcher_monochrome.png", optimize=True
    )
    white_silhouette(432, 0.62).save(
        drawable / "ic_splash_mark.png", optimize=True
    )
    full_icon(288, masked=True).save(
        drawable / "ic_launcher_brand.png", optimize=True
    )
    white_silhouette(96, 0.82).save(drawable / "ic_notification.png", optimize=True)

    WEB_ASSETS.mkdir(parents=True, exist_ok=True)
    full_icon(256, masked=False).save(WEB_ASSETS / "brand-mark.png", optimize=True)


if __name__ == "__main__":
    main()
