package game.bullbear.application.game;

import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GamePhase;
import game.bullbear.domain.game.GameRules;
import game.bullbear.domain.game.GameSnapshot;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.RunStatistics;
import game.bullbear.domain.game.SpecialCurrencyAmount;
import game.bullbear.domain.game.StageProfile;
import game.bullbear.domain.news.HeadlineCatalog.Language;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

/** Player-safe briefing and progress. Every amount is derived from the active run or its rules. */
public record ProgressionView(
        RoundKey key,
        GamePhase phase,
        Stage stage,
        CoinAmount bank,
        CoinAmount goalGap,
        boolean finalDepositWindow,
        int bestCompletedStage,
        boolean campaignWon,
        boolean nextEndlessStageExceedsLimit,
        Optional<Summary> summary) {

    public record Stage(
            String id,
            int ordinal,
            String difficultyId,
            String profileId,
            int rounds,
            CoinAmount bankGoal,
            String title,
            String briefing) {}

    public enum Outcome {
        CAMPAIGN_VICTORY,
        CAMPAIGN_FINISHED,
        CAMPAIGN_GOAL_MISSED,
        ENDLESS_FINISHED,
        ENDLESS_GOAL_MISSED,
        LIMIT_REACHED
    }

    /** A point-in-time summary at victory or a terminal decision. */
    public record Summary(
            Outcome outcome,
            CoinAmount wallet,
            CoinAmount bank,
            SpecialCurrencyAmount special,
            RunStatistics totals) {}

    static List<Stage> campaign(
            GameRules rules, StageProfile.Schedule schedule, Language language) {
        Objects.requireNonNull(language);
        return IntStream.rangeClosed(1, RoundKey.CAMPAIGN_STAGES)
                .mapToObj(
                        stage ->
                                describe(
                                        stage,
                                        rules.campaignGoals().get(stage - 1),
                                        schedule,
                                        language))
                .toList();
    }

    static ProgressionView from(
            GameSnapshot state,
            RunStatistics totals,
            StageProfile.Schedule schedule,
            Language language,
            boolean nextEndlessStageExceedsLimit) {
        var key = state.key();
        var phase = state.phase();
        int bestCompletedStage = key.stage() - 1;
        if (phase == GamePhase.VICTORY
                || phase == GamePhase.LIMIT_REACHED
                || (phase == GamePhase.FINISHED && !key.endless())) {
            bestCompletedStage = key.stage();
        }
        var gap =
                state.bank().compareTo(state.goal()) >= 0
                        ? CoinAmount.ZERO
                        : state.goal().minus(state.bank());
        return new ProgressionView(
                key,
                phase,
                describe(key.stage(), state.goal(), schedule, language),
                state.bank(),
                gap,
                phase == GamePhase.POST_RESULT && key.round() == RoundKey.ROUNDS_PER_STAGE,
                bestCompletedStage,
                state.campaignWon(),
                nextEndlessStageExceedsLimit,
                outcome(state)
                        .map(
                                outcome ->
                                        new Summary(
                                                outcome,
                                                state.wallet(),
                                                state.bank(),
                                                state.special(),
                                                totals)));
    }

    private static Optional<Outcome> outcome(GameSnapshot state) {
        boolean endless = state.key().endless();
        return switch (state.phase()) {
            case VICTORY -> Optional.of(Outcome.CAMPAIGN_VICTORY);
            case GAME_OVER ->
                    Optional.of(
                            endless ? Outcome.ENDLESS_GOAL_MISSED : Outcome.CAMPAIGN_GOAL_MISSED);
            case FINISHED ->
                    Optional.of(endless ? Outcome.ENDLESS_FINISHED : Outcome.CAMPAIGN_FINISHED);
            case LIMIT_REACHED -> Optional.of(Outcome.LIMIT_REACHED);
            default -> Optional.empty();
        };
    }

    private static Stage describe(
            int ordinal, CoinAmount goal, StageProfile.Schedule schedule, Language language) {
        boolean endless = ordinal > RoundKey.CAMPAIGN_STAGES;
        String title =
                switch (language) {
                    case EN -> (endless ? "Endless stage " : "Stage ") + ordinal;
                    case TH -> (endless ? "ด่านเล่นต่อ " : "ด่าน ") + ordinal;
                };
        String briefing =
                switch (language) {
                    case EN ->
                            "Settle all three rounds. Deposit Coin before closing the stage. Only banked Coin counts.";
                    case TH ->
                            "ลงทุนให้ครบสามรอบและฝาก Coin ก่อนปิดด่าน เฉพาะยอดเงินฝากเท่านั้นที่นับเข้าเป้า";
                };
        var profile = schedule.at(ordinal);
        if (profile != StageProfile.NONE) {
            title += " | " + profile.title().select(language);
            briefing = profile.briefing().select(language) + " " + briefing;
        }
        return new Stage(
                (endless ? "endless-" : "campaign-") + ordinal,
                ordinal,
                "normal",
                profile.id(),
                RoundKey.ROUNDS_PER_STAGE,
                goal,
                title,
                briefing);
    }
}
