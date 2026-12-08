package game.bullbear.desktop;

import static game.bullbear.domain.news.HeadlineCatalog.Language.EN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import game.bullbear.domain.game.RunId;
import org.junit.jupiter.api.Test;

class DesktopCampaignTest {
    @Test
    void launcherWiresNormalRulesAndTheRealShopWithoutAWindow() {
        var campaign = DesktopLauncher.campaign(77);
        var itinerary = campaign.campaignStages(EN);
        assertEquals(7, itinerary.size());
        assertEquals("information-war", itinerary.get(1).profileId());
        assertEquals("final-bell", itinerary.getLast().profileId());
        assertEquals(2300, itinerary.getLast().bankGoal().units());

        var started = campaign.start(new RunId(1));
        assertEquals(1000, started.wallet().units());
        assertEquals(0, started.special().units());
        campaign.openRound(started.key());
        assertTrue(campaign.current(EN).planningNews().isPresent());
        assertEquals(3, campaign.charmShop(EN).slots().size());
    }

    @Test
    void preservesTheOriginalPreviewAsAnExplicitLaunchMode() {
        assertEquals(LauncherOptions.PREVIEW, LauncherOptions.parse(new String[] {"--preview"}));
    }
}
