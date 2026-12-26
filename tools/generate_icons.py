#!/usr/bin/env python3
"""Generate every launcher, notification, splash, and in-app brand asset."""

from pathlib import Path
from functools import lru_cache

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
SPLASH_DENSITIES = {
    "mdpi": 72,
    "hdpi": 108,
    "xhdpi": 144,
    "xxhdpi": 216,
    "xxxhdpi": 288,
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


def gradient_background(size: int) -> Image.Image:
    source = source_image()
    width, height = source.size
    top_left = source.getpixel((4, 4))[:3]
    top_right = source.getpixel((width - 5, 4))[:3]
    bottom_left = source.getpixel((4, height - 5))[:3]
    bottom_right = source.getpixel((width - 5, height - 5))[:3]
    out = Image.new("RGBA", (size, size), (0, 0, 0, 255))
    pixels = out.load()
    for y in range(size):
        v = y / max(1, size - 1)
        left = tuple(
            round(top_left[channel] + (bottom_left[channel] - top_left[channel]) * v)
            for channel in range(3)
        )
        right = tuple(
            round(top_right[channel] + (bottom_right[channel] - top_right[channel]) * v)
            for channel in range(3)
        )
        for x in range(size):
            u = x / max(1, size - 1)
            pixels[x, y] = (
                round(left[0] + (right[0] - left[0]) * u),
                round(left[1] + (right[1] - left[1]) * u),
                round(left[2] + (right[2] - left[2]) * u),
                255,
            )
    return out


@lru_cache(maxsize=None)
def silhouette_mask(size: int, content_ratio: float) -> Image.Image:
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
    return alpha


def white_silhouette(size: int, content_ratio: float) -> Image.Image:
    alpha = silhouette_mask(size, content_ratio)
    out = Image.new("RGBA", (size, size), (255, 255, 255, 0))
    out.putalpha(alpha)
    return out


def gradient_icon(size: int, content_ratio: float, shape: str) -> Image.Image:
    out = gradient_background(size)
    out.alpha_composite(white_silhouette(size, content_ratio))
    if shape == "round":
        out.putalpha(shape_mask(size, True))
    elif shape == "rounded":
        out.putalpha(shape_mask(size, False))
    return out


def gradient_silhouette(
    size: int,
    content_ratio: float,
    start: tuple[int, int, int],
    end: tuple[int, int, int],
) -> Image.Image:
    alpha = silhouette_mask(size, content_ratio)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    pixels = out.load()
    for y in range(size):
        for x in range(size):
            # Diagonal light direction keeps the mark lively without adding a badge.
            progress = (x + y) / max(1, 2 * (size - 1))
            eased = progress * progress * (3 - 2 * progress)
            red = round(start[0] + (end[0] - start[0]) * eased)
            green = round(start[1] + (end[1] - start[1]) * eased)
            blue = round(start[2] + (end[2] - start[2]) * eased)
            pixels[x, y] = (red, green, blue, alpha.getpixel((x, y)))
    return out


def main() -> None:
    for density, size in DENSITIES.items():
        directory = RES / f"mipmap-{density}"
        directory.mkdir(parents=True, exist_ok=True)
        gradient_icon(size, 0.54, "rounded").save(
            directory / "ic_launcher.png", optimize=True
        )
        gradient_icon(size, 0.60, "round").save(
            directory / "ic_launcher_round.png", optimize=True
        )

    drawable = RES / "drawable-nodpi"
    drawable.mkdir(parents=True, exist_ok=True)
    gradient_background(432).save(
        drawable / "ic_launcher_background.png", optimize=True
    )
    white_silhouette(432, 0.46).save(
        drawable / "ic_launcher_foreground.png", optimize=True
    )
    white_silhouette(432, 0.46).save(
        drawable / "ic_launcher_monochrome.png", optimize=True
    )
    gradient_icon(288, 0.54, "rounded").save(
        drawable / "ic_launcher_brand.png", optimize=True
    )
    white_silhouette(96, 0.82).save(drawable / "ic_notification.png", optimize=True)

    for density, size in SPLASH_DENSITIES.items():
        light_dir = RES / f"drawable-{density}"
        night_dir = RES / f"drawable-night-{density}"
        light_dir.mkdir(parents=True, exist_ok=True)
        night_dir.mkdir(parents=True, exist_ok=True)
        gradient_silhouette(
            size,
            0.92,
            (0, 76, 214),
            (0, 174, 255),
        ).save(light_dir / "ic_splash_mark.png", optimize=True)
        gradient_silhouette(
            size,
            0.92,
            (104, 191, 255),
            (10, 132, 255),
        ).save(night_dir / "ic_splash_mark.png", optimize=True)

    WEB_ASSETS.mkdir(parents=True, exist_ok=True)
    gradient_icon(256, 0.54, "none").save(
        WEB_ASSETS / "brand-mark.png", optimize=True
    )


if __name__ == "__main__":
    main()
