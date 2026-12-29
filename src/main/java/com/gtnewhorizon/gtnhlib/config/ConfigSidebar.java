package com.gtnewhorizon.gtnhlib.config;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiSlot;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.gtnhlib.mixins.early.fml.AccessorCategoryEntry;

import cpw.mods.fml.client.config.GuiConfig;
import cpw.mods.fml.client.config.GuiConfigEntries;
import cpw.mods.fml.client.config.GuiConfigEntries.IConfigEntry;
import cpw.mods.fml.client.config.IConfigElement;
import cpw.mods.fml.client.event.ConfigChangedEvent.OnConfigChangedEvent;
import cpw.mods.fml.client.event.ConfigChangedEvent.PostConfigChangedEvent;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Sidebar shared by a top level {@link GuiConfig} and the screens of its categories. Every category gets a tab that
 * opens its screen, nested categories are indented below their parent. Properties of the root are in a "General" tab.
 */
@SideOnly(Side.CLIENT)
public final class ConfigSidebar {

    private static final int MARGIN = 8;
    private static final int GAP = 6;
    private static final int PANEL_TOP = 30;
    private static final int FOOTER_HEIGHT = 36;
    private static final int ITEM_HEIGHT = 22;
    private static final int INDENT = 8;

    private static final int COLOR_BORDER = 0xFF505050;
    private static final int COLOR_HOVER = 0x28FFFFFF;
    private static final int COLOR_SELECTED = 0x50FFFFFF;
    private static final int COLOR_TEXT = 0xAAAAAA;
    private static final int COLOR_TEXT_SELECTED = 0xFFFFFF;

    /** Search bar that Hodgepodge adds to every config screen, null if it is not installed. */
    private static final Field SEARCH_BAR = findSearchBar();

    private final GuiConfig root;
    private final SidebarList sidebar = new SidebarList();
    private List<Page> pages = new ArrayList<>();
    private List<Page> visiblePages = new ArrayList<>();
    private String search = "";

    private int sidebarRight;
    private int panelLeft;
    private int panelRight;
    private int panelBottom;

    /** Implemented by {@link GuiConfig}. */
    public interface SidebarScreen {

        ConfigSidebar gtnhlib$getSidebar();

        /** Shows the sidebar on this screen and prepares it, it may be saved without being opened. */
        void gtnhlib$attach(ConfigSidebar sidebar);

        void gtnhlib$pressDone(GuiButton button);
    }

    /** Implemented by {@link GuiConfigEntries}. */
    public interface PanelEntries {

        void gtnhlib$place(int left, int top, int right, int bottom);

        /** Sets the entries to display, the list keeps all of them for saving and resetting. */
        void gtnhlib$setShown(List<IConfigEntry<?>> shown);
    }

    public ConfigSidebar(GuiConfig root) {
        this.root = root;
    }

    /** The root has no tab if it only consists of categories, the first one is opened instead. */
    public static GuiScreen getScreenToOpen(GuiScreen gui) {
        if (!(gui instanceof SidebarScreen screen)) return gui;

        ConfigSidebar sidebar = screen.gtnhlib$getSidebar();
        if (sidebar == null || sidebar.root != gui) return gui;

        screen.gtnhlib$attach(sidebar);
        sidebar.refresh();
        return sidebar.pages.get(0).screen;
    }

    public GuiConfig getRoot() {
        return this.root;
    }

    /** The root belongs to the sidebar even if it has no tab. */
    public boolean contains(GuiConfig screen) {
        return screen == this.root || this.findPage(screen) != null;
    }

    /** Has to run after the screen initialized its entry list. */
    public void initScreen(GuiConfig screen) {
        this.refresh();

        final FontRenderer fontRenderer = Minecraft.getMinecraft().fontRenderer;
        int nameWidth = 0;
        for (Page page : this.pages) {
            nameWidth = Math.max(nameWidth, fontRenderer.getStringWidth(page.name) + page.depth * INDENT);
        }

        this.sidebarRight = MARGIN + Math.min(Math.max(nameWidth + 28, 80), screen.width / 3);
        this.panelLeft = this.sidebarRight + GAP;
        this.panelRight = screen.width - MARGIN;
        this.panelBottom = screen.height - FOOTER_HEIGHT;

        this.sidebar.func_148122_a(this.sidebarRight - MARGIN, screen.height, PANEL_TOP, this.panelBottom);
        this.sidebar.setSlotXBoundsFromLeft(MARGIN);
        ((PanelEntries) screen.entryList).gtnhlib$place(this.panelLeft, PANEL_TOP, this.panelRight, this.panelBottom);
    }

