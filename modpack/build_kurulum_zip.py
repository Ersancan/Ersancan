#!/usr/bin/env python3
"""TLauncher gibi .mrpack desteklemeyen launcher'lar icin hazir "mods" klasoru zip'i.

Kullanim:
    python3 modpack/build_kurulum_zip.py dist/DusukPC-1.21.11.mrpack dist/dusukpc-1.1.0.jar dist/

Modlari .mrpack icindeki resmi Modrinth linklerinden indirir ve sha1 ile dogrular.
Lisansi yeniden dagitima izin vermeyen modlar (EXCLUDE) zip'e konmaz, KURULUM.txt'de linki verilir.
"""
import hashlib, json, os, sys, urllib.parse, urllib.request, zipfile

UA = {'User-Agent': 'dusukpc-zip-builder/1.0'}
EXCLUDE = ('entityculling',)
# Kararli surumu olmayan ama cok FPS kazandiran modlar: ayri "deneysel-mods" klasorune konur.
EXPERIMENTAL = ['renderscale']
LICENSES = {
    'fabric-api': 'Apache-2.0', 'sodium': 'PolyForm Shield 1.0.0', 'lithium': 'LGPL-3.0',
    'ferritecore': 'MIT', 'immediatelyfast': 'LGPL-3.0', 'dynamic-fps': 'MIT',
}


def get(url):
    return json.load(urllib.request.urlopen(urllib.request.Request(url, headers=UA)))


def experimental_jars(game, have_ids):
    """Deneysel modlar + pakette olmayan zorunlu bagimliliklari (en yeni surum)."""
    out, queue, seen = [], list(EXPERIMENTAL), set(have_ids)
    q = 'loaders=' + urllib.parse.quote('["fabric"]') + '&game_versions=' + urllib.parse.quote(json.dumps([game]))
    while queue:
        p = get(f'https://api.modrinth.com/v2/project/{queue.pop(0)}')
        if p['id'] in seen:
            continue
        seen.add(p['id'])
        vs = get(f'https://api.modrinth.com/v2/project/{p["id"]}/version?{q}')
        rel = [v for v in vs if v['version_type'] == 'release']
        v = (rel or vs)[0]
        f = next((x for x in v['files'] if x['primary']), v['files'][0])
        data = urllib.request.urlopen(urllib.request.Request(f['url'], headers=UA)).read()
        if hashlib.sha1(data).hexdigest() != f['hashes']['sha1']:
            sys.exit(f'HATA: hash uyusmadi: {f["filename"]}')
        out.append((f['filename'], data, f'{p["title"]} {v["version_number"]} ({v["version_type"]}, {p["license"]["id"]})'))
        queue += [d['project_id'] for d in v['dependencies'] if d['dependency_type'] == 'required' and d['project_id']]
    return out


def main():
    mrpack, mod_jar, out_dir = sys.argv[1], sys.argv[2], sys.argv[3]
    index = json.loads(zipfile.ZipFile(mrpack).read('modrinth.index.json'))
    game = index['dependencies']['minecraft']
    jars, excluded = [], []
    for f in index['files']:
        name = os.path.basename(f['path'])
        if name.lower().startswith(EXCLUDE):
            excluded.append(f['downloads'][0])
            continue
        data = urllib.request.urlopen(urllib.request.Request(f['downloads'][0], headers=UA)).read()
        if hashlib.sha1(data).hexdigest() != f['hashes']['sha1']:
            sys.exit(f'HATA: hash uyusmadi: {name}')
        jars.append((name, data))
    ids = [f['downloads'][0].split('/data/')[1].split('/')[0] for f in index['files']]
    exp = experimental_jars(game, ids)
    exp_list = '\n'.join(f'  {d}' for _, _, d in exp)
    lic = '\n'.join(f'  {n}: {l}' for n, l in LICENSES.items())
    extra = '\n'.join(f'  {u}' for u in excluded)
    text = f"""DusukPC Boost - Minecraft {game} (Fabric) kurulum
==================================================

1) TLauncher'da surum olarak "Fabric {game}" secili olmali.
2) Surum seciliyken sag alttaki klasor simgesine bas, oyun klasoru acilir.
   Icindeki "mods" klasorunu YEDEKLE: icindekileri baska bir yere tasi.
3) Bu zip'teki "mods" klasorunun icindekileri oyunun "mods" klasorune koy.
   Ayni moddan iki tane olursa oyun acilmaz. OptiFine KOYMA (Sodium ile cakisir).
4) Oyunu ac. Ekstrem ayarlar otomatik uygulanir. Oyun 1280x720 tam ekran acilir.
   Pencereye donmek icin F11.

Istege bagli: Entity Culling (lisansi yeniden dagitima izin vermiyor, resmi link):
{extra}

DENEYSEL (en cok FPS, ama kararli surum degil): "deneysel-mods" klasoru
  Once yukaridaki kurulumla oyunun acildigindan emin ol. Sonra bu klasordeki
  jar'lari da "mods" klasorune at. Dunya daha dusuk cozunurlukte cizilir,
  menuler net kalir. Olcegi config/dusukpc.properties icindeki
  cozunurluk_olcegi ile degistir (0.75 varsayilan, 0.5 = en cok FPS).
  Oyun acilmazsa SADECE bu jar'lari geri sil.
{exp_list}

Ayarlar: config/dusukpc.properties (ilk acilistan sonra olusur)
  seviye=ekstrem|dengeli
  tam_ekran_cozunurlugu=1280x720 | 1024x768 | 800x600 | kapali
  fps_siniri=120
  sprite_kirpma=false  -> bitki modellerini kirpmayi kapatir
  basit_ekinler=false  -> ekinler normal gorunur
  cimleri_gizle=false  -> cimler tekrar gorunur

Oyun Sodium yuzunden acilmazsa sadece sodium jar'ini sil.

Zip'teki modlarin lisanslari (her jar kendi lisans dosyasini icerir):
{lic}
  DusukPC Boost: MIT  https://github.com/Ersancan/Ersancan
"""
    out = os.path.join(out_dir, f'DusukPC-Kurulum-{game}.zip')
    with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED) as z:
        z.writestr('KURULUM.txt', text.replace('\n', '\r\n'))
        for name, data in jars:
            z.writestr('mods/' + name, data)
        z.write(mod_jar, 'mods/' + os.path.basename(mod_jar))
        for name, data, _ in exp:
            z.writestr('deneysel-mods/' + name, data)
    print(out, [n for n, _ in jars] + [os.path.basename(mod_jar)], [d for _, _, d in exp])


if __name__ == '__main__':
    main()
