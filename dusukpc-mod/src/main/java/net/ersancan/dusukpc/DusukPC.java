package net.ersancan.dusukpc;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Oyun baslamadan once calisir. Minecraft sinifina hic dokunmaz; sadece dosya isler:
 * 1) Ekin/cim paketlerini resourcepacks klasorune koyar ve options.txt icinde acar/kapatir.
 * 2) config/dusukpc.properties'teki seviye, cozunurluk, FPS siniri ve olcek ayarlarini oyuna yazar.
 *    Her ayar sadece config'te degistiginde yazilir; oyun icinde yaptiginiz degisiklikler ezilmez.
 * Herhangi bir hata olursa sadece log'a yazar, oyunu asla durdurmaz.
 */
public final class DusukPC implements PreLaunchEntrypoint {
    static final Logger LOG = LoggerFactory.getLogger("DusukPC");

    static final String PACK_EKIN = "DusukPC-Ekinler.zip";
    static final String PACK_CIM = "DusukPC-Cimsiz.zip";
    /** Bitki/ekin modellerini doku sinirina kirpar. 1.21.11 dokularindan uretildi, sadece o surumde acilir. */
    static final String PACK_SPRITE = "DusukPC-Sprite.zip";
    static final String SPRITE_MC_VERSION = "1.21.11";
    static final Pattern RESOLUTION = Pattern.compile("(\\d{3,4})x(\\d{3,4})");

    @Override
    public void onPreLaunch() {
        try {
            run();
        } catch (Throwable t) {
            LOG.error("[DusukPC] Bir hata oldu, ayarlara dokunulmadi. Oyun normal devam ediyor.", t);
        }
    }

    private void run() throws IOException {
        FabricLoader fl = FabricLoader.getInstance();
        Path gameDir = fl.getGameDir();
        Path configDir = fl.getConfigDir();
        Config cfg = Config.load(configDir.resolve("dusukpc.properties"));

        Path packDir = gameDir.resolve("resourcepacks");
        Files.createDirectories(packDir);
        installPack(PACK_EKIN, packDir);
        installPack(PACK_CIM, packDir);
        installPack(PACK_SPRITE, packDir);
        String mcVersion = fl.getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");

        Path optionsFile = gameDir.resolve("options.txt");
        OptionsFile opts = OptionsFile.load(optionsFile);
        if (opts == null) {
            Integer dataVersion = readDataVersion();
            if (dataVersion == null) {
                LOG.warn("[DusukPC] options.txt yok ve oyun surumu okunamadi; ayarlar bir sonraki acilista uygulanacak.");
                cfg.save();
                return;
            }
            opts = OptionsFile.empty(optionsFile, dataVersion);
            // Yeni kurulum: varsayilan paketleri de acikca yaz ki mod dokulari (fabric) kapanmasin.
            opts.setStringList("resourcePacks", new ArrayList<>(List.of("vanilla", "fabric")));
        }

        if (cfg.bool("hafif_ayarlar")) {
            applyLevel(cfg, opts);
            applyResolution(cfg, opts);
            applyFpsLimit(cfg, opts);
            if (fl.isModLoaded("renderscale")) applyRenderScale(cfg, configDir);
        }

        // Paketleri ac/kapat (seviye cimleri_gizle'yi degistirmis olabilir, o yuzden en son)
        List<String> packs = opts.getStringList("resourcePacks");
        // Sira onemli: listenin sonundaki paket en ustte. Cim gizleme, sprite kirpmanin ustunde olmali.
        setPack(packs, "file/" + PACK_EKIN, cfg.bool("basit_ekinler"));
        setPack(packs, "file/" + PACK_SPRITE, cfg.bool("sprite_kirpma") && SPRITE_MC_VERSION.equals(mcVersion));
        setPack(packs, "file/" + PACK_CIM, cfg.bool("cimleri_gizle"));
        opts.setStringList("resourcePacks", packs);
        List<String> incompatible = opts.getStringList("incompatibleResourcePacks");
        if (incompatible.removeIf(p -> p.startsWith("file/DusukPC-"))) {
            opts.setStringList("incompatibleResourcePacks", incompatible);
        }

        opts.save();
        cfg.save();
        LOG.info("[DusukPC] Hazir. MC {}, seviye: {}, cozunurluk: {}, FPS siniri: {}, paketler: {}",
                mcVersion, cfg.get("seviye"), cfg.get("tam_ekran_cozunurlugu"), cfg.get("fps_siniri"), packs);
    }