    /** Rebuilds the tabs, the entries of a screen may have been replaced. */
    public void refresh() {
        this.pages = new ArrayList<>();
        this.addCategoryPages(this.root, 0);
        if (this.pages.isEmpty() || !this.findEntries(this.root, "").isEmpty()) {
            this.pages.add(0, new Page(I18n.format("gtnhlib.config.general"), 0, this.root));
        }
        this.updateVisiblePages();
    }

    public void updateShownEntries(GuiConfig screen) {
        Page page = this.findPage(screen);
        boolean showAll = page != null && matches(page.name, this.search);
        ((PanelEntries) screen.entryList).gtnhlib$setShown(this.findEntries(screen, showAll ? "" : this.search));
    }

    public void updateSearch(GuiConfig screen) {
        GuiTextField searchBar = getSearchBar(screen);
        String text = searchBar == null ? "" : searchBar.getText().trim().toLowerCase();
        if (text.equals(this.search)) return;

        this.search = text;
        this.updateVisiblePages();
        screen.entryList.scrollBy(-1_000_000);

        Page page = this.findPage(screen);
        if (page == null || this.visiblePages.isEmpty() || this.visiblePages.contains(page)) return;

        GuiConfig next = this.visiblePages.get(0).screen;
        Minecraft.getMinecraft().displayGuiScreen(next);
        GuiTextField nextSearchBar = getSearchBar(next);
        if (nextSearchBar != null) {
            nextSearchBar.setText(searchBar.getText());
            nextSearchBar.setFocused(searchBar.isFocused());
        }
    }

    /** Draws the sidebar and the frames, has to run after the screen drew its entry list. */
    public void draw(int mouseX, int mouseY, float partialTicks) {
        drawFrame(MARGIN, PANEL_TOP, this.sidebarRight, this.panelBottom);
        drawFrame(this.panelLeft, PANEL_TOP, this.panelRight, this.panelBottom);
        this.sidebar.drawScreen(mouseX, mouseY, partialTicks);
    }

    public void enablePanelScissor() {
        enableScissor(this.panelLeft, PANEL_TOP, this.panelRight, this.panelBottom);
    }

    /** Clicks left of the panel belong to the sidebar and must not reach the entries. */
    public boolean isSidebarArea(int x, int y) {
        return x < this.panelLeft && y >= PANEL_TOP && y < this.panelBottom;
    }

    /**
     * Saves the category screens that have their own config ID. Forge does that when such a screen is closed by its
     * Done button, the event of the root does not carry the ID.
     */
    public void saveScreensWithConfigID() {
        for (int i = this.pages.size() - 1; i >= 0; i--) {
            GuiConfig screen = this.pages.get(i).screen;
            if (screen == this.root || screen.configID == null || !screen.entryList.hasChangedEntry(true)) continue;

            boolean mcRestart = screen.entryList.saveConfigElements();
            if (!Loader.isModLoaded(screen.modID)) continue;

            Event event = new OnConfigChangedEvent(screen.modID, screen.configID, screen.isWorldRunning, mcRestart);
            FMLCommonHandler.instance().bus().post(event);
            if (event.getResult() != Event.Result.DENY) {
                FMLCommonHandler.instance().bus().post(
                        new PostConfigChangedEvent(screen.modID, screen.configID, screen.isWorldRunning, mcRestart));
            }
        }
    }

    private void addCategoryPages(GuiConfig owner, int depth) {
        for (IConfigEntry<?> entry : owner.entryList.listEntries) {
            GuiConfig screen = getCategoryScreen(entry);
            if (screen == null) continue;

            ((SidebarScreen) screen).gtnhlib$attach(this);
            this.pages.add(new Page(getDisplayName(entry.getConfigElement()), depth, screen));
            this.addCategoryPages(screen, depth + 1);
        }
    }

    private void updateVisiblePages() {
        // A tab stays visible when one of its subcategories matches
        this.visiblePages = new ArrayList<>();
        int visibleDepth = 0;
        for (int i = this.pages.size() - 1; i >= 0; i--) {
            Page page = this.pages.get(i);
            boolean visible = visibleDepth > page.depth || matches(page.name, this.search)
                    || !this.findEntries(page.screen, this.search).isEmpty();
            if (!visible) continue;

            this.visiblePages.add(0, page);
            visibleDepth = page.depth;
        }
    }

    /** Entries of the screen that match the search and are not a tab. */
    private List<IConfigEntry<?>> findEntries(GuiConfig screen, String text) {
        List<IConfigEntry<?>> found = new ArrayList<>();
        for (IConfigEntry<?> entry : screen.entryList.listEntries) {
            GuiConfig category = getCategoryScreen(entry);
            if (category != null && ((SidebarScreen) category).gtnhlib$getSidebar() == this) continue;

            if (matches(entry.getName(), text)
                    || matches(I18n.format(entry.getConfigElement().getLanguageKey()), text)) {
                found.add(entry);
            }
        }
        return found;
    }

