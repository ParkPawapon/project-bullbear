package game.bullbear.domain.charm;

import game.bullbear.domain.game.CharmDefinition;
import game.bullbear.domain.game.SpecialCurrencyAmount;
import game.bullbear.domain.news.HeadlineCatalog.Text;
import game.bullbear.domain.news.NewsSourceId;
import java.util.Arrays;
import java.util.Optional;

/** Closed provisional catalog. No run or player command can override prices or parameters. */
public enum ShopItem {
    INFO_BRIEF("Morning Brief", "บทสรุปยามเช้า", Rarity.COMMON, 1, Effect.ARTICLES, 1),
    INFO_NETWORK("Analyst Network", "เครือข่ายนักวิเคราะห์", Rarity.RARE, 3, Effect.ARTICLES, 2),
    ACCESS_1("Insider Badge", "ตราวงใน", Rarity.UNCOMMON, 3, Effect.ACCESS, 1),
    ACCESS_2("Intelligence Pass", "บัตรข่าวกรอง", Rarity.RARE, 4, Effect.ACCESS, 2),
    REL_A(
            "Verified Wire",
            "สายข่าวตรวจสอบ",
            Rarity.COMMON,
            2,
            Effect.RELIABILITY,
            500,
            NewsSourceId.A),
    REL_B(
            "Editorial Seal",
            "ตราบรรณาธิการ",
            Rarity.COMMON,
            2,
            Effect.RELIABILITY,
            500,
            NewsSourceId.B),
    REL_C(
            "Rumor Filter",
            "เครื่องกรองข่าวลือ",
            Rarity.UNCOMMON,
            3,
            Effect.RELIABILITY,
            750,
            NewsSourceId.C),
    REL_D("Research Desk", "โต๊ะวิจัย", Rarity.RARE, 4, Effect.RELIABILITY, 1000, NewsSourceId.D),
    REL_E(
            "Verified Insider",
            "วงในที่ตรวจสอบแล้ว",
            Rarity.RARE,
            4,
            Effect.RELIABILITY,
            1000,
            NewsSourceId.E),
    GAIN_A("Market Megaphone", "โทรโข่งตลาด", Rarity.COMMON, 2, Effect.GAIN, 1000, NewsSourceId.A),
    GAIN_B(
            "Signal Booster",
            "ตัวขยายสัญญาณ",
            Rarity.UNCOMMON,
            2,
            Effect.GAIN,
            1500,
            NewsSourceId.B),
    GAIN_C(
            "Speculation Desk",
            "โต๊ะเก็งกำไร",
            Rarity.UNCOMMON,
            3,
            Effect.GAIN,
            2000,
            NewsSourceId.C),
    GAIN_D("Breaking Wire", "สายข่าวด่วน", Rarity.RARE, 4, Effect.GAIN, 2000, NewsSourceId.D),
    GAIN_E("Prime Signal", "สัญญาณชั้นนำ", Rarity.EPIC, 5, Effect.GAIN, 2500, NewsSourceId.E),
    PROFIT_SINGLE("Diamond Hands", "มือเพชร", Rarity.UNCOMMON, 3, Effect.SINGLE, 2000),
    PROFIT_DIV3("Portfolio Compass", "เข็มทิศพอร์ต", Rarity.UNCOMMON, 3, Effect.DIV3, 1500),
    PROFIT_DIV5("Five Pillars", "ห้าเสาหลัก", Rarity.RARE, 4, Effect.DIV5, 2500),
    PROFIT_PAIR("Twin Engines", "เครื่องยนต์คู่", Rarity.UNCOMMON, 3, Effect.PAIR, 1500),
    FACT_LENS("Truth Lens", "เลนส์ตรวจข่าว", Rarity.COMMON, 1, Effect.CHECK, 1);

    public enum Rarity {
        COMMON(50),
        UNCOMMON(28),
        RARE(15),
        EPIC(6);
        private final int weight;

        Rarity(int weight) {
            this.weight = weight;
        }

        public int weight() {
            return weight;
        }
    }

    public enum Effect {
        ARTICLES,
        ACCESS,
        RELIABILITY,
        GAIN,
        SINGLE,
        DIV3,
        DIV5,
        PAIR,
        CHECK
    }

    private final Text label;
    private final Rarity rarity;
    private final SpecialCurrencyAmount price;
    private final Effect effect;
    private final int amount;
    private final Optional<NewsSourceId> target;

    ShopItem(String en, String th, Rarity rarity, int price, Effect effect, int amount) {
        this(en, th, rarity, price, effect, amount, null);
    }

