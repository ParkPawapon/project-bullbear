package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BankResultBackStackTest {
    @Test
    void replacingTheBankFlowReturnsToItsLauncher() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.ROUND_START);
        flow.open(SceneId.BANK);
        flow.open(SceneId.BANK_CONFIRM);
        flow.back();
        flow.replace(SceneId.BANK_DONE);
        assertEquals(SceneId.ROUND_START, flow.back());
    }
}