    private Page findPage(GuiConfig screen) {
        for (Page page : this.pages) {
            if (page.screen == screen) return page;
        }
        return null;
    }

    private void openPage(Page page) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.displayGuiScreen(page.screen);
        if (this.contains(page.screen)) return;

        // Closing the previous screen may replace the others, Forge does it when a mod override is added
        for (Page replacement : this.pages) {
            if (replacement.depth == page.depth && replacement.name.equals(page.name)) {
                mc.displayGuiScreen(replacement.screen);
                return;
            }
        }
    }

    private static GuiConfig getCategoryScreen(IConfigEntry<?> entry) {
        return entry instanceof AccessorCategoryEntry category
                && category.gtnhlib$getChildScreen() instanceof GuiConfig screen ? screen : null;
    }

    private static GuiTextField getSearchBar(GuiConfig screen) {
        if (SEARCH_BAR == null) return null;
        try {
            return (GuiTextField) SEARCH_BAR.get(screen);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    private static Field findSearchBar() {
        try {
            Field field = GuiConfig.class.getDeclaredField("hodgepodge$searchBar");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static boolean matches(String text, String search) {
        return text.toLowerCase().contains(search);
    }

    private static String getDisplayName(IConfigElement<?> element) {
        String name = I18n.format(element.getLanguageKey());
        return name.equals(element.getLanguageKey()) ? element.getName() : name;
    }

    private static void drawFrame(int left, int top, int right, int bottom) {
        Gui.drawRect(left - 1, top - 1, right + 1, top, COLOR_BORDER);
        Gui.drawRect(left - 1, bottom, right + 1, bottom + 1, COLOR_BORDER);
        Gui.drawRect(left - 1, top, left, bottom, COLOR_BORDER);
        Gui.drawRect(right, top, right + 1, bottom, COLOR_BORDER);
    }

    private static void enableScissor(int left, int top, int right, int bottom) {
        Minecraft mc = Minecraft.getMinecraft();
        int scale = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(left * scale, mc.displayHeight - bottom * scale, (right - left) * scale, (bottom - top) * scale);
    }

    private static final class Page {

        final String name;
        final int depth;
        final GuiConfig screen;

        Page(String name, int depth, GuiConfig screen) {
            this.name = name;
            this.depth = depth;
            this.screen = screen;
        }
    }

    private final class SidebarList extends GuiSlot {

        SidebarList() {
            super(Minecraft.getMinecraft(), 0, 0, 0, 0, ITEM_HEIGHT);
            this.setShowSelectionBox(false);
            // Short content stays at the top instead of being centered
            this.field_148163_i = false;
        }

        @Override
        protected int getSize() {
            return visiblePages.size();
        }

        @Override
        protected void elementClicked(int index, boolean doubleClick, int mouseX, int mouseY) {
            if (this.isSelected(index)) return;
            Minecraft.getMinecraft().getSoundHandler()
                    .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("gui.button.press"), 1.0F));
            openPage(visiblePages.get(index));
        }

        @Override
        protected boolean isSelected(int index) {
            return visiblePages.get(index).screen == Minecraft.getMinecraft().currentScreen;
        }

        @Override
        protected void drawBackground() {}

        @Override
        public int getListWidth() {
            return this.width;
        }

        @Override
        protected int getScrollBarX() {
            return this.right - 6;
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            enableScissor(this.left, this.top, this.right, this.bottom);
            super.drawScreen(mouseX, mouseY, partialTicks);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }

        @Override
        protected void drawSlot(int index, int x, int y, int height, Tessellator tessellator, int mouseX, int mouseY) {
            Page page = visiblePages.get(index);
            boolean selected = this.isSelected(index);
            boolean hovered = mouseX >= this.left && mouseX < this.right
                    && mouseY >= Math.max(this.top, y - 2)
                    && mouseY < y + height + 2;
            if (selected || hovered) {
                Gui.drawRect(
                        this.left + 3,
                        y - 1,
                        this.right - 3,
                        y + height + 1,
                        selected ? COLOR_SELECTED : COLOR_HOVER);
            }

            final FontRenderer fontRenderer = Minecraft.getMinecraft().fontRenderer;
            int indent = page.depth * INDENT;
            fontRenderer.drawString(
                    fontRenderer.trimStringToWidth(page.name, this.width - 20 - indent),
                    this.left + 11 + indent,
                    y + (height - fontRenderer.FONT_HEIGHT) / 2 + 1,
                    selected ? COLOR_TEXT_SELECTED : COLOR_TEXT);
        }
    }
}
