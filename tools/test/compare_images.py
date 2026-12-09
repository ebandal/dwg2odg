import json, math, os, sys
from PIL import Image
import numpy as np

def load(path):
    return Image.open(path).convert('RGB')

def trim_border(arr, px=2):
    h,w = arr.shape[:2]
    px = max(0, min(px, h//10, w//10))
    if px == 0: return arr
    return arr[px:h-px, px:w-px].copy()

def detect_bg(arr):
    h,w = arr.shape[:2]
    inner = arr[2:max(3,h-2), 2:max(3,w-2)]
    small = inner[::max(1,inner.shape[0]//50), ::max(1,inner.shape[1]//50)].reshape(-1,3)
    q = (small // 10) * 10
    uniq, counts = np.unique(q, axis=0, return_counts=True)
    return uniq[counts.argmax()].astype(np.int16)

def ink_strength_map(arr, bg):
    crop_resized = arr.astype(np.float32)
    lum = 0.299*crop_resized[:,:,0] + 0.587*crop_resized[:,:,1] + 0.114*crop_resized[:,:,2]
    bg16 = bg.astype(np.float32)
    bg_lum = float(0.299*bg16[0] + 0.587*bg16[1] + 0.114*bg16[2])
    if bg_lum < 128:
        st = np.clip((lum - bg_lum) / max(1.0, 255.0-bg_lum), 0, 1)
    else:
        st = np.clip((bg_lum - lum) / max(1.0, bg_lum), 0, 1)
    return np.where(st > 0.08, st, 0.0)

def bbox_from_strength(strength, pad_ratio=0.02):
    h,w = strength.shape
    m = strength > 0
    margin_px = max(5, int(min(h,w) * 0.015))
    m2 = m.copy()
    m2[:margin_px,:] = False; m2[h-margin_px:,:] = False
    m2[:,:margin_px] = False; m2[:,w-margin_px:] = False
    ys, xs = np.where(m2)
    if len(xs) == 0:
        ys, xs = np.where(m)
    if len(xs) == 0:
        return 0,0,w,h
    pad = int(max(h,w) * pad_ratio)
    x0 = max(0, int(xs.min()) - pad); x1 = min(w, int(xs.max()) + pad + 1)
    y0 = max(0, int(ys.min()) - pad); y1 = min(h, int(ys.max()) + pad + 1)
    if (x1-x0)*(y1-y0) > 0.92*w*h and len(xs) > 100:
        x0 = max(0, int(np.percentile(xs, 0.5)) - pad); x1 = min(w, int(np.percentile(xs, 99.5)) + pad + 1)
        y0 = max(0, int(np.percentile(ys, 0.5)) - pad); y1 = min(h, int(np.percentile(ys, 99.5)) + pad + 1)
    return x0,y0,x1-x0,y1-y0

def normalize(arr, bg, target_w=1200):
    strength = ink_strength_map(arr, bg)
    x,y,w,h = bbox_from_strength(strength)
    crop = arr[y:y+h, x:x+w]
    target_h = max(200, int(target_w * (h / max(1,w))))
    img = Image.fromarray(crop).resize((target_w,target_h), Image.LANCZOS)
    crop_resized = np.array(img).astype(np.float32)
    lum = 0.299*crop_resized[:,:,0] + 0.587*crop_resized[:,:,1] + 0.114*crop_resized[:,:,2]
    bg16 = bg.astype(np.float32)
    bg_lum = float(0.299*bg16[0] + 0.587*bg16[1] + 0.114*bg16[2])
    if bg_lum < 128:
        st = np.clip((lum - bg_lum) / max(1.0, 255.0-bg_lum), 0, 1)
    else:
        st = np.clip((bg_lum - lum) / max(1.0, bg_lum), 0, 1)
    st = np.where(st > 0.08, st, 0.0)
    gray = (255 - (st * 255)).astype(np.uint8)
    out = np.ones((target_h,target_w,3), dtype=np.uint8) * 255
    out[:,:,0] = gray; out[:,:,1] = gray; out[:,:,2] = gray
    out[st <= 0] = [255,255,255]
    return out

def dilate(mask, radius=2):
    if radius <= 0: return mask
    h,w = mask.shape
    out = mask.copy()
    for dy in range(-radius, radius+1):
        for dx in range(-radius, radius+1):
            if dy==0 and dx==0: continue
            y0 = max(0, dy); y1 = h + min(0, dy)
            x0 = max(0, dx); x1 = w + min(0, dx)
            sy0 = max(0, -dy); sy1 = sy0 + (y1-y0)
            sx0 = max(0, -dx); sx1 = sx0 + (x1-x0)
            out[y0:y1, x0:x1] = out[y0:y1, x0:x1] | mask[sy0:sy1, sx0:sx1]
    return out

def compute(ref_path, lo_path, diff_path, ref_norm_path, lo_norm_path):
    ref = trim_border(np.array(load(ref_path)), 2)
    lo = trim_border(np.array(load(lo_path)), 2)
    ref_bg = detect_bg(ref)
    lo_bg = detect_bg(lo)
    ref_n = normalize(ref, ref_bg)
    lo_n = normalize(lo, lo_bg)
    h = max(ref_n.shape[0], lo_n.shape[0])
    w = max(ref_n.shape[1], lo_n.shape[1])
    ref_i = np.array(Image.fromarray(ref_n).resize((w,h), Image.LANCZOS))
    lo_i = np.array(Image.fromarray(lo_n).resize((w,h), Image.LANCZOS))

    diff = ref_i.astype(np.float32) - lo_i.astype(np.float32)
    mse = float((diff**2).mean())
    rmse = math.sqrt(mse)
    psnr = 99.0 if mse <= 1e-6 else 20*math.log10(255.0/rmse)
    absdiff = np.abs(diff).sum(axis=2)
    diff_mask = absdiff > 60
    diff_ratio = float(diff_mask.mean())

    ink_ref = (ref_i[:,:,0] < 245)
    ink_lo  = (lo_i[:,:,0] < 245)
    ink_ref_d = dilate(ink_ref, 2)
    ink_lo_d = dilate(ink_lo, 2)
    ink_both = ink_ref & ink_lo
    miss = ink_ref & (~ink_lo_d)
    extra = (~ink_ref_d) & ink_lo
    ink_ref_n = int(ink_ref.sum()); ink_lo_n = int(ink_lo.sum())
    overlap_ref = int((ink_ref & ink_lo_d).sum())
    overlap_lo = int((ink_lo & ink_ref_d).sum())
    precision = overlap_lo / ink_lo_n if ink_lo_n else 0.0
    recall = overlap_ref / ink_ref_n if ink_ref_n else 0.0
    f1 = 2*precision*recall/(precision+recall) if (precision+recall) else 0.0

    vis2 = np.ones((h,w,3), dtype=np.uint8)*255
    vis2[ink_both] = [40,160,40]
    vis2[miss] = [40,80,220]
    vis2[extra] = [220,40,40]
    tol_only = (ink_ref | ink_lo) & (~ink_both) & (~miss) & (~extra)
    vis2[tol_only] = [180,180,40]

    Image.fromarray(ref_i).save(ref_norm_path)
    Image.fromarray(lo_i).save(lo_norm_path)
    Image.fromarray(vis2).save(diff_path)

    return {
        'width':w,'height':h,'mse':round(mse,3),'rmse':round(rmse,3),'psnr':round(psnr,3),
        'diffRatio':round(diff_ratio,6),
        'inkRefPixels':ink_ref_n,'inkLoPixels':ink_lo_n,'inkOverlapPixels':int(ink_both.sum()),
        'inkPrecision':round(precision,6),'inkRecall':round(recall,6),'inkF1':round(f1,6),
        'tolerancePx':2,'missPixels':int(miss.sum()),'extraPixels':int(extra.sum()),
        'verdict': ('PASS' if f1 >= 0.90 and diff_ratio <= 0.10 else ('WARN' if f1 >= 0.75 else 'FAIL'))
    }

if __name__ == '__main__':
    ref, lo, diff, refn, lon, out = sys.argv[1:7]
    m = compute(ref,lo,diff,refn,lon)
    with open(out,'w',encoding='utf-8') as f: json.dump(m,f,ensure_ascii=False,indent=2)
    print(json.dumps(m, ensure_ascii=False))
