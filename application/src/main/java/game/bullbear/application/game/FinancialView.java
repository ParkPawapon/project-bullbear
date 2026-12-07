package game.bullbear.application.game;

import static game.bullbear.domain.game.GamePhase.FINISHED;
import static game.bullbear.domain.game.GamePhase.GAME_OVER;
import static game.bullbear.domain.game.GamePhase.PLANNING;
import static game.bullbear.domain.game.GamePhase.POST_RESULT;
import static game.bullbear.domain.game.GamePhase.VICTORY;
import static game.bullbear.domain.game.GameRejection.Reason.INSUFFICIENT_COIN;
import static game.bullbear.domain.game.GameRejection.Reason.NUMERICAL_LIMIT;
import static game.bullbear.domain.game.GameRejection.Reason.PLANNING_RESERVE_REQUIRED;
import static game.bullbear.domain.game.GameRejection.Reason.WRONG_PHASE;

import game.bullbear.domain.economy.EconomyRules;
import game.bullbear.domain.economy.RoundCreditCalculator;
import game.bullbear.domain.game.CoinAmount;
import game.bullbear.domain.game.GamePhase;
import game.bullbear.domain.game.GameRejection;
import game.bullbear.domain.game.GameSnapshot;
import game.bullbear.domain.game.RoundKey;
import game.bullbear.domain.game.SpecialCurrencyAmount;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Immutable player-safe financial projections and read-only deposit previews. */
public final class FinancialView {
    private FinancialView() {}

    public record EntryCredit(
            RoundKey key,
            CoinAmount basisBank,
            CoinAmount interest,
            CoinAmount minimumIncome,
            CoinAmount total,
            boolean capped,
            boolean initialRoundExempt,
            CoinAmount walletAfterCredit) {
        public EntryCredit {
            Objects.requireNonNull(key);
            Objects.requireNonNull(basisBank);
            Objects.requireNonNull(interest);
            Objects.requireNonNull(minimumIncome);
            Objects.requireNonNull(total);
            Objects.requireNonNull(walletAfterCredit);
            if (!total.equals(interest.plus(minimumIncome))) {
                throw new IllegalArgumentException(
                        "Entry credit total must equal interest plus minimum income");
            }
        }
    }

    public record NextCreditEstimate(
            CoinAmount basisBank,
            CoinAmount estimatedInterest,
            CoinAmount estimatedMinimumIncome,
            CoinAmount estimatedTotal,
            boolean capped,
            List<RoundCreditCalculator.TierBreakdown> tiers) {
        public NextCreditEstimate {
            Objects.requireNonNull(basisBank);
            Objects.requireNonNull(estimatedInterest);
            Objects.requireNonNull(estimatedMinimumIncome);
            Objects.requireNonNull(estimatedTotal);
            tiers = List.copyOf(tiers);
            if (!estimatedTotal.equals(estimatedInterest.plus(estimatedMinimumIncome))) {
                throw new IllegalArgumentException(
                        "Estimated credit total must equal interest plus minimum income");
            }
        }
    }

    public record Snapshot(
            RoundKey key,
            GamePhase phase,
            CoinAmount wallet,
            CoinAmount bank,
            CoinAmount lockedStake,
            SpecialCurrencyAmount special,
            CoinAmount stageGoal,
            CoinAmount remainingGoal,
            boolean goalReached,
            int roundsRemainingInStage,
            boolean canDeposit,
            CoinAmount maxDepositAmount,
            Optional<GameRejection.Reason> depositUnavailableReason,
            Optional<EntryCredit> lastEntryCredit,
            Optional<NextCreditEstimate> conditionalNextCredit,
            Optional<InvestmentView.Result> lastSettlement) {
        public Snapshot {
            Objects.requireNonNull(key);
            Objects.requireNonNull(phase);
            Objects.requireNonNull(wallet);
            Objects.requireNonNull(bank);
            Objects.requireNonNull(lockedStake);
            Objects.requireNonNull(special);
            Objects.requireNonNull(stageGoal);
            Objects.requireNonNull(remainingGoal);
            Objects.requireNonNull(maxDepositAmount);
            Objects.requireNonNull(depositUnavailableReason);
            Objects.requireNonNull(lastEntryCredit);
            Objects.requireNonNull(conditionalNextCredit);
            Objects.requireNonNull(lastSettlement);
        }
    }

    public record DepositPreview(
            RoundKey key,
            GamePhase phase,
            CoinAmount proposedAmount,
            boolean allowed,
            Optional<GameRejection.Reason> rejectionReason,
            boolean irreversible,
            CoinAmount resultingWallet,
            CoinAmount resultingBank,
            CoinAmount stageGoal,
            CoinAmount remainingGoalAfterDeposit,
            boolean goalReachedAfterDeposit,
            Optional<NextCreditEstimate> conditionalNextCredit) {
        public DepositPreview {
            Objects.requireNonNull(key);
            Objects.requireNonNull(phase);
            Objects.requireNonNull(proposedAmount);
            Objects.requireNonNull(rejectionReason);
            Objects.requireNonNull(resultingWallet);
            Objects.requireNonNull(resultingBank);
            Objects.requireNonNull(stageGoal);
            Objects.requireNonNull(remainingGoalAfterDeposit);
            Objects.requireNonNull(conditionalNextCredit);
        }
    }

    static CoinAmount goalGap(CoinAmount goal, CoinAmount bank) {
        return goal.compareTo(bank) > 0 ? goal.minus(bank) : CoinAmount.ZERO;
    }