    /** seviye=dengeli|ekstrem: config'te degistiginde (veya her_acilista_uygula=true ise) uygulanir. */
    private static void applyLevel(Config cfg, OptionsFile opts) throws IOException {
        String level = cfg.get("seviye").toLowerCase(Locale.ROOT);
        if (!level.equals("dengeli") && !level.equals("ekstrem")) {
            LOG.warn("[DusukPC] Bilinmeyen seviye '{}', 'ekstrem' kullaniliyor.", level);
            level = "ekstrem";
        }
        if (level.equals(cfg.get("uygulanan_seviye")) && !cfg.bool("her_acilista_uygula")) return;

        Map<String, String> preset = readPreset("dengeli");
        if (level.equals("ekstrem")) {
            preset.putAll(readPreset("ekstrem"));
            // Ekstrem seviyeye ilk geciste cimleri de gizle (sonra config'ten false yapilabilir).
            if (!"ekstrem".equals(cfg.get("uygulanan_seviye"))) cfg.set("cimleri_gizle", "true");
        } else if ("ekstrem".equals(cfg.get("uygulanan_seviye"))) {
            // Ekstremden dengeliye donuste cimler tekrar gorunsun.
            cfg.set("cimleri_gizle", "false");
        }
        preset.forEach(opts::set);
        cfg.set("uygulanan_seviye", level);
        LOG.info("[DusukPC] '{}' seviyesi uygulandi ({} ayar).", level, preset.size());
    }

    /** tam_ekran_cozunurlugu=1280x720 | 1024x768 | 800x600 | kapali */
    private static void applyResolution(Config cfg, OptionsFile opts) {
        String value = cfg.get("tam_ekran_cozunurlugu").toLowerCase(Locale.ROOT);
        if (value.equals(cfg.get("uygulanan_cozunurluk"))) return;
        if (value.equals("kapali")) {
            opts.set("fullscreen", "false");
        } else {
            Matcher m = RESOLUTION.matcher(value);
            if (!m.matches()) {
                LOG.warn("[DusukPC] Gecersiz cozunurluk '{}' (ornek: 1280x720). Degistirilmedi.", value);
                return;
            }
            opts.set("fullscreen", "true");
            // Monitor bu modu desteklemezse oyun kendi masaustu cozunurlugunde tam ekran acilir.
            opts.set("fullscreenResolution", m.group(1) + "x" + m.group(2) + "@60:24");
        }
        cfg.set("uygulanan_cozunurluk", value);
    }

    /** fps_siniri=10..260 (260 = sinirsiz) */
    private static void applyFpsLimit(Config cfg, OptionsFile opts) {
        String value = cfg.get("fps_siniri");
        if (value.equals(cfg.get("uygulanan_fps_siniri"))) return;
        int fps;
        try {
            fps = Math.max(10, Math.min(260, Integer.parseInt(value)));
        } catch (NumberFormatException e) {
            LOG.warn("[DusukPC] Gecersiz fps_siniri '{}'. Degistirilmedi.", value);
            return;
        }
        opts.set("maxFps", Integer.toString(fps));
        opts.set("enableVsync", "false");
        cfg.set("uygulanan_fps_siniri", value);
    }

