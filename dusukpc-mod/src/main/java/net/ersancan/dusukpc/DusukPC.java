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
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Oyun baslamadan once calisir. Minecraft sinifina hic dokunmaz; sadece dosya isler:
 * 1) Ekin/cim paketlerini resourcepacks klasorune koyar ve options.txt icinde acar/kapatir.
 * 2) Ilk acilista (bir kez) zayif ekran karti icin hafif grafik ayarlarini options.txt'ye yazar.
 * Herhangi bir hata olursa sadece log'a yazar, oyunu asla durdurmaz.
 */
public final class DusukPC implements PreLaunchEntrypoint {
    static final Logger LOG = LoggerFactory.getLogger("DusukPC");

    static final String PACK_EKIN = "DusukPC-Ekinler.zip";
    static final String PACK_CIM = "DusukPC-Cimsiz.zip";
    /** Jar icindeki son hafif ayar paketi: dusukpc/hafif-ayarlar.txt (1), hafif-ayarlar-2.txt (2) ... */
    static final int PRESET_VERSION = 2;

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
        Path configFile = fl.getConfigDir().resolve("dusukpc.properties");

        Config cfg = Config.load(configFile);

        Path packDir = gameDir.resolve("resourcepacks");
        Files.createDirectories(packDir);
        installPack(PACK_EKIN, packDir);
        installPack(PACK_CIM, packDir);

        Path optionsFile = gameDir.resolve("options.txt");
        OptionsFile opts = OptionsFile.load(optionsFile);
        if (opts == null) {
            Integer dataVersion = readDataVersion();
            if (dataVersion == null) {
                LOG.warn("[DusukPC] options.txt yok ve oyun surumu okunamadi; ayarlar bir sonraki acilista uygulanacak.");
                return;
            }
            opts = OptionsFile.empty(optionsFile, dataVersion);
            // Yeni kurulum: varsayilan paketleri de acikca yaz ki mod dokulari (fabric) kapanmasin.
            opts.setStringList("resourcePacks", new ArrayList<>(List.of("vanilla", "fabric")));
        }

        // Paketleri ac/kapat
        List<String> packs = opts.getStringList("resourcePacks");
        setPack(packs, "file/" + PACK_EKIN, cfg.bool("basit_ekinler"));
        setPack(packs, "file/" + PACK_CIM, cfg.bool("cimleri_gizle"));
        opts.setStringList("resourcePacks", packs);
        // Eski surumde "uyumsuz" isaretlenmis olabilir; listeden temizle.
        List<String> incompatible = opts.getStringList("incompatibleResourcePacks");
        if (incompatible.removeIf(p -> p.startsWith("file/DusukPC-"))) {
            opts.setStringList("incompatibleResourcePacks", incompatible);
        }

        // Hafif ayarlar: her paket surumu sadece bir kez uygulanir; oyun icindeki degisiklikler ezilmez.
        if (cfg.bool("hafif_ayarlar")) {
            int applied = cfg.bool("her_acilista_uygula") ? 0 : cfg.integer("hafif_ayarlar_surumu");
            for (int v = applied + 1; v <= PRESET_VERSION; v++) {
                Map<String, String> preset = readPreset(v);
                preset.forEach(opts::set);
                LOG.info("[DusukPC] Hafif ayar paketi {} uygulandi ({} ayar).", v, preset.size());
            }
            cfg.set("hafif_ayarlar_surumu", Integer.toString(PRESET_VERSION));
        }

        opts.save();
        cfg.save();
        LOG.info("[DusukPC] Hazir. Basit ekinler: {}, cimler gizli: {}", cfg.bool("basit_ekinler"), cfg.bool("cimleri_gizle"));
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

    private static Map<String, String> readPreset(int version) throws IOException {
        Map<String, String> out = new LinkedHashMap<>();
        String name = version == 1 ? "hafif-ayarlar.txt" : "hafif-ayarlar-" + version + ".txt";
        try (InputStream in = DusukPC.class.getResourceAsStream("/dusukpc/" + name)) {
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
            c.props.putIfAbsent("basit_ekinler", "true");
            c.props.putIfAbsent("cimleri_gizle", "false");
            c.props.putIfAbsent("hafif_ayarlar", "true");
            c.props.putIfAbsent("her_acilista_uygula", "false");
            // 1.0.0'dan gecis: "uygulandi=true" ise 1. paket zaten uygulanmis demektir.
            String old = (String) c.props.remove("hafif_ayarlar_uygulandi");
            c.props.putIfAbsent("hafif_ayarlar_surumu", Boolean.parseBoolean(old) ? "1" : "0");
            return c;
        }

        boolean bool(String key) { return Boolean.parseBoolean(props.getProperty(key, "false").strip()); }

        int integer(String key) {
            try {
                return Integer.parseInt(props.getProperty(key, "0").strip());
            } catch (NumberFormatException e) {
                return 0;
            }
        }

        void set(String key, String value) { props.setProperty(key, value); }

        void save() throws IOException {
            Files.createDirectories(file.getParent());
            String text = String.join("\n",
                    "# DusukPC Boost ayarlari. Degistirdikten sonra oyunu yeniden baslatin.",
                    "# basit_ekinler=true   -> bugday/havuc/patates/pancar/nether wart 8 yerine 4 yuzeyle cizilir",
                    "# cimleri_gizle=true   -> cim, egrelti ve calilar hic cizilmez (en yuksek FPS, gorunum degisir)",
                    "# hafif_ayarlar=true   -> hafif grafik ayarlarini uygular (her ayar paketi sadece bir kez)",
                    "# her_acilista_uygula=true -> hafif ayarlari her acilista tekrar uygular (oyun icindeki degisiklikleri ezer)",
                    "# hafif_ayarlar_surumu=0 yaparsaniz tum hafif ayarlar bir kez daha uygulanir",
                    "basit_ekinler=" + props.getProperty("basit_ekinler"),
                    "cimleri_gizle=" + props.getProperty("cimleri_gizle"),
                    "hafif_ayarlar=" + props.getProperty("hafif_ayarlar"),
                    "her_acilista_uygula=" + props.getProperty("her_acilista_uygula"),
                    "hafif_ayarlar_surumu=" + props.getProperty("hafif_ayarlar_surumu"),
                    "");
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                w.write(text);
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
