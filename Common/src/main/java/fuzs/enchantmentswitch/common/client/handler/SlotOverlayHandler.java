package fuzs.enchantmentswitch.common.client.handler;

import com.mojang.blaze3d.platform.InputConstants;
import fuzs.enchantmentswitch.common.EnchantmentSwitch;
import fuzs.enchantmentswitch.common.client.EnchantmentSwitchClient;
import fuzs.enchantmentswitch.common.client.gui.screens.inventory.EditEnchantmentsScreen;
import fuzs.enchantmentswitch.common.config.ClientConfig;
import fuzs.puzzleslib.common.api.event.v1.core.EventResult;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.NonNullList;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class SlotOverlayHandler {
    public static final int MAX_TRIGGER_TIME = 72_000;

    private static int triggerTime, lastTriggerTime;
    @Nullable
    private static Slot hoveredSlot;

    public static EventResult onRenderTooltip(GuiGraphicsExtractor guiGraphics, Font font, int mouseX, int mouseY, List<ClientTooltipComponent> components, ClientTooltipPositioner positioner) {
        if (triggerTime > 0.0F && Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> screen) {
            SlotWidget hoveredSlotWidget = screen.getHoveredSlot();
            if (hoveredSlot != null && hoveredSlot.hasItem() && hoveredSlotWidget != null
                    && hoveredSlotWidget.slot() == hoveredSlot && screen.getMenu().getCarried().isEmpty()) {
                return EventResult.INTERRUPT;
            }
        }

        return EventResult.PASS;
    }

    public static void renderGuiLayer(GuiGraphicsExtractor guiGraphics) {
        Player player = Minecraft.getInstance().gui.hud.getCameraPlayer();
        if (player != null && hoveredSlot != null) {
            float partialTick = guiGraphics.deltaTracker().getGameTimeDeltaPartialTick(false);
            if (getNormalizedTriggerTime(partialTick) > 0.0F) {
                int selectedSlot = unwrapSlot(hoveredSlot).getContainerSlot();
                int posX = guiGraphics.guiWidth() / 2 - 90 + selectedSlot * 20 + 2;
                int posY = guiGraphics.guiHeight() - 16 - 3;
                renderSlotOverlay(guiGraphics, posX, posY, partialTick);
            }
        }
    }

    public static void onAfterExtract(AbstractContainerScreen<?> screen, GuiGraphicsExtractor guiGraphics) {
        float partialTick = guiGraphics.deltaTracker().getGameTimeDeltaPartialTick(false);
        if (hoveredSlot != null && getNormalizedTriggerTime(partialTick) > 0.0F) {
            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate(screen.leftPos, screen.topPos);
            renderSlotOverlay(guiGraphics, hoveredSlot.x, hoveredSlot.y, partialTick);
            guiGraphics.pose().popMatrix();
        }
    }

    private static void renderSlotOverlay(GuiGraphicsExtractor guiGraphics, int posX, int posY, float partialTick) {
        float animationProgress = Math.clamp(getNormalizedTriggerTime(partialTick), 0.0F, 1.0F);
        // color kindly stolen from Bedrockify mod's slot highlight :P
        guiGraphics.fill(posX, posY + Mth.floor(16.0F * (1.0F - animationProgress)), posX + 16, posY + 16, 0X8955BA00);
    }

    private static float getNormalizedTriggerTime(float partialTick) {
        return Mth.lerp(partialTick, normalizeTriggerTime(lastTriggerTime), normalizeTriggerTime(triggerTime));
    }

    private static float normalizeTriggerTime(int triggerTime) {
        return Math.clamp(
                triggerTime / (float) EnchantmentSwitch.CONFIG.get(ClientConfig.class).openEnchantmentsEditorTicks,
                0.0F,
                1.0F);
    }

    public static void onEndClientTick(Minecraft minecraft) {
        if (minecraft.player != null) {
            lastTriggerTime = triggerTime;
            if (isKeyDown(EnchantmentSwitchClient.EDIT_ENCHANTMENTS_KEY_MAPPING) && !EnchantmentSwitch.CONFIG.get(
                    ClientConfig.class).openEditorInstantly()) {
                Slot slot = getHoveredSlot(minecraft.gui.screen(), minecraft.player);
                resetTriggerValues(slot);
                if (isValidSlot(slot, minecraft.player)) {
                    incrementTriggerTime(minecraft, slot);
                }
            } else {
                resetTriggerValues(null);
            }
        }
    }

    private static void resetTriggerValues(@Nullable Slot slot) {
        // reset trigger time only when the hovered slot changes
        if (hoveredSlot != slot) {
            triggerTime = 0;
            hoveredSlot = slot;
        }
    }

    private static @Nullable Slot getHoveredSlot(@Nullable Screen screen, Player player) {
        if (screen instanceof AbstractContainerScreen<?> abstractContainerScreen) {
            if (abstractContainerScreen.getMenu().getCarried().isEmpty()) {
                SlotWidget hoveredSlotWidget = abstractContainerScreen.getHoveredSlot();
                return hoveredSlotWidget != null ? hoveredSlotWidget.slot() : null;
            }
        } else if (screen == null) {
            NonNullList<Slot> slots = player.inventoryMenu.slots;
            for (int i = slots.size() - 1; i >= 0; i--) {
                if (slots.get(i).getContainerSlot() == player.getInventory().getSelectedSlot()) {
                    return slots.get(i);
                }
            }
        }

        return null;
    }

    private static boolean isValidSlot(@Nullable Slot slot, Player player) {
        if (slot != null && slot.allowModification(player)) {
            ItemStack itemStack = slot.getItem();
            return itemStack.isEnchanted();
        } else {
            return false;
        }
    }

    private static void incrementTriggerTime(Minecraft minecraft, Slot slot) {
        // just make sure we only trigger once when the max time is reached, then set to some arbitrary value, so we do not trigger again
        if (triggerTime < MAX_TRIGGER_TIME
                && ++triggerTime >= EnchantmentSwitch.CONFIG.get(ClientConfig.class).openEnchantmentsEditorTicks) {
            executeTriggerAction(minecraft, slot);
            triggerTime = MAX_TRIGGER_TIME;
        }
    }

    public static void executeTriggerAction(Minecraft minecraft) {
        if (EnchantmentSwitch.CONFIG.get(ClientConfig.class).openEditorInstantly()) {
            Slot slot = getHoveredSlot(minecraft.gui.screen(), minecraft.player);
            executeTriggerAction(minecraft, slot);
        }
    }

    private static void executeTriggerAction(Minecraft minecraft, Slot slot) {
        if (isValidSlot(slot, minecraft.player)) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
            minecraft.gui.setScreen(new EditEnchantmentsScreen(minecraft.gui.screen(),
                    minecraft.player.containerMenu.containerId,
                    slot.getItem(),
                    unwrapSlot(slot).index));
        }
    }

    public static Slot unwrapSlot(Slot slot) {
        // creative mode inventory tab uses different slot ids :(
        return slot instanceof CreativeModeInventoryScreen.SlotWrapper slotWrapper ? slotWrapper.target : slot;
    }

    public static boolean isKeyDown(KeyMapping keyMapping) {
        // we need to listen to repeat events for the key press, this is not possible using the key mapping instance
        if (keyMapping.key.getType() == InputConstants.Type.KEYBOARD && !keyMapping.isUnbound()) {
            return InputConstants.isKeyDown(keyMapping.key.getValue());
        } else {
            return false;
        }
    }
}
