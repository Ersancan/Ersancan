#!/usr/bin/env python3
"""DusukPC "sprite kirpma" paketi olusturucu (Minecraft 1.21.11).

Capraz (cross/tinted_cross) bitki modellerini ve ekin modellerini, dokunun gercekten dolu olan
bolgesine gore kirpar. Gorunum ayni kalir; ekran karti dokunun bos (seffaf) kismini cizmez.

Yatay kirpma merkeze gore simetriktir: bu sayede modelin on ve arka yuzu ayni bolgeyi gosterir,
UV yonu hesabina gerek kalmaz. Dikey kirpma serbesttir (v=0 her zaman ust kenar).

Kullanim: python3 tools/gen_sprite_pack.py <client-1.21.11.jar> packs/sprite
"""
import io, json, os, sys, zipfile
from PIL import Image

PARENTS = {'block/cross': ('cross', False, 0.0), 'block/tinted_cross': ('cross', True, 0.0),
           'block/crop': ('crop', False, -1.0)}
MIN_SAVING = 0.05  # bundan az kazanc varsa modele dokunma


def norm(ref):
    return ref.split(':', 1)[-1]


def alpha_bbox(img):
    """Tum animasyon karelerinin birlesimi; 16'lik birime cevrilmis (u0, v0, u1, v1)."""
    img = img.convert('RGBA')
    w, h = img.size
    frames = h // w if h > w and h % w == 0 else 1
    fh = h // frames
    box = None
    for f in range(frames):
        b = img.crop((0, f * fh, w, (f + 1) * fh)).getchannel('A').getbbox()
        if b:
            box = b if box is None else (min(box[0], b[0]), min(box[1], b[1]), max(box[2], b[2]), max(box[3], b[3]))
    if box is None:
        return None
    s = 16.0 / w
    return box[0] * s, box[1] * 16.0 / fh, box[2] * s, box[3] * 16.0 / fh


def element(axis, lo, hi, y0, y1, uv, tinted, tex):
    face = {'uv': uv, 'texture': '#' + tex}
    if tinted:
        face['tintindex'] = 0
    if axis == 'x':
        frm, to, faces = [lo, y0, 8], [hi, y1, 8], {'north': dict(face), 'south': dict(face)}
    else:
        frm, to, faces = [8, y0, lo], [8, y1, hi], {'west': dict(face), 'east': dict(face)}
    return {'from': frm, 'to': to,
            'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45, 'rescale': True},
            'shade': False, 'shade_direction_override': 'up', 'faces': faces}


def main():
    jar, out = sys.argv[1], sys.argv[2]
    z = zipfile.ZipFile(jar)
    pre = 'assets/minecraft/models/block/'
    out_dir = os.path.join(out, 'assets/minecraft/models/block')
    os.makedirs(out_dir, exist_ok=True)
    total_before = total_after = 0.0
    count = 0
    for name in sorted(z.namelist()):
        if not (name.startswith(pre) and name.endswith('.json')):
            continue
        model = json.loads(z.read(name))
        parent = norm(model.get('parent', ''))
        if parent not in PARENTS or 'elements' in model:
            continue
        key, tinted, ybase = PARENTS[parent]
        tex = model.get('textures', {}).get(key)
        if not tex or tex.startswith('#'):
            continue
        try:
            img = Image.open(io.BytesIO(z.read('assets/minecraft/textures/' + norm(tex) + '.png')))
        except KeyError:
            continue
        bb = alpha_bbox(img)
        if bb is None:
            continue
        u0, v0, u1, v1 = bb
        side = min(u0, 16.0 - u1)          # simetrik yatay kirpma
        frac = ((16 - 2 * side) * (v1 - v0)) / 256.0
        if 1 - frac < MIN_SAVING:
            continue
        s = 14.4 / 16.0                    # capraz duzlem 0.8..15.2
        lo, hi = round(0.8 + side * s, 4), round(15.2 - side * s, 4)
        ytop = 16.0 + ybase
        y0, y1 = round(ytop - v1, 4), round(ytop - v0, 4)
        uv = [round(side, 4), round(v0, 4), round(16 - side, 4), round(v1, 4)]
        textures = {'particle': model['textures'].get('particle', '#' + key), key: tex}
        new = {'ambientocclusion': False, 'textures': textures,
               'elements': [element('x', lo, hi, y0, y1, uv, tinted, key),
                            element('z', lo, hi, y0, y1, uv, tinted, key)]}
        with open(os.path.join(out_dir, os.path.basename(name)), 'w') as f:
            json.dump(new, f, indent=1)
        # ekinlerde vanilya 4 duzlem cizer; capraz 2 duzlem
        planes = 4 if key == 'crop' else 2
        total_before += planes
        total_after += 2 * frac
        count += 1
        print(f'{os.path.basename(name):34} dolu alan %{frac * 100:5.1f}')
    meta = {'pack': {'description': 'DusukPC: bitki ve ekin sprite\'lari doku sinirina kirpilir (gorunum ayni)',
                     'min_format': 75, 'max_format': 75}}
    with open(os.path.join(out, 'pack.mcmeta'), 'w') as f:
        json.dump(meta, f, indent=2)
    print(f'{count} model. Toplam cizilen sprite alani: %{total_after / total_before * 100:.0f} (vanilyaya gore)')


if __name__ == '__main__':
    main()
