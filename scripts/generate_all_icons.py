import os
import math
from PIL import Image, ImageDraw, ImageFilter, ImageFont

def draw_foodgo_art(W, H, is_foreground_only=False, is_round=False):
    cx = W / 2
    cy = H / 2
    
    canvas = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    
    if not is_foreground_only:
        # 1. Background Gradient
        bg = Image.new('RGBA', (W, H))
        bg_draw = ImageDraw.Draw(bg)
        
        # High quality vertical & diagonal gradient
        for y in range(H):
            t = y / H
            # Blend from vibrant orange-red (#FF5722) to Zomato red (#E23744) to deep crimson (#B71C1C)
            if t < 0.5:
                sub_t = t / 0.5
                r = int(255 * (1 - sub_t) + 226 * sub_t)
                g = int(87 * (1 - sub_t) + 55 * sub_t)
                b = int(34 * (1 - sub_t) + 68 * sub_t)
            else:
                sub_t = (t - 0.5) / 0.5
                r = int(226 * (1 - sub_t) + 183 * sub_t)
                g = int(55 * (1 - sub_t) + 28 * sub_t)
                b = int(68 * (1 - sub_t) + 28 * sub_t)
            bg_draw.line([(0, y), (W, y)], fill=(r, g, b, 255))
            
        # Top-left radial highlight
        hl = Image.new('RGBA', (W, H), (0, 0, 0, 0))
        hl_draw = ImageDraw.Draw(hl)
        max_rad = int(W * 0.75)
        for rad in range(max_rad, 0, -10):
            alpha = int(40 * (1 - rad / max_rad))
            hl_draw.ellipse([cx - rad * 0.8 - rad, cy - rad * 0.8 - rad,
                             cx - rad * 0.8 + rad, cy - rad * 0.8 + rad],
                            fill=(255, 230, 150, alpha))
        bg = Image.alpha_composite(bg, hl)
        
        # Mask
        mask = Image.new('L', (W, H), 0)
        mask_draw = ImageDraw.Draw(mask)
        pad = int(W * 0.04) if not is_round else int(W * 0.03)
        if is_round:
            mask_draw.ellipse([pad, pad, W - pad, H - pad], fill=255)
        else:
            radius = int(W * 0.22)
            mask_draw.rounded_rectangle([pad, pad, W - pad, H - pad], radius=radius, fill=255)
            
        canvas.paste(bg, (0, 0), mask)
        draw = ImageDraw.Draw(canvas)
        
        # Inner border rim light
        rim_color = (255, 255, 255, 55)
        rim_w = max(2, int(W * 0.012))
        if is_round:
            draw.ellipse([pad + 3, pad + 3, W - pad - 3, H - pad - 3], outline=rim_color, width=rim_w)
        else:
            draw.rounded_rectangle([pad + 3, pad + 3, W - pad - 3, H - pad - 3], radius=int(W * 0.21), outline=rim_color, width=rim_w)
    else:
        draw = ImageDraw.Draw(canvas)
        
    # ARTWORK LAYERS
    # If foreground only for adaptive icon, adjust center and scale so it sits in center safe zone (66%)
    scale_factor = 0.68 if is_foreground_only else 1.0
    art_cx = cx
    art_cy = cy if not is_foreground_only else cy - H * 0.02
    
    # 2. Steam swirls
    steam_color = (255, 235, 170, 230)
    steam_w = max(2, int(W * 0.018 * scale_factor))
    
    def draw_steam(sx, sy, height, wave_w):
        pts = []
        steps = 40
        for i in range(steps + 1):
            t = i / steps
            y = sy - t * height
            x = sx + math.sin(t * math.pi * 2.5) * wave_w
            pts.append((x, y))
        draw.line(pts, fill=steam_color, width=steam_w, joint='curve')
        draw.ellipse([pts[-1][0]-steam_w/2, pts[-1][1]-steam_w/2, pts[-1][0]+steam_w/2, pts[-1][1]+steam_w/2], fill=steam_color)

    steam_base_y = art_cy - (H * 0.17 * scale_factor)
    draw_steam(art_cx - W * 0.10 * scale_factor, steam_base_y, H * 0.13 * scale_factor, W * 0.022 * scale_factor)
    draw_steam(art_cx, steam_base_y - H * 0.03 * scale_factor, H * 0.16 * scale_factor, W * 0.026 * scale_factor)
    draw_steam(art_cx + W * 0.10 * scale_factor, steam_base_y, H * 0.13 * scale_factor, W * 0.022 * scale_factor)

    # 3. Soft Shadow Under Platter
    shadow = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    sh_draw = ImageDraw.Draw(shadow)
    sh_w = W * 0.35 * scale_factor
    sh_h = H * 0.08 * scale_factor
    sh_y = art_cy + H * 0.13 * scale_factor
    sh_draw.ellipse([art_cx - sh_w, sh_y, art_cx + sh_w, sh_y + sh_h], fill=(0, 0, 0, 80))
    shadow = shadow.filter(ImageFilter.GaussianBlur(max(2, int(W * 0.02 * scale_factor))))
    canvas = Image.alpha_composite(canvas, shadow)
    draw = ImageDraw.Draw(canvas)

    # 4. Cloche Dome
    dome_w = W * 0.28 * scale_factor
    dome_h = H * 0.28 * scale_factor
    dome_base_y = art_cy + H * 0.08 * scale_factor
    
    dome_pts = []
    steps = 60
    for i in range(steps + 1):
        ang = math.pi + (i / steps) * math.pi
        px = art_cx + dome_w * math.cos(ang)
        py = dome_base_y + dome_h * math.sin(ang)
        dome_pts.append((px, py))
    dome_pts.append((art_cx + dome_w, dome_base_y))
    dome_pts.append((art_cx - dome_w, dome_base_y))
    
    draw.polygon(dome_pts, fill=(255, 255, 255, 255))
    
    # Dome 3D specular highlight arc on top left
    hl_pts = []
    for i in range(25):
        ang = math.pi * 1.15 + (i / 24) * (math.pi * 0.35)
        px = art_cx + (dome_w * 0.88) * math.cos(ang)
        py = dome_base_y + (dome_h * 0.90) * math.sin(ang)
        hl_pts.append((px, py))
    draw.line(hl_pts, fill=(255, 255, 255, 190), width=max(2, int(W * 0.02 * scale_factor)), joint='curve')

    # 5. Cloche Handle (finial)
    handle_y = dome_base_y - dome_h
    finial_rad = W * 0.045 * scale_factor
    draw.rounded_rectangle([art_cx - W * 0.025 * scale_factor, handle_y - H * 0.02 * scale_factor, 
                            art_cx + W * 0.025 * scale_factor, handle_y + H * 0.02 * scale_factor], 
                           radius=int(W * 0.01 * scale_factor), fill=(255, 179, 0, 255))
    draw.ellipse([art_cx - finial_rad, handle_y - finial_rad * 1.3, 
                  art_cx + finial_rad, handle_y + finial_rad * 0.7], 
                 fill=(255, 213, 79, 255), outline=(255, 179, 0, 255), width=max(1, int(W * 0.007 * scale_factor)))
    draw.ellipse([art_cx - finial_rad * 0.5, handle_y - finial_rad * 1.0, 
                  art_cx - finial_rad * 0.1, handle_y - finial_rad * 0.5], 
                 fill=(255, 255, 255, 240))

    # 6. Upper platter rim
    rim_w = W * 0.31 * scale_factor
    rim_h = H * 0.04 * scale_factor
    rim_y = dome_base_y - H * 0.01 * scale_factor
    draw.rounded_rectangle([art_cx - rim_w, rim_y, art_cx + rim_w, rim_y + rim_h], 
                           radius=int(rim_h / 2), fill=(245, 245, 245, 255))
    
    # 7. Lower gold platter tray
    tray_w = W * 0.35 * scale_factor
    tray_h = H * 0.035 * scale_factor
    tray_y = rim_y + rim_h - H * 0.005 * scale_factor
    draw.rounded_rectangle([art_cx - tray_w, tray_y, art_cx + tray_w, tray_y + tray_h], 
                           radius=int(tray_h / 2), fill=(255, 193, 7, 255), outline=(255, 160, 0, 255), 
                           width=max(1, int(W * 0.006 * scale_factor)))
    draw.line([(art_cx - tray_w * 0.85, tray_y + tray_h * 0.3), (art_cx + tray_w * 0.85, tray_y + tray_h * 0.3)], 
              fill=(255, 236, 179, 230), width=max(1, int(W * 0.006 * scale_factor)))

    # 8. Crossed Fork & Spoon Emblem on Cloche Dome
    crimson = (226, 55, 68, 255)
    emblem_cy = dome_base_y - dome_h * 0.42
    
    # Fork handle
    fh_start = (art_cx - W * 0.08 * scale_factor, emblem_cy + H * 0.07 * scale_factor)
    fh_end = (art_cx + W * 0.065 * scale_factor, emblem_cy - H * 0.07 * scale_factor)
    draw.line([fh_start, fh_end], fill=crimson, width=max(2, int(W * 0.016 * scale_factor)))
    
    # Fork tines
    fx, fy = fh_end
    for offset in [-0.018, -0.006, 0.006, 0.018]:
        px1 = fx + offset * W * scale_factor
        py1 = fy
        px2 = px1 + offset * W * 0.3 * scale_factor
        py2 = py1 - H * 0.035 * scale_factor
        draw.line([(px1, py1), (px2, py2)], fill=crimson, width=max(1, int(W * 0.006 * scale_factor)))
        
    # Spoon handle
    sh_start = (art_cx + W * 0.08 * scale_factor, emblem_cy + H * 0.07 * scale_factor)
    sh_end = (art_cx - W * 0.065 * scale_factor, emblem_cy - H * 0.07 * scale_factor)
    draw.line([sh_start, sh_end], fill=crimson, width=max(2, int(W * 0.016 * scale_factor)))
    
    # Spoon bowl
    sp_rad_x = W * 0.032 * scale_factor
    sp_rad_y = H * 0.042 * scale_factor
    draw.ellipse([sh_end[0] - sp_rad_x, sh_end[1] - sp_rad_y, 
                  sh_end[0] + sp_rad_x, sh_end[1] + sp_rad_y], fill=crimson)

    # Golden star/circle at intersection
    draw.ellipse([art_cx - W * 0.018 * scale_factor, emblem_cy - H * 0.018 * scale_factor,
                  art_cx + W * 0.018 * scale_factor, emblem_cy + H * 0.018 * scale_factor], 
                 fill=(255, 193, 7, 255), outline=(255, 160, 0, 255), width=max(1, int(W * 0.004 * scale_factor)))

    # 9. Brand Name "FoodGo" (for full icons, not adaptive foreground)
    if not is_foreground_only:
        try:
            font = ImageFont.truetype('arialbd.ttf', int(W * 0.095))
        except:
            font = ImageFont.load_default()
            
        text = 'FoodGo'
        bbox = draw.textbbox((0, 0), text, font=font)
        tw = bbox[2] - bbox[0]
        th = bbox[3] - bbox[1]
        tx = art_cx - tw / 2
        ty = tray_y + tray_h + H * 0.03
        
        # Shadow
        draw.text((tx, ty + int(H * 0.007)), text, fill=(0, 0, 0, 110), font=font)
        # Main text
        draw.text((tx, ty), text, fill=(255, 255, 255, 255), font=font)
        
    return canvas