    static Snapshot snapshot(
            GameSnapshot state,
            EconomyRules economy,
            Optional<EntryCredit> lastEntryCredit,
            Optional<InvestmentView.Result> lastSettlement) {
        CoinAmount lockedStake =
                state.commitment().map(c -> c.allocation().total()).orElse(CoinAmount.ZERO);
        CoinAmount maxDeposit = maxDepositAmount(state.phase(), state.wallet(), state.bank());
        boolean canDeposit = maxDeposit.units() > 0;
        Optional<GameRejection.Reason> unavailableReason =
                canDeposit
                        ? Optional.empty()
                        : Optional.of(
                                unavailableDepositReason(
                                        state.phase(), state.wallet(), state.bank()));
        return new Snapshot(
                state.key(),
                state.phase(),
                state.wallet(),
                state.bank(),
                lockedStake,
                state.special(),
                state.goal(),
                goalGap(state.goal(), state.bank()),
                state.bank().compareTo(state.goal()) >= 0,
                roundsRemainingInStage(state.key(), state.phase()),
                canDeposit,
                maxDeposit,
                unavailableReason,
                lastEntryCredit,
                conditionalEstimate(state.phase(), state.bank(), economy),
                lastSettlement);
    }

    static DepositPreview previewDeposit(
            GameSnapshot state, CoinAmount amount, EconomyRules economy) {
        Objects.requireNonNull(state);
        Objects.requireNonNull(amount);
        Objects.requireNonNull(economy);
        if (amount.units() == 0) {
            throw new IllegalArgumentException("Deposit must be positive");
        }
        GamePhase phase = state.phase();
        Optional<GameRejection.Reason> rejection = validateDeposit(state, amount);
        if (rejection.isPresent()) {
            return new DepositPreview(
                    state.key(),
                    phase,
                    amount,
                    false,
                    rejection,
                    true,
                    state.wallet(),
                    state.bank(),
                    state.goal(),
                    goalGap(state.goal(), state.bank()),
                    state.bank().compareTo(state.goal()) >= 0,
                    conditionalEstimate(phase, state.bank(), economy));
        }
        CoinAmount nextWallet = state.wallet().minus(amount);
        CoinAmount nextBank = state.bank().plus(amount);
        return new DepositPreview(
                state.key(),
                phase,
                amount,
                true,
                Optional.empty(),
                true,
                nextWallet,
                nextBank,
                state.goal(),
                goalGap(state.goal(), nextBank),
                nextBank.compareTo(state.goal()) >= 0,
                Optional.of(estimate(nextBank, economy)));
    }

    private static Optional<GameRejection.Reason> validateDeposit(
            GameSnapshot state, CoinAmount amount) {
        if (!state.phase().stableInteraction()) {
            return Optional.of(WRONG_PHASE);
        }
        if (amount.compareTo(state.wallet()) > 0) {
            return Optional.of(INSUFFICIENT_COIN);
        }
        CoinAmount nextWallet = state.wallet().minus(amount);
        if (state.phase() == PLANNING && nextWallet.units() == 0) {
            return Optional.of(PLANNING_RESERVE_REQUIRED);
        }
        try {
            state.bank().plus(amount);
        } catch (ArithmeticException overflow) {
            return Optional.of(NUMERICAL_LIMIT);
        }
        return Optional.empty();
    }

    private static Optional<NextCreditEstimate> conditionalEstimate(
            GamePhase phase, CoinAmount bank, EconomyRules economy) {
        if (phase == VICTORY || phase == GAME_OVER || phase == FINISHED) {
            return Optional.empty();
        }
        return Optional.of(estimate(bank, economy));
    }

    private static NextCreditEstimate estimate(CoinAmount bank, EconomyRules economy) {
        RoundCreditCalculator.Credit credit =
                RoundCreditCalculator.calculateEligible(bank, economy);
        return new NextCreditEstimate(
                bank,
                credit.interest(),
                credit.minimumIncome(),
                credit.total(),
                credit.capped(),
                credit.tiers());
    }

    private static CoinAmount maxDepositAmount(
            GamePhase phase, CoinAmount wallet, CoinAmount bank) {
        long headroom = Long.MAX_VALUE - bank.units();
        if (phase == PLANNING) {
            long spendable = wallet.units() > 1 ? wallet.units() - 1 : 0L;
            return new CoinAmount(Math.min(spendable, headroom));
        }
        if (phase == POST_RESULT) {
            return new CoinAmount(Math.min(wallet.units(), headroom));
        }
        return CoinAmount.ZERO;
    }

    private static GameRejection.Reason unavailableDepositReason(
            GamePhase phase, CoinAmount wallet, CoinAmount bank) {
        if (!phase.stableInteraction()) {
            return WRONG_PHASE;
        }
        if (wallet.units() == 0) {
            return INSUFFICIENT_COIN;
        }
        if (phase == PLANNING && wallet.units() == 1) {
            return PLANNING_RESERVE_REQUIRED;
        }
        return bank.units() == Long.MAX_VALUE ? NUMERICAL_LIMIT : INSUFFICIENT_COIN;
    }

    private static int roundsRemainingInStage(RoundKey key, GamePhase phase) {
        if (phase == VICTORY || phase == GAME_OVER || phase == FINISHED) {
            return 0;
        }
        int remainingFromCurrent = RoundKey.ROUNDS_PER_STAGE - key.round() + 1;
        return phase == POST_RESULT ? remainingFromCurrent - 1 : remainingFromCurrent;
    }
}
