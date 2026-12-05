package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ContractDialogHistoryTest {
    @Test
    void cancelReturnsToMonitorAndBackThenReturnsHome() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.MONITOR);
        flow.open(SceneId.NEW_CONTRACT);
        assertEquals(SceneId.MONITOR, flow.back());
        assertEquals(SceneId.DESK, flow.back());
    }
}
