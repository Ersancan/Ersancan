# DusukPC Boost (Minecraft 1.21.11, Fabric)

Eski PC için hazırlandı: Intel i5-3330 + GeForce 9500 GT (2008), OpenGL 3.3.

## İndir (doğrudan link, giriş gerekmez)

| Dosya | Ne işe yarar |
|---|---|
| [**DusukPC-Kurulum-1.21.11.zip**](https://github.com/Ersancan/Ersancan/raw/ccr-abaa1736-7zlb8o/dist/DusukPC-Kurulum-1.21.11.zip) | Her launcher için. İçindeki `mods` klasörünün içeriğini oyunun `mods` klasörüne at. Adımlar zip içindeki `KURULUM.txt` dosyasında. |
| [DusukPC-1.21.11.mrpack](https://github.com/Ersancan/Ersancan/raw/ccr-abaa1736-7zlb8o/dist/DusukPC-1.21.11.mrpack) | Prism Launcher / Modrinth App için tek tıkla kurulum. Modları Modrinth'ten kendisi indirir. |
| [dusukpc-1.3.0.jar](https://github.com/Ersancan/Ersancan/raw/ccr-abaa1736-7zlb8o/dist/dusukpc-1.3.0.jar) | Sadece benim modum. |

Entity Culling'in lisansı yeniden dağıtıma izin vermediği için kurulum zip'inde yok; `KURULUM.txt` içinde resmi Modrinth linki var (isteğe bağlı). .mrpack içinde Modrinth'ten indirilir.

## Mod ne yapıyor (1.3.0)

1. **Ekinleri yarı yüzeyle çizer.** Buğday, havuç, patates, pancar ve nether wart normalde blok başına 8 yüzeyle çizilir. Mod bunu 4'e indirir (fidan gibi "X" şekli).
2. **Sprite kırpma (1.3.0, sadece 1.21.11):** Çiçek, fidan, mantar, ekin, çim gibi 90 bitki modeli, dokunun gerçekten dolu olan bölgesine kırpılır. Görünüm aynı kalır; ekran kartı dokunun boş, şeffaf kısmını hiç çizmez. Toplamda çizilen sprite alanı vanilyanın yaklaşık %47'si (ekinlerin ilk evreleri %14, çiçekler %20-40). Bu kartta şeffaf pikseller pahalı: her biri doku okuma + atma işlemi gerektiriyor ve arkadaki pikselleri erken eleme özelliğini kapatıyor.
3. **Ekstrem seviye (varsayılan):**
   - Yumuşak ışık kapalı. Meşale koyunca veya blok kırınca parça yeniden çizilirken ışık hesabı çok hafifler. Işıktaki takılmanın sebebi bu.
   - Görüş mesafesi 4, varlık mesafesi %50.
   - Hava efekti yarıçapı en az, portal/bulantı efektleri kapalı.
   - Çimler gizli.
   - Opak yapraklar, bulut, vinyet, doku filtresi, biyom geçişi ve gölgeler kapalı.
   - Parçacık en az, mipmap kapalı, VSync kapalı.
4. **1280x720 gerçek tam ekran.** Pencere modunda Windows her kareyi bir kez daha kopyalıyor; tam ekran bunu atlar, 720p de ekran kartının çizdiği pikseli yarıdan aza indirir. Pencereye dönmek için F11.
5. **FPS sınırı 120.**
6. **Deneysel: RenderScale ile alt çözünürlük.** Dünya ekranın %75'i (istersen %50'si) çözünürlükte çizilir, menüler net kalır. FSR seçeneği her zaman kapalı yazılır, çünkü OpenGL 4.2 ister ve bu kartta çalışmaz.
7. **Ayarlarına saygı:** Her ayar sadece `config/dusukpc.properties` içinde değiştirildiğinde oyuna yazılır. Oyun içinde yaptığın değişiklikleri ezmez.
8. **Minecraft koduna dokunmaz.** Sadece `options.txt`, `resourcepacks` ve ayar dosyalarıyla çalışır. Bir hata olursa log'a yazar ve oyun normal açılır.

## Paketteki diğer modlar

Kararlı sürümler: Fabric API, Sodium, Lithium, FerriteCore, ImmediatelyFast, Dynamic FPS (+ .mrpack içinde Entity Culling).

Deneysel (kurulum zip'inde ayrı `deneysel-mods` klasöründe): RenderScale (alpha) + Cloth Config. Önce kararlı kurulumla oyunun açıldığından emin ol, sonra bunları ekle. Oyun açılmazsa sadece bu ikisini sil.

Dynamic FPS, oyun arka plandayken veya simge durumundayken FPS'i düşürür.

## Kurulum

**A) Prism Launcher / Modrinth App (önerilen):** Yeni kurulum olarak `DusukPC-1.21.11.mrpack` dosyasını içe aktar.

**B) Mevcut Fabric 1.21.11 kurulumu:**
1. Önce mevcut `mods` klasörünü yedekle (başka bir yere kopyala).
2. `mods` klasörünü boşalt, paketteki modları koy. Aynı moddan iki tane olursa oyun açılmaz.
3. İlk açılışta ayarlar otomatik uygulanır.

## Hâlâ düşükse: ekran kartı tarafı

1. **NVIDIA Denetim Masası > 3D ayarlarını yönet:** Kenar yumuşatma (antialiasing) "Uygulama kontrollü" veya "Kapalı", Anizotropik filtreleme "Uygulama kontrollü", Doku filtreleme kalitesi "Yüksek performans", Güç yönetimi "Maksimum performansı tercih et". **Kenar yumuşatma - Şeffaflık: Kapalı.** Bu ayar sadece çim/bitki gibi şeffaf dokuları birkaç kat fazla hesaplatır; açıksa sprite'lara bakınca FPS'in çökmesinin doğrudan sebebi olabilir. Biri daha önce kenar yumuşatmayı zorla açtıysa bu tek başına FPS'i yarıya indirir.
2. **Isınma:** 2008 kartlarında fan tozlanır, termal macun kurur; kart ısınınca kendini yavaşlatır. Oyun açıkken HWMonitor gibi bir programla GPU sıcaklığına bak. 90 °C üstü ise kartın fan ve tozunun temizlenmesi gerekir.
3. **Daha düşük çözünürlük:** `tam_ekran_cozunurlugu=1024x768` veya `800x600` yap (görüntü ekrana yayılır). RenderScale kullanıyorsan `cozunurluk_olcegi=0.5`.

Launcher'da Java bellek ayarı: PC'de 4 GB RAM varsa 2048 MB, 8 GB varsa 3072 MB. Daha fazlası hızlandırmaz.

## Ayarlar ve geri alma

`config/dusukpc.properties` (ilk açılıştan sonra oluşur, Not Defteri ile açılır):

```
seviye=ekstrem                  # ekstrem | dengeli (dengeli: yumuşak ışık açık, görüş 6, çimler görünür)
tam_ekran_cozunurlugu=1280x720  # 1280x720 | 1024x768 | 800x600 | kapali (pencere)
fps_siniri=120                  # 10-260, 260 = sınırsız
cozunurluk_olcegi=0.75          # sadece RenderScale yüklüyse; 0.5 = en çok FPS
sprite_kirpma=true              # false: bitki modelleri kırpılmaz
basit_ekinler=true              # false: ekinler normal görünür
cimleri_gizle=true              # false: çimler görünür
hafif_ayarlar=true              # false: mod hiçbir oyun ayarına dokunmaz
her_acilista_uygula=false
```

Bir ayarı değiştirip oyunu yeniden başlattığında sadece o ayar yeniden uygulanır.

Tamamen kaldırmak için `dusukpc-1.3.0.jar` dosyasını sil. `resourcepacks` içindeki `DusukPC-*.zip` dosyaları kalır ama kapalı olur.

## Dürüst beklenti

- **120 FPS garanti değil.** GeForce 9500 GT 2008'in giriş seviyesi kartı ve asıl sınır onun piksel çizme gücü. Mod FPS'i en çok çözünürlüğü düşürerek artırır: 1280x720 tam ekran + RenderScale 0.5 + ekstrem seviye bu PC'nin çıkabileceği en yüksek nokta. Kalabalık yerlerde (köy, büyük tarla, çok varlık) daha düşük olur.
- Sodium bu kartı resmi olarak desteklemiyor (resmi destek OpenGL 4.5+). Sürücü kontrolünde 9500 GT'nin son sürücüsü (342.xx) engel listesinde değil. Oyun Sodium yüzünden açılmazsa sadece Sodium jar'ını sil.
- PC kendi kendine kapanıyorsa bu mod sorunu değil, ısınma veya güç kaynağı sorunudur. Fanları ve tozu kontrol et; gerekirse `fps_siniri=60` yap.
- **1.21.11 üzeri (26.x):** Mod jar'ı 26.x'e göre hazırlandı (model dosyası iki formatı da içeriyor), ama 26.x için paket yapmadım. Sebebi: 26.3 için Sodium sadece beta. Ayrıca Mojang Temmuz 2026'da asgari gereksinimi Vulkan 1.3 destekli, 2 GB VRAM'li ekran kartına çıkardı ve OpenGL'i ileride kaldıracağını açıkladı. 9500 GT Vulkan desteklemiyor; yeni sürümler bu kartta zamanla hiç açılmayacak.

## Derleme

```
cd dusukpc-mod && ./gradlew build
python3 dusukpc-mod/tools/gen_sprite_pack.py <client-1.21.11.jar> dusukpc-mod/packs/sprite   # sadece doku degisirse
python3 modpack/build_mrpack.py 1.21.11 dusukpc-mod/build/libs/dusukpc-1.3.0.jar dist/
python3 modpack/build_kurulum_zip.py dist/DusukPC-1.21.11.mrpack dusukpc-mod/build/libs/dusukpc-1.3.0.jar dist/
```

Mod sadece Fabric Loader API'sine karşı derlenir, Minecraft sınıflarına bağımlı değildir. Bu yüzden aynı jar birden fazla sürümde çalışır.
