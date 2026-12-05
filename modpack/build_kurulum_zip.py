#!/usr/bin/env python3
"""TLauncher gibi .mrpack desteklemeyen launcher'lar icin hazir "mods" klasoru zip'i.

Kullanim:
    python3 modpack/build_kurulum_zip.py dist/DusukPC-1.21.11.mrpack dist/dusukpc-1.1.0.jar dist/

Modlari .mrpack icindeki resmi Modrinth linklerinden indirir ve sha1 ile dogrular.
Lisansi yeniden dagitima izin vermeyen modlar (EXCLUDE) zip'e konmaz, KURULUM.txt'de linki verilir.
"""
import hashlib, json, os, sys, urllib.request, zipfile

UA = {'User-Agent': 'dusukpc-zip-builder/1.0'}
EXCLUDE = ('entityculling',)
LICENSES = {
    'fabric-api': 'Apache-2.0', 'sodium': 'PolyForm Shield 1.0.0', 'lithium': 'LGPL-3.0',
    'ferritecore': 'MIT', 'immediatelyfast': 'LGPL-3.0', 'dynamic-fps': 'MIT',
}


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
    lic = '\n'.join(f'  {n}: {l}' for n, l in LICENSES.items())
    extra = '\n'.join(f'  {u}' for u in excluded)
    text = f"""DusukPC Boost - Minecraft {game} (Fabric) kurulum
==================================================

1) TLauncher'da surum olarak "Fabric {game}" secili olmali.
2) Surum seciliyken sag alttaki klasor simgesine bas, oyun klasoru acilir.
   Icindeki "mods" klasorunu YEDEKLE: icindekileri baska bir yere tasi.
3) Bu zip'teki "mods" klasorunun icindekileri oyunun "mods" klasorune koy.
   Ayni moddan iki tane olursa oyun acilmaz. OptiFine KOYMA (Sodium ile cakisir).
4) Oyunu ac. Hafif ayarlar otomatik uygulanir. Oyun 1280x720 tam ekran acilir.
   Pencereye donmek icin F11.

Istege bagli: Entity Culling (lisansi yeniden dagitima izin vermiyor, resmi link):
{extra}

Ayarlar: config/dusukpc.properties
  basit_ekinler=false  -> ekinler normal gorunur
  cimleri_gizle=true   -> cimler gizlenir (en yuksek FPS)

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
    print(out, [n for n, _ in jars] + [os.path.basename(mod_jar)])


if __name__ == '__main__':
    main()