    /**
     * RenderScale modu yukluyse: dunyayi daha dusuk cozunurlukte cizip ekrana buyutur, menuler net kalir.
     * FSR her zaman kapali yazilir: OpenGL 4.2 ister, GeForce 9500 GT'de calismaz.
     */
    private static void applyRenderScale(Config cfg, Path configDir) throws IOException {
        String value = cfg.get("cozunurluk_olcegi");
        Path file = configDir.resolve("renderscale.json5");
        if (value.equals(cfg.get("uygulanan_olcek")) && Files.exists(file)) return;
        float scale;
        try {
            scale = Math.max(0.25f, Math.min(1.0f, Float.parseFloat(value)));
        } catch (NumberFormatException e) {
            LOG.warn("[DusukPC] Gecersiz cozunurluk_olcegi '{}'. Degistirilmedi.", value);
            return;
        }
        String json = String.format(Locale.ROOT,
                "{%n\t\"scale\": %.2f,%n\t\"forceLinear\": true,%n\t\"fsr\": false,%n\t\"irisScale\": -1.0%n}%n", scale);
        Files.createDirectories(configDir);
        Files.writeString(file, json, StandardCharsets.UTF_8);
        cfg.set("uygulanan_olcek", value);
        LOG.info("[DusukPC] RenderScale olcegi {} yazildi.", scale);
    }

    private static void setPack(List<String> packs, String id, boolean enabled) {
        packs.remove(id);
        if (enabled) packs.add(id); // listenin sonu = en ustte, en yuksek oncelik
    }

    private static void installPack(String name, Path packDir) throws IOException {
        byte[] data;
        try (InputStream in = DusukPC.class.getResourceAsStream("/dusukpc/packs/" + name)) {
            if (in == null) throw new IOException("Jar icinde paket bulunamadi: " + name);
            data = in.readAllBytes();
        }
        Path target = packDir.resolve(name);
        if (Files.exists(target) && Arrays.equals(Files.readAllBytes(target), data)) return;
        Path tmp = packDir.resolve(name + ".tmp");
        Files.write(tmp, data);
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
    }