    ShopItem(
            String en,
            String th,
            Rarity rarity,
            int price,
            Effect effect,
            int amount,
            NewsSourceId source) {
        this.label = new Text(en, th);
        this.rarity = rarity;
        this.price = new SpecialCurrencyAmount(price);
        this.effect = effect;
        this.amount = amount;
        this.target = Optional.ofNullable(source);
        int limit =
                switch (effect) {
                    case ACCESS, ARTICLES -> 2;
                    case RELIABILITY -> 1500;
                    case GAIN -> 2500;
                    case CHECK -> 1;
                    default -> 3000;
                };
        if (price <= 0
                || amount < 1
                || amount > limit
                || (effect == Effect.RELIABILITY || effect == Effect.GAIN) != target.isPresent()) {
            throw new IllegalArgumentException("Invalid item tuning");
        }
    }

    public CharmDefinition.Id id() {
        return new CharmDefinition.Id(name());
    }

    public static Optional<ShopItem> find(CharmDefinition.Id id) {
        return Arrays.stream(values()).filter(item -> item.name().equals(id.value())).findFirst();
    }

    public Text label() {
        return label;
    }

    public SpecialCurrencyAmount price() {
        return price;
    }

    public Rarity rarity() {
        return rarity;
    }

    public Effect effect() {
        return effect;
    }

    public int amount() {
        return amount;
    }

    public Optional<NewsSourceId> target() {
        return target;
    }

    public boolean consumable() {
        return effect == Effect.CHECK;
    }

    public CharmDefinition passive() {
        var category =
                switch (effect) {
                    case ARTICLES, ACCESS -> CharmCategory.INFORMATION;
                    case GAIN, RELIABILITY -> CharmCategory.SOURCE_SPECIFIC;
                    case CHECK ->
                            throw new IllegalStateException(
                                    "Consumable cannot occupy a passive slot");
                    default -> CharmCategory.CONDITIONAL_MULTIPLIER;
                };
        return new CharmDefinition(id(), category, price);
    }

    public Text description() {
        return switch (effect) {
            case ARTICLES ->
                    new Text(
                            "Next edition +"
                                    + amount
                                    + " articles, shared +2 limit within edition capacity.",
                            "ข่าวฉบับถัดไปเพิ่ม "
                                    + amount
                                    + " ชิ้น รวมไม่เกิน 2 และไม่เกินเพดานฉบับ");
            case ACCESS ->
                    new Text(
                            "Access initially locked source #" + amount + " for this run.",
                            "เปิดแหล่งข่าวที่ล็อกตอนเริ่มลำดับ " + amount + " ตลอดเกมนี้");
            case RELIABILITY ->
                    new Text(
                            "Next edition, "
                                    + target.orElseThrow()
                                    + " credibility +"
                                    + amount
                                    + " bps, even if locked. Ceiling 95%.",
                            "ฉบับถัดไปเพิ่มความน่าเชื่อถือ "
                                    + target.orElseThrow()
                                    + " อีก "
                                    + amount
                                    + " จุดฐาน แม้ยังล็อก เพดาน 95%");
            case GAIN ->
                    new Text(
                            "Next edition, "
                                    + target.orElseThrow()
                                    + " magnitude +"
                                    + amount
                                    + " bps relative, even if locked. False reports can amplify losses.",
                            "ฉบับถัดไปขยายผลข่าว "
                                    + target.orElseThrow()
                                    + " อีก "
                                    + amount
                                    + " จุดฐานเทียบกับค่าเดิม แม้ยังล็อก ข่าวเท็จอาจเพิ่มผลขาดทุน");
            case SINGLE -> profit("one holding", "ถือหุ้นตัวเดียว");
            case DIV3 ->
                    profit("3+ holdings, each at most 60%", "ถืออย่างน้อย 3 ตัว ตัวละไม่เกิน 60%");
            case DIV5 -> profit("5 holdings, each at most 30%", "ถือ 5 ตัว ตัวละไม่เกิน 30%");
            case PAIR -> profit("two holdings, each at least 30%", "ถือ 2 ตัว ตัวละอย่างน้อย 30%");
            case CHECK ->
                    new Text(
                            "Check one visible current report during planning. Single use.",
                            "ตรวจข่าวที่เห็นในรอบปัจจุบันหนึ่งชิ้นขณะวางแผน ใช้ครั้งเดียว");
        };
    }

    private Text profit(String en, String th) {
        return new Text(
                "At confirmation, "
                        + en
                        + " adds "
                        + amount
                        + " bps to positive net profit. Combined cap 30%.",
                "เมื่อยืนยัน หาก"
                        + th
                        + " เพิ่มกำไรสุทธิที่เป็นบวก "
                        + amount
                        + " จุดฐาน รวมไม่เกิน 30%");
    }
}
