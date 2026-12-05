# DusukPC Boost (Minecraft 1.21.11, Fabric)

Eski PC için hazırlandı: Intel i5-3330 + GeForce 9500 GT (2008), OpenGL 3.3.

## İndir (doğrudan link, giriş gerekmez)

| Dosya | Ne işe yarar |
|---|---|
| [**DusukPC-Kurulum-1.21.11.zip**](https://github.com/Ersancan/Ersancan/raw/ccr-abaa1736-7zlb8o/dist/DusukPC-Kurulum-1.21.11.zip) | Her launcher için. İçindeki `mods` klasörünün içeriğini oyunun `mods` klasörüne at. Adımlar zip içindeki `KURULUM.txt` dosyasında. |
| [DusukPC-1.21.11.mrpack](https://github.com/Ersancan/Ersancan/raw/ccr-abaa1736-7zlb8o/dist/DusukPC-1.21.11.mrpack) | Prism Launcher / Modrinth App için tek tıkla kurulum. Modları Modrinth'ten kendisi indirir. |
| [dusukpc-1.1.0.jar](https://github.com/Ersancan/Ersancan/raw/ccr-abaa1736-7zlb8o/dist/dusukpc-1.1.0.jar) | Sadece benim modum. |

Entity Culling'in lisansı yeniden dağıtıma izin vermediği için kurulum zip'inde yok; `KURULUM.txt` içinde resmi Modrinth linki var (isteğe bağlı). .mrpack içinde Modrinth'ten indirilir.

## Mod ne yapıyor

1. **Ekinleri yarı yüzeyle çizer.** Buğday, havuç, patates, pancar ve nether wart normalde blok başına 8 yüzeyle çizilir. Mod bunu 4'e indirir (fidan gibi "X" şekli). Tarlada ekran kartının çizdiği ve üst üste bindirdiği yüzey yaklaşık yarıya iner. 10 FPS'e düştüğün yer burası.
2. **İsteğe bağlı: çimleri gizler.** Kısa/uzun çim, eğrelti ve çalılar hiç çizilmez. Varsayılan olarak kapalı.
3. **Hafif ayarları bir kez uygular:** görüş mesafesi 6, opak yapraklar, bulut kapalı, doku filtreleme kapalı, vinyet kapalı, biyom geçişi 0, varlık gölgeleri kapalı, parçacık az, VSync kapalı, **FPS sınırı 60**. Sonra oyun içinden istediğin gibi değiştirebilirsin, mod tekrar ezmez.
4. **1.1.0 ile gelen:** oyun **1280x720 gerçek tam ekran** açılır ve mipmap kapanır. Pencere modunda Windows her kareyi bir kez daha kopyalıyor; tam ekran bu yükü atlar, 720p de ekran kartının çizdiği pikseli yarıdan aza indirir. 1.0.0 kullananlarda sadece bu yeni ayarlar eklenir, kıstığın diğer ayarlara dokunulmaz. Pencereye dönmek için F11.
5. **Minecraft koduna dokunmaz.** Sadece `options.txt` ve `resourcepacks` klasörüyle çalışır. Bir hata olursa log'a yazar ve oyun normal açılır.

## Paketteki diğer modlar (hepsi kararlı "release" sürüm, alpha/beta yok)

Fabric API, Sodium, Lithium, FerriteCore, ImmediatelyFast, Entity Culling, Dynamic FPS.

Dynamic FPS, oyun arka plandayken veya simge durumundayken FPS'i düşürür. FPS sınırıyla birlikte ekran kartının boşuna ısınmasını önler.

## Kurulum

**A) Prism Launcher / Modrinth App (önerilen):** Yeni kurulum olarak `DusukPC-1.21.11.mrpack` dosyasını içe aktar.

**B) Mevcut Fabric 1.21.11 kurulumu:**
1. Önce mevcut `mods` klasörünü yedekle (başka bir yere kopyala).
2. `mods` klasörünü boşalt, paketteki modları koy. Aynı moddan iki tane olursa oyun açılmaz.
3. İlk açılışta ayarlar otomatik uygulanır.

## Hâlâ düşükse: ekran kartı tarafı

1. **NVIDIA Denetim Masası > 3D ayarlarını yönet:** Kenar yumuşatma (antialiasing) "Uygulama kontrollü" veya "Kapalı", Anizotropik filtreleme "Uygulama kontrollü", Doku filtreleme kalitesi "Yüksek performans", Güç yönetimi "Maksimum performansı tercih et". Biri daha önce kenar yumuşatmayı zorla açtıysa bu tek başına FPS'i yarıya indirir.
2. **Isınma:** 2008 kartlarında fan tozlanır, termal macun kurur; kart ısınınca kendini yavaşlatır. Oyun açıkken HWMonitor gibi bir programla GPU sıcaklığına bak. 90 °C üstü ise kartın fan ve tozunun temizlenmesi gerekir.
3. **Daha düşük çözünürlük:** Video Ayarları > Tam Ekran Çözünürlüğü kaydırıcısıyla 1280x720'nin altına inebilirsin.

Launcher'da Java bellek ayarı: PC'de 4 GB RAM varsa 2048 MB, 8 GB varsa 3072 MB. Daha fazlası hızlandırmaz.

## Ayarlar ve geri alma

`config/dusukpc.properties`:

```
basit_ekinler=true          # false yaparsan ekinler normal görünür
cimleri_gizle=false         # true yaparsan çimler gizlenir (en yüksek FPS)
hafif_ayarlar=true
her_acilista_uygula=false
hafif_ayarlar_surumu=2      # 0 yaparsan tüm hafif ayarlar bir kez daha uygulanır
```

Tamamen kaldırmak için `dusukpc-1.1.0.jar` dosyasını sil. `resourcepacks` içindeki `DusukPC-*.zip` dosyaları kalır ama kapalı olur.

## Dürüst beklenti

- 50 FPS garanti değil. GeForce 9500 GT 2008'in giriş seviyesi kartı. Tarlada en büyük kazanç; ekin modeli + Sodium + 720p çözünürlük birlikte.
- Sodium bu kartı resmi olarak desteklemiyor (resmi destek OpenGL 4.5+). Sürücü kontrolünde 9500 GT'nin son sürücüsü (342.xx) engel listesinde değil, yani açılması beklenir. Oyun Sodium yüzünden açılmazsa sadece Sodium jar'ını sil, geri kalan her şey çalışır.
- PC kendi kendine kapanıyorsa bu mod sorunu değil, ısınma veya güç kaynağı sorunudur. Fanları ve tozu kontrol et. FPS sınırı 60 bu yüzden konuldu.
- **1.21.11 üzeri (26.x):** Mod jar'ı 26.x'e göre hazırlandı (model dosyası iki formatı da içeriyor), ama 26.x için paket yapmadım. Sebebi: 26.3 için Sodium sadece beta. Ayrıca Mojang Temmuz 2026'da asgari gereksinimi Vulkan 1.3 destekli, 2 GB VRAM'li ekran kartına çıkardı ve OpenGL'i ileride kaldıracağını açıkladı. 9500 GT Vulkan desteklemiyor; yeni sürümler bu kartta zamanla hiç açılmayacak.

## Derleme

```
cd dusukpc-mod && ./gradlew build
python3 modpack/build_mrpack.py 1.21.11 dusukpc-mod/build/libs/dusukpc-1.1.0.jar dist/
python3 modpack/build_kurulum_zip.py dist/DusukPC-1.21.11.mrpack dusukpc-mod/build/libs/dusukpc-1.1.0.jar dist/
```

Mod sadece Fabric Loader API'sine karşı derlenir, Minecraft sınıflarına bağımlı değildir. Bu yüzden aynı jar birden fazla sürümde çalışır.
