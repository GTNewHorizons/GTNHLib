package com.gtnewhorizon.gtnhlib.mixins.early.fml;

import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.gtnewhorizon.gtnhlib.config.ConfigSidebar;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import cpw.mods.fml.client.config.GuiConfig;
import cpw.mods.fml.client.config.GuiConfigEntries;
import cpw.mods.fml.client.config.GuiConfigEntries.IConfigEntry;
import cpw.mods.fml.client.config.IConfigElement;

@Mixin(GuiConfig.class)
public abstract class MixinGuiConfigSidebar extends GuiScreen implements ConfigSidebar.SidebarScreen {

    @Unique
    private static final int gtnhlib$DONE_BUTTON = 2000;

    @Shadow(remap = false)
    public GuiConfigEntries entryList;
    @Shadow(remap = false)
    public boolean needsRefresh;

    @Unique
    private ConfigSidebar gtnhlib$sidebar;

    @Override
    public ConfigSidebar gtnhlib$getSidebar() {
        return this.gtnhlib$sidebar;
    }

    @Override
    public void gtnhlib$attach(ConfigSidebar sidebar) {
        this.gtnhlib$sidebar = sidebar;
        if (!this.needsRefresh) return;

        // Forge creates the entries before the mod ID and the size of the screen are known. It replaces them when the
        // screen is opened, which would drop the changes made in the tabs below it.
        ScaledResolution resolution = new ScaledResolution(this.mc, this.mc.displayWidth, this.mc.displayHeight);
        this.width = resolution.getScaledWidth();
        this.height = resolution.getScaledHeight();
        this.fontRendererObj = this.mc.fontRenderer;
        this.entryList = new GuiConfigEntries(this.gtnhlib$self(), this.mc);
        this.needsRefresh = false;
    }

    @Override
    public void gtnhlib$pressDone(GuiButton button) {
        this.actionPerformed(button);
    }

    @Unique
    private GuiConfig gtnhlib$self() {
        return (GuiConfig) (Object) this;
    }

    @Unique
    private boolean gtnhlib$isInSidebar() {
        return this.gtnhlib$sidebar != null && this.gtnhlib$sidebar.contains(this.gtnhlib$self());
    }

    @SuppressWarnings("rawtypes")
    @Inject(
            method = "<init>(Lnet/minecraft/client/gui/GuiScreen;Ljava/util/List;Ljava/lang/String;Ljava/lang/String;ZZLjava/lang/String;Ljava/lang/String;)V",
            at = @At("RETURN"))
    private void gtnhlib$createSidebar(GuiScreen parentScreen, List<IConfigElement> configElements, String modID,
            String configID, boolean allRequireWorldRestart, boolean allRequireMcRestart, String title,
            String titleLine2, CallbackInfo ci) {
        if (!(parentScreen instanceof GuiConfig)) {
            this.gtnhlib$sidebar = new ConfigSidebar(this.gtnhlib$self());
        }
    }

    @Inject(method = "initGui", at = @At("RETURN"))
    private void gtnhlib$initSidebar(CallbackInfo ci) {
        // Screens that are not opened by a category entry are not known to the sidebar
        if (this.gtnhlib$sidebar == null) {
            this.gtnhlib$sidebar = ((ConfigSidebar.SidebarScreen) this.gtnhlib$self().parentScreen)
                    .gtnhlib$getSidebar();
        }
        if (this.gtnhlib$sidebar != null) this.gtnhlib$sidebar.initScreen(this.gtnhlib$self());
    }

    /** The search of Hodgepodge replaces the entries, the hidden ones would not be saved. */
    @WrapMethod(method = "updateScreen")
    private void gtnhlib$updateSearch(Operation<Void> original) {
        List<IConfigEntry> entries = this.entryList.listEntries;
        original.call();
        if (this.gtnhlib$sidebar == null) return;

        this.entryList.listEntries = entries;
        this.gtnhlib$sidebar.updateSearch(this.gtnhlib$self());
    }

