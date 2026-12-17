from PIL import Image, ImageDraw, ImageFont
import math, os

size = 512
img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
d = ImageDraw.Draw(img)

# Rounded dark background
def rounded_rect(draw, box, radius, fill):
    draw.rounded_rectangle(box, radius=radius, fill=fill)

rounded_rect(d, (0, 0, size, size), 96, (14, 24, 44, 255))
# subtle inner panel
rounded_rect(d, (28, 28, size-28, size-28), 72, (19, 34, 58, 255))

# circuit lines (cyan) around the edges
cyan = (76, 226, 232, 255)
dim = (38, 112, 132, 255)
for i in range(8):
    x = 72 + i * 48
    d.line([(x, 58), (x, 88)], fill=dim, width=4)
    d.ellipse((x-6, 84, x+6, 96), fill=cyan)
    d.line([(x, size-58), (x, size-88)], fill=dim, width=4)
    d.ellipse((x-6, size-96, x+6, size-84), fill=cyan)
for i in range(8):
    y = 72 + i * 48
    d.line([(58, y), (88, y)], fill=dim, width=4)
    d.ellipse((84, y-6, 96, y+6), fill=cyan)
    d.line([(size-58, y), (size-88, y)], fill=dim, width=4)
    d.ellipse((size-96, y-6, size-84, y+6), fill=cyan)

# isometric box (package) in warm amber
top = [(256, 132), (392, 196), (256, 262), (120, 196)]
left = [(120, 196), (256, 262), (256, 406), (120, 336)]
right = [(392, 196), (256, 262), (256, 406), (392, 336)]
d.polygon(top, fill=(243, 196, 114, 255))
d.polygon(left, fill=(201, 142, 66, 255))
d.polygon(right, fill=(176, 112, 49, 255))
# top tape
d.line([(188, 164), (324, 228)], fill=(255, 236, 185, 255), width=14)
# edges
d.line([(256, 132), (392, 196)], fill=(255, 225, 166, 255), width=4)
d.line([(256, 132), (120, 196)], fill=(255, 225, 166, 255), width=4)
d.line([(120, 196), (120, 336)], fill=(118, 74, 31, 255), width=4)
d.line([(256, 262), (256, 406)], fill=(118, 74, 31, 255), width=4)
d.line([(392, 196), (392, 336)], fill=(118, 74, 31, 255), width=4)
d.line([(120, 336), (256, 406)], fill=(255, 217, 147, 255), width=4)
d.line([(392, 336), (256, 406)], fill=(255, 217, 147, 255), width=4)

# QIO network badge on right face: cyan ring + nodes
cx, cy = 332, 315
d.ellipse((cx-44, cy-44, cx+44, cy+44), outline=cyan, width=9)
d.ellipse((cx-13, cy-13, cx+13, cy+13), fill=cyan)
for ang in (0, 90, 180, 270):
    px = cx + 56 * math.cos(math.radians(ang + 45))
    py = cy + 56 * math.sin(math.radians(ang + 45))
    d.line([(cx, cy), (px, py)], fill=cyan, width=4)
    d.ellipse((px-7, py-7, px+7, py+7), fill=(180, 250, 252, 255))

# QIO text on left face
try:
    font = ImageFont.truetype(r'C:\Windows\Fonts\segoeuib.ttf', 54)
    small = ImageFont.truetype(r'C:\Windows\Fonts\segoeuib.ttf', 30)
except Exception:
    font = ImageFont.load_default()
    small = ImageFont.load_default()
text = 'QIO'
bbox = d.textbbox((0, 0), text, font=font)
tw, th = bbox[2]-bbox[0], bbox[3]-bbox[1]
d.text((190 - tw//2, 292 - th//2), text, font=font, fill=(255, 243, 214, 255))

# small sparkles
for (x, y, r) in [(108, 116, 5), (424, 126, 4), (432, 420, 5), (86, 404, 4)]:
    d.ellipse((x-r, y-r, x+r, y+r), fill=(255, 246, 208, 255))

out = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'icon.png')
img.save(out)
print('wrote', out, os.path.getsize(out))