    private static Map<String, String> readPreset(String name) throws IOException {
        Map<String, String> out = new LinkedHashMap<>();
        try (InputStream in = DusukPC.class.getResourceAsStream("/dusukpc/seviye-" + name + ".txt")) {
            if (in == null) return out;
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                line = line.strip();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int i = line.indexOf(':');
                if (i > 0) out.put(line.substring(0, i), line.substring(i + 1));
            }
        }
        return out;
    }

    /** Minecraft jar'indaki version.json'dan veri surumunu (world_version) okur. */
    private static Integer readDataVersion() {
        try (InputStream in = DusukPC.class.getClassLoader().getResourceAsStream("version.json")) {
            if (in == null) return null;
            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            Matcher m = Pattern.compile("\"world_version\"\\s*:\\s*(\\d+)").matcher(json);
            return m.find() ? Integer.parseInt(m.group(1)) : null;
        } catch (IOException e) {
            return null;
        }
    }

    /** config/dusukpc.properties */
    static final class Config {
        private static final String[][] DEFAULTS = {
                {"seviye", "ekstrem"},
                {"tam_ekran_cozunurlugu", "1280x720"},
                {"fps_siniri", "120"},
                {"cozunurluk_olcegi", "0.75"},
                {"basit_ekinler", "true"},
                {"sprite_kirpma", "true"},
                {"cimleri_gizle", "false"},
                {"hafif_ayarlar", "true"},
                {"her_acilista_uygula", "false"},
        };
        private static final String[] INTERNAL = {
                "uygulanan_seviye", "uygulanan_cozunurluk", "uygulanan_fps_siniri", "uygulanan_olcek"};

        private final Path file;
        private final Properties props = new Properties();

        private Config(Path file) { this.file = file; }

        static Config load(Path file) throws IOException {
            Config c = new Config(file);
            if (Files.exists(file)) {
                try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    c.props.load(r);
                }
            }
            for (String[] d : DEFAULTS) c.props.putIfAbsent(d[0], d[1]);
            // 1.0/1.1'den kalan eski anahtarlar
            c.props.remove("hafif_ayarlar_uygulandi");
            c.props.remove("hafif_ayarlar_surumu");
            return c;
        }

        String get(String key) { return props.getProperty(key, "").strip(); }

        boolean bool(String key) { return Boolean.parseBoolean(get(key)); }

        void set(String key, String value) { props.setProperty(key, value); }

        void save() throws IOException {
            Files.createDirectories(file.getParent());
            StringBuilder sb = new StringBuilder();
            sb.append("# DusukPC Boost ayarlari. Degistirdikten sonra oyunu yeniden baslatin.\n");
            sb.append("# Her ayar sadece burada degistirildiginde oyuna yazilir; oyun icindeki degisiklikleriniz ezilmez.\n#\n");
            sb.append("# seviye=ekstrem|dengeli\n");
            sb.append("#   ekstrem: yumusak isik kapali, gorus 4, varliklar %50, hava efekti en az, cimler gizli\n");
            sb.append("#   dengeli: yumusak isik acik, gorus 6, varliklar %75, cimler gorunur\n");
            sb.append("# tam_ekran_cozunurlugu=1280x720 | 1024x768 | 800x600 | kapali (kapali = pencere modu)\n");
            sb.append("#   Daha dusuk = daha cok FPS. 1024x768 ve 800x600 ekrana yayilir (gorunum biraz genisler).\n");
            sb.append("# fps_siniri=120 (10-260, 260 = sinirsiz)\n");
            sb.append("# cozunurluk_olcegi=0.75 (sadece RenderScale modu yukluyse: 0.5 = dunya yari cozunurlukte cizilir)\n");
            sb.append("# basit_ekinler=true -> bugday/havuc/patates/pancar 8 yerine 4 yuzeyle cizilir\n");
            sb.append("# sprite_kirpma=true -> bitki/cicek/ekin modelleri dokunun dolu kismina kirpilir, gorunum ayni (sadece 1.21.11)\n");
            sb.append("# cimleri_gizle=true -> cim, egrelti ve calilar hic cizilmez\n");
            sb.append("# hafif_ayarlar=false -> mod hicbir oyun ayarina dokunmaz\n");
            sb.append("# her_acilista_uygula=true -> seviye ayarlarini her acilista tekrar yazar\n");
            sb.append("# uygulanan_* satirlarini silerseniz o ayar bir sonraki acilista tekrar uygulanir.\n");
            for (String[] d : DEFAULTS) sb.append(d[0]).append('=').append(get(d[0])).append('\n');
            for (String k : INTERNAL) {
                if (props.containsKey(k)) sb.append(k).append('=').append(get(k)).append('\n');
            }
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                w.write(sb.toString());
            }
        }
    }

    /** options.txt: satir sirasini korur, sadece istenen anahtarlari degistirir/ekler. */
    static final class OptionsFile {
        private static final Pattern QUOTED = Pattern.compile("\"((?:\\\\.|[^\"\\\\])*)\"");
        private final Path file;
        private final List<String> lines;

        private OptionsFile(Path file, List<String> lines) {
            this.file = file;
            this.lines = lines;
        }

        static OptionsFile load(Path file) throws IOException {
            if (!Files.exists(file)) return null;
            return new OptionsFile(file, new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8)));
        }

        static OptionsFile empty(Path file, int dataVersion) {
            List<String> l = new ArrayList<>();
            l.add("version:" + dataVersion);
            return new OptionsFile(file, l);
        }

        private int indexOf(String key) {
            String prefix = key + ":";
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).startsWith(prefix)) return i;
            }
            return -1;
        }

        String get(String key) {
            int i = indexOf(key);
            return i < 0 ? null : lines.get(i).substring(key.length() + 1);
        }

        void set(String key, String value) {
            int i = indexOf(key);
            String line = key + ":" + value;
            if (i < 0) lines.add(line); else lines.set(i, line);
        }

        List<String> getStringList(String key) {
            List<String> out = new ArrayList<>();
            String v = get(key);
            if (v == null) return out;
            Matcher m = QUOTED.matcher(v);
            while (m.find()) out.add(m.group(1).replace("\\\"", "\"").replace("\\\\", "\\"));
            return out;
        }

        void setStringList(String key, List<String> values) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < values.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append('"').append(values.get(i).replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
            }
            set(key, sb.append(']').toString());
        }

        void save() throws IOException {
            Path tmp = file.resolveSibling("options.txt.dusukpc.tmp");
            Files.write(tmp, (String.join("\n", lines) + "\n").getBytes(StandardCharsets.UTF_8));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
