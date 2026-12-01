package game.bullbear.domain.news;

import game.bullbear.domain.game.GameCatalog.SourceDefinition;
import game.bullbear.domain.game.NewsClaim.Polarity;
import game.bullbear.domain.market.MarketRules;
import game.bullbear.domain.market.MarketTuning;
import game.bullbear.domain.news.HeadlineCatalog.Category;
import game.bullbear.domain.news.HeadlineCatalog.EventTopic;
import game.bullbear.domain.news.HeadlineCatalog.Pattern;
import game.bullbear.domain.news.HeadlineCatalog.Text;
import game.bullbear.domain.stock.StockId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Provisional offline content and fictional source calibration. */
public final class NewsTuning {
    private static final Set<StockId> ALL = Set.copyOf(MarketRules.STOCKS);
    private static final NewsRules PROVISIONAL =
            new NewsRules(
                    "phase04-v1",
                    new NewsRules.Settings(3, 6, 2500, 2000, 21),
                    List.of(
                            source(NewsSourceId.A, "Ledger Wire", "เลดเจอร์ไวร์", 9000, 350, 24),
                            source(NewsSourceId.B, "Market Desk", "มาร์เก็ตเดสก์", 7600, 600, 23),
                            source(
                                    NewsSourceId.C,
                                    "Rumor Circuit",
                                    "รูเมอร์เซอร์กิต",
                                    5600,
                                    1050,
                                    20),
                            source(NewsSourceId.D, "Sector Brief", "เซกเตอร์บรีฟ", 8200, 650, 18),
                            source(NewsSourceId.E, "Signal Vault", "ซิกแนลวอลต์", 6800, 900, 15)),
                    List.of(
                            new NewsRules.Severity("routine", 750, 25),
                                    new NewsRules.Severity("normal", 1000, 50),
                            new NewsRules.Severity("significant", 1250, 20),
                                    new NewsRules.Severity("breaking", 1500, 5)),
                    catalog(
                            List.of(
                                    pattern(
                                            "earn-above",
                                            Category.EARNINGS,
                                            Polarity.POSITIVE,
                                            "earn-above",
                                            ALL,
                                            "{company} reports quarterly results above expectations",
                                            "{company} รายงานผลประกอบการไตรมาสสูงกว่าที่คาด"),
                                    pattern(
                                            "earn-miss",
                                            Category.EARNINGS,
                                            Polarity.NEGATIVE,
                                            "earn-miss",
                                            ALL,
                                            "{company} misses its quarterly profit target",
                                            "{company} รายงานกำไรไตรมาสต่ำกว่าเป้าหมาย"),
                                    pattern(
                                            "guidance-up",
                                            Category.EARNINGS,
                                            Polarity.POSITIVE,
                                            "guidance-up",
                                            ALL,
                                            "{company} raises its operating outlook for next quarter",
                                            "{company} ปรับเพิ่มคาดการณ์ผลการดำเนินงานไตรมาสหน้า"),
                                    pattern(
                                            "guidance-down",
                                            Category.EARNINGS,
                                            Polarity.NEGATIVE,
                                            "guidance-down",
                                            ALL,
                                            "{company} lowers its operating outlook as costs rise",
                                            "{company} ปรับลดคาดการณ์ผลการดำเนินงานท่ามกลางต้นทุนที่เพิ่มขึ้น"),
                                    pattern(
                                            "cashflow-up",
                                            Category.CORPORATE,
                                            Polarity.POSITIVE,
                                            "cashflow-up",
                                            ALL,
                                            "Reports point to stronger operating cash flow at {company}",
                                            "มีรายงานว่ากระแสเงินสดจากการดำเนินงานของ {company} แข็งแกร่งขึ้น"),
                                    pattern(
                                            "cashflow-down",
                                            Category.CORPORATE,
                                            Polarity.NEGATIVE,
                                            "cashflow-down",
                                            ALL,
                                            "Reports raise concerns over cash flow at {company}",
                                            "รายงานระบุข้อกังวลเกี่ยวกับกระแสเงินสดของ {company}"),
                                    pattern(
                                            "expand",
                                            Category.CORPORATE,
                                            Polarity.POSITIVE,
                                            "expand",
                                            ALL,
                                            "{company} announces plans to expand operating capacity",
                                            "{company} ประกาศแผนขยายกำลังดำเนินงาน"),
                                    pattern(
                                            "postpone",
                                            Category.CORPORATE,
                                            Polarity.NEGATIVE,
                                            "postpone",
                                            ALL,
                                            "{company} reportedly postpones a planned expansion",
                                            "มีรายงานว่า {company} ชะลอแผนขยายกิจการ"),
                                    pattern(
                                            "orders-up",
                                            Category.PRODUCT,
                                            Polarity.POSITIVE,
                                            "orders-up",
                                            ALL,
                                            "Early orders for {company}'s new offering exceed estimates",
                                            "ยอดสั่งซื้อสินค้าหรือบริการใหม่ของ {company} ช่วงแรกสูงกว่าประมาณการ"),
                                    pattern(
                                            "launch-delay",
                                            Category.PRODUCT,
                                            Polarity.NEGATIVE,
                                            "launch-delay",
                                            ALL,
                                            "{company} reportedly delays a planned launch",
                                            "มีรายงานว่า {company} เลื่อนกำหนดเปิดตัวสินค้าหรือบริการ"),
                                    pattern(
                                            "approval",
                                            Category.REGULATION,
                                            Polarity.POSITIVE,
                                            "approval",
                                            ALL,
                                            "{company} reportedly receives a key regulatory approval",
                                            "มีรายงานว่า {company} ได้รับอนุมัติด้านกฎระเบียบที่สำคัญ"),
                                    pattern(
                                            "review",
                                            Category.REGULATION,
                                            Polarity.NEGATIVE,
                                            "review",
                                            ALL,
                                            "A regulatory review may delay an expansion at {company}",
                                            "การทบทวนด้านกฎระเบียบอาจทำให้แผนขยายกิจการของ {company} ล่าช้า"),
                                    pattern(
                                            "input-cost",
                                            Category.SECTOR,
                                            Polarity.POSITIVE,
                                            "input-cost",
                                            ALL,
                                            "Lower input costs may support margins at {company}",
                                            "ต้นทุนปัจจัยการผลิตที่ลดลงอาจช่วยเพิ่มอัตรากำไรของ {company}"),
                                    pattern(
                                            "distribution-expense",
                                            Category.SECTOR,
                                            Polarity.NEGATIVE,
                                            "distribution-expense",
                                            ALL,
                                            "Distribution expenses reportedly rise at {company}",
                                            "มีรายงานว่าค่าใช้จ่ายด้านการจัดจำหน่ายของ {company} เพิ่มขึ้น"),
                                    pattern(
                                            "supply-recover",
                                            Category.SECTOR,
                                            Polarity.POSITIVE,
                                            "supply-recover",
                                            ALL,
                                            "Supply conditions reportedly improve for {company}",
                                            "มีรายงานว่าสถานการณ์ด้านการจัดหาของ {company} ดีขึ้น"),
                                    pattern(
                                            "supply-disrupt",
                                            Category.CRISIS,
                                            Polarity.NEGATIVE,
                                            "supply-disrupt",
                                            ALL,
                                            "Reports suggest a supply disruption affecting {company}",
                                            "มีรายงานปัญหาการจัดหาที่ส่งผลต่อ {company}"),
                                    pattern(
                                            "analyst-up",
                                            Category.OPINION,
                                            Polarity.POSITIVE,
                                            "analyst-up",
                                            ALL,
                                            "Analysts revise their outlook for {company} upward",
                                            "นักวิเคราะห์ปรับเพิ่มคาดการณ์แนวโน้มของ {company}"),
                                    pattern(
                                            "analyst-down",
                                            Category.OPINION,
                                            Polarity.NEGATIVE,
                                            "analyst-down",
                                            ALL,
                                            "Analysts warn of weaker growth prospects at {company}",
                                            "นักวิเคราะห์เตือนว่าแนวโน้มการเติบโตของ {company} อาจอ่อนแอลง"),
                                    pattern(
                                            "partner",
                                            Category.RUMOR,
                                            Polarity.POSITIVE,
                                            "partner",
                                            ALL,
                                            "Unconfirmed reports link {company} to a possible new partner",
                                            "มีรายงานที่ยังไม่ยืนยันว่า {company} อาจมีพันธมิตรใหม่"),
                                    pattern(
                                            "partner-stall",
                                            Category.RUMOR,
                                            Polarity.NEGATIVE,
                                            "partner-stall",
                                            ALL,
                                            "Rumors suggest partnership talks at {company} have stalled",
                                            "มีกระแสข่าวว่าการเจรจาพันธมิตรของ {company} หยุดชะงัก"),
                                    pattern(
                                            "contingency",
                                            Category.CRISIS,
                                            Polarity.POSITIVE,
                                            "contingency",
                                            ALL,
                                            "Reports suggest {company} restored service after an outage",
                                            "มีรายงานว่า {company} กลับมาให้บริการได้หลังเกิดเหตุขัดข้อง"),
                                    pattern(
                                            "outage",
                                            Category.CRISIS,
                                            Polarity.NEGATIVE,
                                            "outage",
                                            ALL,
                                            "Reports suggest an unexpected service outage at {company}",
                                            "มีรายงานว่าบริการของ {company} ขัดข้องกะทันหัน"),
                                    pattern(
                                            "compliance-clear",
                                            Category.REGULATION,
                                            Polarity.POSITIVE,
                                            "compliance-clear",
                                            ALL,
                                            "A report suggests {company} addressed an earlier compliance concern",
                                            "รายงานระบุว่า {company} อาจแก้ไขข้อกังวลด้านการปฏิบัติตามกฎก่อนหน้านี้แล้ว"),
                                    pattern(
                                            "audit",
                                            Category.REGULATION,
                                            Polarity.NEGATIVE,
                                            "audit",
                                            ALL,
                                            "A report raises a new compliance concern at {company}",
                                            "รายงานระบุข้อกังวลใหม่ด้านการปฏิบัติตามกฎของ {company}"),
                                    pattern(
                                            "pilot-progress",
                                            Category.PRODUCT,
                                            Polarity.POSITIVE,
                                            "pilot-progress",
                                            Set.of(StockId.GROWTH, StockId.WILDCARD),
                                            "{company} reports progress toward a research milestone",
                                            "{company} รายงานความก้าวหน้าของงานวิจัยในช่วงสำคัญ"),
                                    pattern(
                                            "prototype-fail",
                                            Category.PRODUCT,
                                            Polarity.NEGATIVE,
                                            "prototype-fail",
                                            Set.of(StockId.GROWTH, StockId.WILDCARD),
                                            "{company}'s prototype reportedly fails a key test",
                                            "มีรายงานว่าต้นแบบของ {company} ไม่ผ่านการทดสอบสำคัญ"),
                                    pattern(
                                            "output",
                                            Category.SECTOR,
                                            Polarity.POSITIVE,
                                            "output",
                                            Set.of(StockId.VOLATILE),
                                            "{company} expects higher output from an upgraded facility",
                                            "{company} คาดว่ากำลังผลิตจะเพิ่มขึ้นจากการปรับปรุงโรงงาน"),
                                    pattern(
                                            "maintenance",
                                            Category.SECTOR,
                                            Polarity.NEGATIVE,
                                            "maintenance",
                                            Set.of(StockId.VOLATILE),
                                            "Higher maintenance costs may squeeze margins at {company}",
                                            "ค่าซ่อมบำรุงที่สูงขึ้นอาจกดดันอัตรากำไรของ {company}"),
                                    pattern(
                                            "credit-quality",
                                            Category.SECTOR,
                                            Polarity.POSITIVE,
                                            "credit-quality",
                                            Set.of(StockId.FOLLOWER),
                                            "{company} reports better loan quality",
                                            "{company} รายงานว่าคุณภาพสินเชื่อปรับตัวดีขึ้น"),
                                    pattern(
                                            "credit-loss",
                                            Category.SECTOR,
                                            Polarity.NEGATIVE,
                                            "credit-loss",
                                            Set.of(StockId.FOLLOWER),
                                            "Reports point to rising credit losses at {company}",
                                            "มีรายงานว่าผลขาดทุนด้านเครดิตของ {company} เพิ่มขึ้น"),
                                    pattern(
                                            "consumer-demand",
                                            Category.SECTOR,
                                            Polarity.POSITIVE,
                                            "consumer-demand",
                                            Set.of(StockId.STABLE),
                                            "Demand for {company}'s everyday goods holds up",
                                            "ความต้องการสินค้าประจำวันของ {company} ยังทรงตัวดี"),
                                    pattern(
                                            "consumer-orders",
                                            Category.SECTOR,
                                            Polarity.NEGATIVE,
                                            "consumer-orders",
                                            Set.of(StockId.STABLE),
                                            "Retail orders for {company}'s goods reportedly weaken",
                                            "มีรายงานว่ายอดสั่งซื้อสินค้าของ {company} จากร้านค้าปลีกอ่อนตัวลง"),
                                    pattern(
                                            "pilot-yes",
                                            Category.MILESTONE,
                                            Polarity.POSITIVE,
                                            "spring-pilot",
                                            ALL,
                                            "Outlet reports that {company}'s spring pilot received approval",
                                            "สำนักข่าวรายงานว่าโครงการนำร่องฤดูใบไม้ผลิของ {company} ได้รับอนุมัติ"),
                                    pattern(
                                            "pilot-no",
                                            Category.MILESTONE,
                                            Polarity.NEGATIVE,
                                            "spring-pilot",
                                            ALL,
                                            "Outlet reports that {company}'s spring pilot did not receive approval",
                                            "สำนักข่าวรายงานว่าโครงการนำร่องฤดูใบไม้ผลิของ {company} ไม่ได้รับอนุมัติ"),
                                    pattern(
                                            "contract-yes",
                                            Category.MILESTONE,
                                            Polarity.POSITIVE,
                                            "aurora-contract",
                                            ALL,
                                            "Outlet reports that {company} signed the Aurora supply contract",
                                            "สำนักข่าวรายงานว่า {company} ลงนามในสัญญาจัดหาโครงการออโรราแล้ว"),
                                    pattern(
                                            "contract-no",
                                            Category.MILESTONE,
                                            Polarity.NEGATIVE,
                                            "aurora-contract",
                                            ALL,
                                            "Outlet reports that {company} did not sign the Aurora supply contract",
                                            "สำนักข่าวรายงานว่า {company} ไม่ได้ลงนามในสัญญาจัดหาโครงการออโรรา")),
                            Map.ofEntries(
                                    Map.entry(
                                            "RATE_TIGHTENING",
                                            new Text(
                                                    "tighter borrowing conditions",
                                                    "ภาวะสินเชื่อที่ตึงตัวขึ้น")),
                                    Map.entry(
                                            "RATE_EASING",
                                            new Text(
                                                    "easier borrowing conditions",
                                                    "ภาวะสินเชื่อที่ผ่อนคลายลง")),
                                    Map.entry(
                                            "TECH_BREAKTHROUGH",
                                            new Text(
                                                    "a technology breakthrough",
                                                    "ความก้าวหน้าทางเทคโนโลยีครั้งสำคัญ")),
                                    Map.entry(
                                            "TECH_SETBACK",
                                            new Text(
                                                    "a technology setback",
                                                    "อุปสรรคด้านเทคโนโลยี")),
                                    Map.entry(
                                            "ENERGY_SUPPLY_TIGHT",
                                            new Text(
                                                    "tighter supply supporting energy prices",
                                                    "อุปทานตึงตัวหนุนราคาพลังงาน")),
                                    Map.entry(
                                            "ENERGY_DEMAND_DROP",
                                            new Text(
                                                    "weaker energy demand",
                                                    "ความต้องการพลังงานที่ลดลง")),
                                    Map.entry(
                                            "CREDIT_STRESS",
                                            new Text(
                                                    "a rise in credit stress",
                                                    "ความตึงเครียดด้านสินเชื่อที่เพิ่มขึ้น")),
                                    Map.entry(
                                            "CREDIT_RECOVERY",
                                            new Text(
                                                    "improving credit conditions",
                                                    "ภาวะสินเชื่อที่ดีขึ้น")),
                                    Map.entry(
                                            "CONSUMER_RESILIENCE",
                                            new Text(
                                                    "resilient consumer demand",
                                                    "ความต้องการของผู้บริโภคที่ยังแข็งแกร่ง")),
                                    Map.entry(
                                            "CONSUMER_DISRUPTION",
                                            new Text(
                                                    "disrupted consumer demand",
                                                    "ภาวะความต้องการของผู้บริโภคที่สะดุด")),
                                    Map.entry(
                                            "SPECULATIVE_SURGE",
                                            new Text(
                                                    "a surge in speculative demand",
                                                    "ความต้องการเก็งกำไรที่เพิ่มขึ้นรวดเร็ว")),
                                    Map.entry(
                                            "SPECULATIVE_UNWIND",
                                            new Text(
                                                    "a reversal in speculative demand",
                                                    "แรงเก็งกำไรที่กลับทิศ")),
                                    Map.entry(
                                            "SUPPLY_CHAIN_STRESS",
                                            new Text(
                                                    "supply-chain strain",
                                                    "ความตึงตัวของห่วงโซ่อุปทาน")),
                                    Map.entry(
                                            "PRODUCTIVITY_UPLIFT",
                                            new Text("improved productivity", "ผลิตภาพที่ดีขึ้น")),
                                    Map.entry(
                                            "MARKET_PANIC",
                                            new Text(
                                                    "a broad flight from risk",
                                                    "การลดความเสี่ยงทั่วตลาด")),
                                    Map.entry(
                                            "MARKET_RELIEF",
                                            new Text(
                                                    "a broad recovery in market confidence",
                                                    "ความเชื่อมั่นที่ฟื้นตัวทั่วตลาด")))));

