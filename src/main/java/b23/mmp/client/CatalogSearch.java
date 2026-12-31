package b23.mmp.client;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Chinese search aliases do not change the exact upstream anvil names. */
public final class CatalogSearch {
    private static final Pattern SPACES = Pattern.compile("[\\p{javaWhitespace}\\p{Z}]+");
    private static final Map<String, String> STYLES = Map.ofEntries(
            Map.entry("archedcrown", "弧形皇冠"),
            Map.entry("convolvulus", "牵牛花"),
            Map.entry("coolblacksunglasses", "黑色墨镜"),
            Map.entry("movieglasses", "电影眼镜"),
            Map.entry("sexysunglasses", "时尚墨镜"),
            Map.entry("coppermonocle", "铜质单片眼镜"),
            Map.entry("goldmonocle", "金质单片眼镜"),
            Map.entry("greenglassespurpose", "绿色眼镜"),
            Map.entry("simplifiedmonocle", "简式单片眼镜"),
            Map.entry("tophats", "高礼帽"),
            Map.entry("bluemask", "蓝色面具"),
            Map.entry("gradientmask", "渐变面具"),
            Map.entry("lutattomask", "Lutatto 面具"),
            Map.entry("bagonthehead", "纸袋头套"),
            Map.entry("captain'stricorn", "船长三角帽"),
            Map.entry("winterscarves", "冬季围巾"),
            Map.entry("boyarsky'shat", "博亚尔斯基帽"),
            Map.entry("underwatermask", "潜水面罩"),
            Map.entry("armband", "臂带"),
            Map.entry("winterhat", "冬帽"),
            Map.entry("waves", "波纹"),
            Map.entry("fruitshoot", "射苹果"),
            Map.entry("banana", "香蕉"),
            Map.entry("beanie", "针织帽 毛线帽"),
            Map.entry("bunnymask", "兔子面具"),
            Map.entry("cap", "棒球帽 鸭舌帽"),
            Map.entry("chefhat", "厨师帽"),
            Map.entry("christmashat", "圣诞帽"),
            Map.entry("cigarette", "香烟"),
            Map.entry("cowboyhat", "牛仔帽"),
            Map.entry("crown", "皇冠 王冠"),
            Map.entry("deerantlers", "鹿角"),
            Map.entry("divingmask", "潜水面罩 潜水镜"),
            Map.entry("dwarfface", "矮人面具"),
            Map.entry("ghost", "幽灵"),
            Map.entry("grouchoglasses", "搞怪眼镜 大鼻子眼镜"),
            Map.entry("haloofthesun", "太阳光环"),
            Map.entry("hotdog", "热狗"),
            Map.entry("imphorns", "恶魔角"),
            Map.entry("jesterhat", "小丑帽"),
            Map.entry("knighthelmet", "骑士头盔"),
            Map.entry("maniacmask", "疯子面具"),
            Map.entry("minerhat", "矿工头盔 矿工帽"),
            Map.entry("nutcrackerhat", "胡桃夹子帽"),
            Map.entry("scarf", "围巾"),
            Map.entry("sombrero", "墨西哥宽檐帽"),
            Map.entry("strawhat", "草帽"),
            Map.entry("sunglasses", "太阳镜 墨镜"),
            Map.entry("tophat", "高礼帽"),
            Map.entry("trafficcone", "交通锥 路锥"),
            Map.entry("trashlid", "垃圾桶盖"),
            Map.entry("tv", "电视 电视机"),
            Map.entry("ushanka", "护耳帽 雷锋帽"),
            Map.entry("witchhat", "女巫帽"),
            Map.entry("wolfears", "狼耳"));
    private static final Map<String, String> COLORS = Map.ofEntries(
            Map.entry("black", "黑色"),
            Map.entry("blue", "蓝色"),
            Map.entry("gray", "灰色"),
            Map.entry("green", "绿色"),
            Map.entry("red", "红色"),
            Map.entry("white", "白色"),
            Map.entry("brown", "棕色"),
            Map.entry("gold", "金色"),
            Map.entry("silver", "银色"),
            Map.entry("yellow", "黄色"),
            Map.entry("pink", "粉色"),
            Map.entry("purple", "紫色"),
            Map.entry("dark", "深色"),
            Map.entry("orange", "橙色"));
    private static final String READINGS = "跃yue饮yin迷mi信xin钓diao佬lao靴xue塑su料liao新xin颖ying型xing夜ye仪yi村cun民min之zhi下xia界jie合he丑chou乐le事shi交jiao人ren仔zai光guang兔tu具ju农nong冠guan刀dao剑jian厨chu哥ge围wei圣sheng圾ji垃la墨mo士shi大da太tai夫fu头tou夹jia女nv子zi宽kuan小xiao工gong巫wu巾jin师shi帽mao幽you弧hu形xing怪guai恶e护hu搞gao机ji桃tao桶tong棒bang棕zong橙cheng檐yan毛mao水shui深shen潜qian灰hui灵ling烟yan热re牛niu狗gou狼lang王wang环huan球qiu电dian疯feng白bai皇huang盔kui盖gai眼yan矮ai石shi矿kuang礼li粉fen紫zi红hong线xian织zhi绿lv罩zhao耳er胡hu舌she色se草cao蓝lan蕉jiao西xi视shi角jiao诞dan路lu通tong金jin针zhen钻zuan铁tie银yin锋feng锥zhui镜jing阳yang雷lei面mian香xiang骑qi高gao魔mo鸭ya鹿lu黄huang黑hei鼻bi";
    private static final String HEADING_READINGS = "三san亚ya冬dong单dan博bo变bian基ji套tao季ji射she尔er尚shang带dai影ying式shi斯si时shi果guo波bo渐jian片pian牵qian简jian纸zhi纹wen臂bi花hua船chuan苹ping袋dai质zhi铜tong长zhang";
    private static final Map<Integer, String> PINYIN = readings();
    private final List<String> fields;

