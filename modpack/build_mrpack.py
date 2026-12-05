#!/usr/bin/env python3
"""DusukPC .mrpack (Modrinth modpack) olusturucu.

Kullanim:
    python3 modpack/build_mrpack.py 1.21.11 dusukpc-mod/build/libs/dusukpc-1.0.0.jar dist/

Sadece "release" (kararli) surumleri alir; alpha/beta modlari pakete koymaz.
Modlar Modrinth CDN'den indirilecek sekilde hash'leriyle yazilir, DusukPC jar'i overrides/mods icine konur.
"""
import json, os, sys, urllib.request, urllib.parse, zipfile

UA = {'User-Agent': 'dusukpc-mrpack-builder/1.0'}
MODS = ['fabric-api', 'sodium', 'lithium', 'ferrite-core', 'immediatelyfast', 'entityculling', 'dynamic-fps']
PACK_VERSION = '1.2.0'


def get(url):
    return json.load(urllib.request.urlopen(urllib.request.Request(url, headers=UA)))


def stable_version(project_id, game_version):
    q = ('loaders=' + urllib.parse.quote('["fabric"]') +
         '&game_versions=' + urllib.parse.quote(json.dumps([game_version])))
    for v in get(f'https://api.modrinth.com/v2/project/{project_id}/version?{q}'):
        if v['version_type'] == 'release':
            return v
    return None


def main():
    game_version, mod_jar, out_dir = sys.argv[1], sys.argv[2], sys.argv[3]
    files, seen, queue = [], set(), list(MODS)
    while queue:
        slug = queue.pop(0)
        project = get(f'https://api.modrinth.com/v2/project/{slug}')
        if project['id'] in seen:
            continue
        seen.add(project['id'])
        v = stable_version(project['id'], game_version)
        if v is None:
            sys.exit(f'HATA: {project["title"]} icin {game_version} kararli surumu yok')
        f = next((x for x in v['files'] if x['primary']), v['files'][0])
        files.append({
            'path': 'mods/' + f['filename'],
            'hashes': {'sha1': f['hashes']['sha1'], 'sha512': f['hashes']['sha512']},
            'env': {'client': 'required', 'server': 'unsupported'},
            'downloads': [f['url']],
            'fileSize': f['size'],
        })
        print(f'  {project["title"]:<22} {v["version_number"]}')
        queue += [d['project_id'] for d in v['dependencies'] if d['dependency_type'] == 'required' and d['project_id']]

    loader = next(l['version'] for l in get('https://meta.fabricmc.net/v2/versions/loader') if l['stable'])
    index = {
        'formatVersion': 1,
        'game': 'minecraft',
        'versionId': PACK_VERSION,
        'name': f'DusukPC {game_version}',
        'summary': 'Eski PC (GeForce 9500 GT sinifi) icin kararli performans modlari + DusukPC Boost',
        'files': files,
        'dependencies': {'minecraft': game_version, 'fabric-loader': loader},
    }
    os.makedirs(out_dir, exist_ok=True)
    out = os.path.join(out_dir, f'DusukPC-{game_version}.mrpack')
    with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED) as z:
        z.writestr('modrinth.index.json', json.dumps(index, indent=2))
        z.write(mod_jar, 'overrides/mods/' + os.path.basename(mod_jar))
    print(f'fabric-loader {loader} -> {out}')


if __name__ == '__main__':
    main()