def generate_all():
    print("Generating FoodGo icon assets...")
    
    # High-resolution master canvases
    master_size = 2048
    master_squircle = draw_foodgo_art(master_size, master_size, is_foreground_only=False, is_round=False)
    master_round = draw_foodgo_art(master_size, master_size, is_foreground_only=False, is_round=True)
    master_foreground = draw_foodgo_art(master_size, master_size, is_foreground_only=True, is_round=False)
    
    # 1. Android Mipmap densities
    densities = {
        'mipmap-mdpi': 48,
        'mipmap-hdpi': 72,
        'mipmap-xhdpi': 96,
        'mipmap-xxhdpi': 144,
        'mipmap-xxxhdpi': 192
    }
    
    base_res = os.path.join('app', 'src', 'main', 'res')
    for folder, size in densities.items():
        folder_path = os.path.join(base_res, folder)
        os.makedirs(folder_path, exist_ok=True)
        
        # ic_launcher.png
        icon_img = master_squircle.resize((size, size), Image.Resampling.LANCZOS)
        icon_img.save(os.path.join(folder_path, 'ic_launcher.png'), 'PNG')
        
        # ic_launcher_round.png
        round_img = master_round.resize((size, size), Image.Resampling.LANCZOS)
        round_img.save(os.path.join(folder_path, 'ic_launcher_round.png'), 'PNG')
        print(f"Generated {folder} ({size}x{size})")

    # 2. High-res app_icon for in-app and web docs
    hi_res = master_squircle.resize((512, 512), Image.Resampling.LANCZOS)
    hi_res.save(os.path.join(base_res, 'drawable-nodpi', 'app_icon.png'), 'PNG')
    
    docs_path = 'docs'
    os.makedirs(docs_path, exist_ok=True)
    hi_res.save(os.path.join(docs_path, 'icon-512.png'), 'PNG')
    
    # Favicon PNG
    fav_png = master_squircle.resize((64, 64), Image.Resampling.LANCZOS)
    fav_png.save(os.path.join(docs_path, 'favicon.png'), 'PNG')
    
    # 3. Adaptive Icon Foreground PNG (as fallback/direct reference)
    fg_512 = master_foreground.resize((512, 512), Image.Resampling.LANCZOS)
    fg_512.save(os.path.join(base_res, 'drawable-nodpi', 'ic_launcher_foreground.png'), 'PNG')
    
    print("All raster assets generated successfully!")

if __name__ == '__main__':
    generate_all()