    @WrapOperation(
            method = "drawScreen",
            at = @At(value = "INVOKE", target = "Lcpw/mods/fml/client/config/GuiConfigEntries;drawScreen(IIF)V"))
    private void gtnhlib$drawPanels(GuiConfigEntries entries, int mouseX, int mouseY, float partialTicks,
            Operation<Void> original) {
        if (this.gtnhlib$sidebar == null) {
            original.call(entries, mouseX, mouseY, partialTicks);
            return;
        }

        this.gtnhlib$sidebar.updateShownEntries(this.gtnhlib$self());
        this.gtnhlib$sidebar.enablePanelScissor();
        original.call(entries, mouseX, mouseY, partialTicks);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        this.gtnhlib$sidebar.draw(mouseX, mouseY, partialTicks);
    }

    @WrapOperation(
            method = "drawScreen",
            at = @At(
                    value = "INVOKE",
                    target = "Lcpw/mods/fml/client/config/GuiConfigEntries;drawScreenPost(IIF)V",
                    remap = false))
    private void gtnhlib$skipSidebarTooltips(GuiConfigEntries entries, int mouseX, int mouseY, float partialTicks,
            Operation<Void> original) {
        // The hover areas of the entries reach into the sidebar
        if (this.gtnhlib$sidebar == null || !this.gtnhlib$sidebar.isSidebarArea(mouseX, mouseY)) {
            original.call(entries, mouseX, mouseY, partialTicks);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void gtnhlib$skipSidebarClicks(int x, int y, int mouseEvent, CallbackInfo ci) {
        if (this.gtnhlib$sidebar != null && this.gtnhlib$sidebar.isSidebarArea(x, y)) ci.cancel();
    }

    @WrapMethod(method = "actionPerformed")
    private void gtnhlib$applyToAllTabs(GuiButton button, Operation<Void> original) {
        if (!this.gtnhlib$isInSidebar()) {
            original.call(button);
            return;
        }

        if (button.id != gtnhlib$DONE_BUTTON) {
            original.call(button);
            this.gtnhlib$sidebar.refresh();
            return;
        }

        GuiConfig root = this.gtnhlib$sidebar.getRoot();
        if (root != this.gtnhlib$self()) {
            // Entries may apply their value when the screen is closed, it has to be there before the root is saved
            this.gtnhlib$returnToRoot();
            ((ConfigSidebar.SidebarScreen) root).gtnhlib$pressDone(button);
            return;
        }

        this.gtnhlib$sidebar.saveScreensWithConfigID();
        original.call(button);
    }

    @Inject(method = "keyTyped", at = @At("HEAD"), cancellable = true)
    private void gtnhlib$closeAllTabs(char eventChar, int eventKey, CallbackInfo ci) {
        if (eventKey != Keyboard.KEY_ESCAPE || !this.gtnhlib$isInSidebar()) return;

        this.gtnhlib$returnToRoot();
        this.mc.displayGuiScreen(this.gtnhlib$sidebar.getRoot().parentScreen);
        ci.cancel();
    }

    /** Makes the root the open screen without showing it, so that it is the one that gets closed like in Forge. */
    @Unique
    private void gtnhlib$returnToRoot() {
        GuiConfig root = this.gtnhlib$sidebar.getRoot();
        if (root == this.gtnhlib$self()) return;

        this.onGuiClosed();
        this.mc.currentScreen = root;
    }

    /** With a config ID the parent is rebuilt when the screen is closed, which would drop the changes of its tabs. */
    @ModifyExpressionValue(
            method = "onGuiClosed",
            at = @At(
                    value = "FIELD",
                    target = "Lcpw/mods/fml/client/config/GuiConfig;configID:Ljava/lang/String;",
                    remap = false))
    private String gtnhlib$keepParentEntries(String configID) {
        return this.gtnhlib$isInSidebar() ? null : configID;
    }
}
