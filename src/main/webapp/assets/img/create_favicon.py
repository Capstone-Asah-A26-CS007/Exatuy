from pathlib import Path
from PIL import Image, ImageDraw

# Generate Exatuy PNG and ICO favicons in the flat brand palette.
IMG_DIR = Path(__file__).resolve().parent
BRAND_BLUE = (61, 126, 189, 255)
BRAND_ORANGE = (232, 163, 61, 255)
PAPER_WHITE = (255, 254, 249, 255)


def draw_mark(size: int, bg_color, fg_color, accent_color) -> Image.Image:
    # Draw rounded square icon with flat E monogram and accent checkmark.
    scale = size / 32.0
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    radius = max(2, int(round(7 * scale)))
    draw.rounded_rectangle([(0, 0), (size - 1, size - 1)], radius=radius, fill=bg_color)

    e_rects = [
        (8, 7, 21, 11),
        (8, 7, 12, 25),
        (12, 14, 19, 18),
        (12, 21, 21, 25),
    ]
    for x0, y0, x1, y1 in e_rects:
        draw.rectangle(
            [int(round(x0 * scale)), int(round(y0 * scale)), int(round(x1 * scale)), int(round(y1 * scale))],
            fill=fg_color,
        )

    check = [
        (int(round(17 * scale)), int(round(20 * scale))),
        (int(round(21 * scale)), int(round(24 * scale))),
        (int(round(27 * scale)), int(round(15 * scale))),
    ]
    draw.line(check, fill=accent_color, width=max(2, int(round(2.5 * scale))))
    return img


def main():
    icon_32 = draw_mark(32, BRAND_BLUE, PAPER_WHITE, BRAND_ORANGE)
    icon_32.save(IMG_DIR / "favicon-32x32.png")

    icon_16 = draw_mark(16, BRAND_BLUE, PAPER_WHITE, BRAND_ORANGE)
    icon_16.save(IMG_DIR / "favicon-16x16.png")

    apple_180 = draw_mark(180, BRAND_BLUE, PAPER_WHITE, BRAND_ORANGE)
    apple_180.save(IMG_DIR / "apple-touch-icon.png")

    icon_32.save(IMG_DIR / "favicon.ico", format="ICO", sizes=[(16, 16), (32, 32)])
    print("Generated brand-blue favicons successfully.")


if __name__ == "__main__":
    main()
