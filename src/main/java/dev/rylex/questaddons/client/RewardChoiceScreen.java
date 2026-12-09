package dev.rylex.questaddons.client;

import dev.ftb.mods.ftblibrary.client.gui.input.Key;
import dev.ftb.mods.ftblibrary.client.gui.input.MouseButton;
import dev.ftb.mods.ftblibrary.client.gui.screens.AbstractButtonListScreen;
import dev.ftb.mods.ftblibrary.client.gui.theme.Theme;
import dev.ftb.mods.ftblibrary.client.gui.widget.Panel;
import dev.ftb.mods.ftblibrary.client.gui.widget.SimpleTextButton;
import dev.ftb.mods.ftblibrary.client.util.PositionedIngredient;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.gui.FTBQuestsTheme;
import dev.ftb.mods.ftbquests.quest.loot.RewardTable;
import dev.ftb.mods.ftbquests.quest.loot.WeightedReward;
import dev.rylex.questaddons.net.ClaimRewardChoice;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class RewardChoiceScreen extends AbstractButtonListScreen {
    private final RewardTable table;

    public RewardChoiceScreen(RewardTable table) {
        this.table = table;
        setTitle(Component.translatable("questaddons.reward_choice.title"));
        setBorder(1, 1, 1);
        showBottomPanel(false);
        showCloseButton(true);
    }

    @Override
    public void addButtons(Panel panel) {
        table.getWeightedRewards().forEach(reward -> panel.add(new ChoiceButton(panel, reward)));
    }

    @Override
    public Theme getTheme() {
        return FTBQuestsTheme.INSTANCE;
    }

    @Override
    protected void doCancel() {
        closeGui();
        RewardChoiceClient.remind();
    }

    @Override
    public void onBack() {
        doCancel();
    }

    @Override
    public boolean onClosedByKey(Key key) {
        boolean closes = super.onClosedByKey(key);
        if (closes) {
            RewardChoiceClient.remind();
        }
        return closes;
    }

    @Override
    protected void doAccept() {
        closeGui();
    }

    private void choose(WeightedReward reward) {
        closeGui();
        ClientPacketDistributor.sendToServer(new ClaimRewardChoice(table.id, reward.getReward().id));
    }

    private final class ChoiceButton extends SimpleTextButton {
        private final WeightedReward reward;

        private ChoiceButton(Panel panel, WeightedReward reward) {
            super(panel, reward.getReward().getTitle(), reward.getReward().getIcon());
            this.reward = reward;
        }

        @Override
        public void addMouseOverText(TooltipList list) {
            super.addMouseOverText(list);
            reward.getReward().addMouseOverText(list);
        }

        @Override
        public void onClicked(MouseButton button) {
            playClickSound();
            choose(reward);
        }

        @Override
        public Optional<PositionedIngredient> getIngredientUnderMouse() {
            return PositionedIngredient.of(reward.getReward().getIngredient(this), this);
        }
    }
}