    private NewsTuning() {}

    public static NewsRules provisional() {
        return PROVISIONAL;
    }

    private static HeadlineCatalog catalog(List<Pattern> patterns, Map<String, Text> topics) {
        var events = new LinkedHashMap<String, EventTopic>();
        for (var definition : MarketTuning.provisional().events()) {
            Text text = topics.get(definition.id());
            if (text != null) {
                Polarity direction =
                        definition.shockBps() > 0 ? Polarity.POSITIVE : Polarity.NEGATIVE;
                events.put(definition.id(), new EventTopic(direction, definition.targets(), text));
            }
        }
        if (!events.keySet().equals(topics.keySet())) {
            throw new IllegalArgumentException(
                    "A news event topic is missing its market definition");
        }
        return new HeadlineCatalog(patterns, events);
    }

    private static NewsRules.Source source(
            NewsSourceId id, String en, String th, int credibility, int impact, int weight) {
        return new NewsRules.Source(
                new SourceDefinition(id, credibility, impact), new Text(en, th), weight);
    }

    private static Pattern pattern(
            String id,
            Category category,
            Polarity direction,
            String proposition,
            Set<StockId> targets,
            String en,
            String th) {
        return new Pattern(id, category, direction, targets, proposition, new Text(en, th));
    }
}
