package game.bullbear.presentation.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DepositFlowTest {
    @Test
    void afterBankingDoneReturnsToWhereTheBankWasOpened() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.RESULT);
        flow.open(SceneId.BANK);
        flow.open(SceneId.BANK_CONFIRM);
        // BANK IT leaves the question and shows the logged deposit in place of the bank.
        flow.back();
        flow.replace(SceneId.BANK_DONE);
        assertEquals(SceneId.RESULT, flow.back());
    }

    @Test
    void anotherDepositReopensTheBankInPlace() {
        var flow = new SceneFlow(SceneId.DESK);
        flow.open(SceneId.RESULT);
        flow.open(SceneId.BANK_DONE);
        flow.replace(SceneId.BANK);
        assertEquals(SceneId.RESULT, flow.back());
        assertEquals("13b", SceneId.BANK_DONE.frame());
    }
}
