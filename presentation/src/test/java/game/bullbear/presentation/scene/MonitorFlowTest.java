package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MonitorFlowTest {
    @Test
    void theNewContractQuestionStepsBackToTheTerminalThenTheDesk() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.MONITOR);
        flow.open(SceneId.NEW_CONTRACT);
        assertEquals(SceneId.MONITOR, flow.back());
        assertEquals(SceneId.DESK, flow.back());
    }

    @Test
    void variantsNameTheirParentFrame() {
        assertEquals("02a", SceneId.NEW_CONTRACT.frame());
        assertEquals("02", SceneId.MONITOR.frame());
    }
}