    public CatalogSearch(String id, String exact, String source, String carrierNames) {
        this(id, exact, source, carrierNames, exact);
    }

    public CatalogSearch(String id, String exact, String source, String carrierNames, String displayName) {
        this(id, exact, source, carrierNames, displayName, List.of());
    }

    public CatalogSearch(String id, String exact, String source, String carrierNames, String displayName, List<String> aliases) {
        var terms = new ArrayList<>(List.of(id, id.replace('_', ' '), exact, source, carrierNames, displayName));
        terms.addAll(aliases);
        String family = CatalogGroups.styleFor(source, exact, id).title();
        terms.add(CatalogGroups.heading(family, false));
        terms.add(CatalogGroups.heading(family, true));
        if (id.equals("artifacts/plastic_drinking_hat") || id.equals("artifacts/novelty_drinking_hat")) terms.add("饮水帽");
        if (id.equals("artifacts/novelty_drinking_hat")) terms.add("新颖饮水帽");
        if (id.equals("witch_hat")) terms.add("Witch Hat");
        if (id.equals("iron_knife")) terms.add("Iron Knife");
        if (source.equals("Farmer’s Delight")) terms.add("农夫乐事");
        int bracket = exact.lastIndexOf(" [");
        boolean variant = bracket >= 0 && exact.endsWith("]");
        String style = variant ? exact.substring(0, bracket) : exact;
        String suffix = variant ? exact.substring(bracket + 2, exact.length() - 1) : "";
        String color = COLORS.getOrDefault(suffix.toLowerCase(Locale.ROOT), suffix);
        for (String alias : STYLES.getOrDefault(normalize(style), style).split(" ")) {
            terms.add(alias);
            terms.add(color + alias);
            terms.add(alias + color);
        }
        terms.add(color);
        var index = new ArrayList<String>();
        for (String value : terms) {
            String normalized = normalize(value);
            if (!normalized.isEmpty()) index.add(normalized);
            String full = transliterate(value, false);
            if (!full.isEmpty()) {
                index.add(full);
                index.add(full.replace('v', 'u'));
                index.add(transliterate(value, true));
            }
        }
        fields = List.copyOf(index);
    }

    public static String styleTitle(String style) {
        String aliases = STYLES.get(normalize(style));
        return aliases == null ? style : aliases.split(" ", 2)[0];
    }

    static String colorKey(String exact) {
        int bracket = exact.lastIndexOf(" [");
        if (bracket < 0 || !exact.endsWith("]")) return "";
        String suffix = exact.substring(bracket + 2, exact.length() - 1).toLowerCase(Locale.ROOT);
        return COLORS.containsKey(suffix) ? suffix : "";
    }

    public boolean matches(String raw) {
        String query = canonical(raw);
        String compact = SPACES.matcher(query).replaceAll("");
        if (compact.isEmpty() || contains(compact)) return true;
        for (String term : SPACES.split(query)) if (!term.isEmpty() && !contains(term)) return false;
        return true;
    }

    private boolean contains(String value) {
        for (String field : fields) if (field.contains(value)) return true;
        return false;
    }

    private static String canonical(String text) {
        return Normalizer.normalize(text == null ? "" : text, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT).replace('ü', 'v').replace("u:", "v");
    }

    public static String normalize(String text) { return SPACES.matcher(canonical(text)).replaceAll(""); }

    private static Map<Integer, String> readings() {
        var out = new HashMap<Integer, String>();
        String readings = READINGS + HEADING_READINGS;
        for (int i = 0; i < readings.length();) {
            int cp = readings.codePointAt(i);
            i += Character.charCount(cp);
            int start = i;
            while (i < readings.length() && readings.charAt(i) < 128) i++;
            out.put(cp, readings.substring(start, i));
        }
        return Map.copyOf(out);
    }

    private static String transliterate(String value, boolean initials) {
        var result = new StringBuilder();
        value.codePoints().forEach(cp -> {
            String word = PINYIN.get(cp);
            if (word != null) result.append(initials ? word.substring(0, 1) : word);
        });
        return result.toString();
    }
}
