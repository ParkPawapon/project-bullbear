package game.bullbear.domain.game;

import game.bullbear.domain.news.HeadlineCatalog.Text;
import java.util.List;

/** Public, frozen preparation pressure. No profile changes payout, bank or authorization. */
public enum StageProfile {
    NONE("neutral", "Stage", "ด่าน", "", "", 0, 1000, 0, 0, 0),
    OPENING(
            "opening-bell",
            "Opening Bell",
            "ระฆังเปิดตลาด",
            "Markets follow their normal rules.",
            "ตลาดใช้กติกาปกติ",
            0,
            1000,
            0,
            0,
            0),
    INFORMATION(
            "information-war",
            "Information War",
            "สงครามข่าวสาร",
            "Related reports are more common. Compare conflicting signals.",
            "มีรายงานต่อเนื่องบ่อยขึ้น ควรเทียบข่าวที่ให้สัญญาณสวนกัน",
            1200,
            1000,
            0,
            0,
            0),
    VOLATILITY(
            "volatility-trap",
            "The Volatility Trap",
            "กับดักความผันผวน",
            "Individual stocks can swing more widely.",
            "ความผันผวนเฉพาะตัวของหุ้นสูงขึ้น",
            0,
            1200,
            0,
            0,
            0),
    SILENCE(
            "silent-market",
            "The Silent Market",
            "ตลาดไร้เสียง",
            "One fewer base report when above the normal minimum. Source access and bonuses still apply.",
            "ข่าวพื้นฐานลดลงหนึ่งชิ้นเมื่อเกินขั้นต่ำ สิทธิ์เข้าถึงและโบนัสยังใช้ได้",
            0,
            1000,
            1,
            0,
            0),
    CREDIT(
            "credit-crisis",
            "Credit Crisis",
            "วิกฤตสินเชื่อ",
            "The market has a modest downward drift. Individual prices may still rise.",
            "ตลาดมีแรงกดลงเล็กน้อย หุ้นแต่ละตัวยังมีโอกาสขึ้น",
            0,
            1000,
            0,
            -45,
            0),
    SWAN(
            "black-swan",
            "Black Swan",
            "หงส์ดำ",
            "An adverse market event is more likely. A shock is never guaranteed.",
            "เหตุการณ์ลบมีโอกาสเกิดมากขึ้น แต่ยังอาจไม่เกิดในรอบนี้",
            0,
            1000,
            0,
            0,
            400),
    FINAL(
            "final-bell",
            "The Final Bell",
            "ระฆังปิดเกม",
            "Related reports appear more often and individual stocks swing more widely.",
            "รายงานต่อเนื่องพบได้บ่อยขึ้นและหุ้นแต่ละตัวผันผวนมากขึ้น",
            650,
            1100,
            0,
            0,
            0);

    private static final List<StageProfile> CAMPAIGN =
            List.of(OPENING, INFORMATION, VOLATILITY, SILENCE, CREDIT, SWAN, FINAL);
    private static final List<StageProfile> ENDLESS =
            List.of(INFORMATION, VOLATILITY, SILENCE, CREDIT, SWAN, FINAL);

    private final String id;
    private final Text title;
    private final Text briefing;
    private final int relatedBonusBps;
    private final int ownNoisePermille;
    private final int fewerBaseReports;
    private final int driftAdjustmentBps;
    private final int adverseEventBonusBps;

    StageProfile(
            String id,
            String enTitle,
            String thTitle,
            String enBriefing,
            String thBriefing,
            int relatedBonusBps,
            int ownNoisePermille,
            int fewerBaseReports,
            int driftAdjustmentBps,
            int adverseEventBonusBps) {
        this.id = id;
        title = new Text(enTitle, thTitle);
        briefing =
                new Text(
                        enBriefing.isBlank() ? enTitle : enBriefing,
                        thBriefing.isBlank() ? thTitle : thBriefing);
        this.relatedBonusBps = relatedBonusBps;
        this.ownNoisePermille = ownNoisePermille;
        this.fewerBaseReports = fewerBaseReports;
        this.driftAdjustmentBps = driftAdjustmentBps;
        this.adverseEventBonusBps = adverseEventBonusBps;
    }

    public enum Schedule {
        BASELINE,
        NORMAL;

        public int endlessCycleLength() {
            return this == BASELINE ? 1 : ENDLESS.size();
        }

        public StageProfile at(int stage) {
            if (stage < 1) {
                throw new IllegalArgumentException("Stage ordinal must be positive");
            }
            if (this == BASELINE) {
                return NONE;
            }
            return stage <= RoundKey.CAMPAIGN_STAGES
                    ? CAMPAIGN.get(stage - 1)
                    : ENDLESS.get((stage - RoundKey.CAMPAIGN_STAGES - 1) % ENDLESS.size());
        }
    }

    public String id() {
        return id;
    }

    public Text title() {
        return title;
    }

    public Text briefing() {
        return briefing;
    }

    public int relatedBonusBps() {
        return relatedBonusBps;
    }

    public int ownNoisePermille() {
        return ownNoisePermille;
    }

    public int fewerBaseReports() {
        return fewerBaseReports;
    }

    public int driftAdjustmentBps() {
        return driftAdjustmentBps;
    }

    public int adverseEventBonusBps() {
        return adverseEventBonusBps;
    }
}
