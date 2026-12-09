package com.periut.retroapi.client.screen;

import com.periut.retroapi.client.gui.RetroTextField;
import com.periut.retroapi.client.gui.RetroKeys;
import com.periut.retroapi.gamemode.screen.CreativeScreenHandler;
import com.periut.retroapi.gamerule.RetroGameRules;
import com.periut.retroapi.itemgroup.RetroItemGroup;
import com.periut.retroapi.itemgroup.RetroItemGroups;
import com.periut.retroapi.itemgroup.VanillaItemGroups;
import com.periut.retroapi.client.model.RetroAtlas;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import com.periut.retroapi.RetroAPI;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * The creative inventory, ported from modern's {@code CreativeModeInventoryScreen}.
 *
 * <p>A real {@link HandledScreen} over a real {@link CreativeScreenHandler}: vanilla draws the slots,
 * their items, the cursor stack and the item tooltips, and the bottom row is the player's actual
 * hotbar. This class only adds the tab strip, the scrollbar, the search box and the page arrows.
 *
 * <p>Measurements are modern's: a 195x136 panel, picker slots from {@code (9, 18)} on an 18-pixel
 * pitch, hotbar at {@code y=112}, destroy slot at {@code (173, 112)}, a 12x15 scroller at
 * {@code x=175} riding {@code y=18..130}, and 26x32 tabs spaced 27 apart with the top row 28 above
 * the panel and the bottom row four inside its lower edge.
 *
 * <p>Paging is Fabric API's: ten tabs a page, the pinned tabs on every page, 10x12 arrows at
 * {@code (171, 4)} and {@code (181, 4)}, Page Up and Page Down as shortcuts.
 */
public class RetroCreativeScreen extends HandledScreen {

    /**
     * Modern's sprites, repacked into 256x256 sheets because beta's {@code drawTexture} maps every
     * texture as 256x256.
     */
    private static final String PANEL_TEXTURE = "/assets/retroapi/gui/creative_panel.png";
    private static final String SEARCH_PANEL_TEXTURE = "/assets/retroapi/gui/creative_panel_search.png";
    private static final String INVENTORY_PANEL_TEXTURE = "/assets/retroapi/gui/creative_panel_inventory.png";
    private static final String TABS_TEXTURE = "/assets/retroapi/gui/creative_tabs.png";
    private static final String WIDGETS_TEXTURE = "/assets/retroapi/gui/creative_widgets.png";
    /** Fabric API's own {@code fabric:textures/gui/creative_buttons.png}, unchanged. */
    private static final String BUTTONS_TEXTURE = "/assets/retroapi/gui/creative_buttons.png";

    private static final int NUM_ROWS = 5;
    private static final int NUM_COLS = 9;
    private static final int TAB_WIDTH = 26;
    private static final int TAB_HEIGHT = 32;
    private static final int TAB_SPACING = 27;
    private static final int TAB_SHEET_PITCH_X = 28;
    private static final int TAB_SHEET_PITCH_Y = 36;
    private static final int SCROLLER_WIDTH = 12;
    private static final int SCROLLER_HEIGHT = 15;
    /** Fabric API's page buttons. */
    private static final int BUTTON_WIDTH = 10;
    private static final int BUTTON_HEIGHT = 12;
    private static final int BUTTON_PREVIOUS_X = 171;
    private static final int BUTTON_NEXT_X = BUTTON_PREVIOUS_X + BUTTON_WIDTH;
    private static final int BUTTON_Y = 4;
    /** LWJGL's key code for {@code 1}; the hotbar keys run from it. */
    private static final int KEY_1 = 2;
    /** Modern's layout leaves columns 0..4 of each row to paginate: ten tabs. */
    private static final int TABS_PER_PAGE = 10;
    private static final int TABS_PER_ROW = 5;
    /**
     * Modern's hotbar-tab slot (top row, column 5). RetroAPI has no hotbar tab, so it stays empty on
     * the first page, which keeps vanilla's layout; later pages may put a tab there.
     */
    private static final int GAP_COLUMN = 5;
    private static final int TABS_PER_LATER_PAGE = TABS_PER_PAGE + 1;
    private static final int TABS_PER_FIRST_PAGE = TABS_PER_PAGE;
    /** Modern's search box: {@code (82,6)}, 80 wide, 9 tall. */
    private static final int SEARCH_X = 82;
    private static final int SEARCH_Y = 6;
    private static final int SEARCH_WIDTH = 80;
    private static final int SEARCH_HEIGHT = 9;
    /** Modern's inventory-tab player render: box {@code (73,6)-(105,49)}, size 20. See {@link #drawPlayer()}. */
    private static final float PLAYER_SCALE = 20.0F;
    private static final int PLAYER_X = 89;
    private static final int PLAYER_Y = 47;
    private static final int PLAYER_HEAD_OFFSET = 33;

    /** Kept between openings, exactly as modern keeps {@code selectedTab}. */
    private static int selectedGroup;
    private static int currentPage;

    private final CreativeScreenHandler creativeHandler;
    private final ItemRenderer tabIconRenderer = new ItemRenderer();

    private List<RetroItemGroup> groups = List.of();
    private List<ItemStack> visible = new ArrayList<>();
    private RetroTextField searchField;
    /**
     * Whether the search box has the keyboard. Modern keeps it focused for as long as the search tab
     * is open; here an overlay's text box (NEI's search) can take the keyboard, and then this one
     * lets go until it is clicked or the search tab is picked again. See {@link RetroScreenOverlays}.
     */
    private boolean searchFocused = true;
    private boolean selecting;
    /** Ticked so a key that arrives twice in one tick swaps once. See {@link #keyPressed}. */
    private int ticks;
    private int lastSwapTick = -1;
    private int lastSwapDigit = -1;
    private float scrollOffs;
    private boolean scrolling;

    public RetroCreativeScreen(final PlayerEntity player) {
        super(new CreativeScreenHandler(player));
        this.creativeHandler = (CreativeScreenHandler) handler;
        this.backgroundWidth = 195;
        this.backgroundHeight = 136;
    }

    @Override
    public void init() {
        super.init();
        // Modern's EditBox: fifty characters, white rather than the widget's usual grey.
        searchField = new RetroTextField(textRenderer, SEARCH_WIDTH);
        searchField.setMaxLength(50);
        searchField.setTextColor(0xFFFFFF);
        groups = visibleGroups();
        if (selectedGroup >= groups.size()) {
            selectedGroup = 0;
        }
        currentPage = pageOf(selectedGroup);
        refresh();
        if (isSearchTab()) {
            focusSearch();
        }
    }

    /** Whether the search box has the keyboard (search tab open and focused). See {@link RetroScreenOverlays#isTyping}. */
    public boolean isSearchFocused() {
        return isSearchTab() && searchFocused;
    }

    /** The search box takes the keyboard from any overlay, so only one box ever has it. */
    private void focusSearch() {
        searchFocused = true;
        RetroScreenOverlays.releaseTextFocus(this);
    }

    /**
     * Height of everything this screen draws, the tab rows above and below the panel included, for
     * overlays that lay themselves out around it: each row reaches 28 pixels past the panel's edge.
     */
    public int getOccupiedHeight() {
        return backgroundHeight + 2 * 28;
    }

    /** The point is an overlay's: its clicks, wheel and tooltips are not this screen's. */
    private boolean overlayOwns(final int mouseX, final int mouseY) {
        return RetroScreenOverlays.ownsPoint(this, mouseX, mouseY);
    }

    /**
     * Every tab, less Operator Utilities while the {@code operatorItemsTab} rule (modern's "Operator
     * Items Tab" option) is off.
     */
    private static List<RetroItemGroup> visibleGroups() {
        final List<RetroItemGroup> all = RetroItemGroups.all();
        if (RetroGameRules.getBoolean(RetroGameRules.OPERATOR_ITEMS_TAB)) {
            return all;
        }

        final List<RetroItemGroup> shown = new ArrayList<>(all.size());
        for (final RetroItemGroup group : all) {
            if (group != VanillaItemGroups.OPERATOR) {
                shown.add(group);
            }
        }
        return shown;
    }

    private int left() {
        return (width - backgroundWidth) / 2;
    }

    private int top() {
        return (height - backgroundHeight) / 2;
    }

    // --- tabs, pages and contents -------------------------------------------------------------------

    /**
     * The tabs modern nails to fixed, right-aligned corners (search top-6, operator bottom-5,
     * inventory bottom-6). They sit on every page rather than taking a paginated slot.
     *
     * @return {@code {row, column}} with row 0 for the top, or null when the tab paginates
     */
    private int[] pinnedPosition(final int groupIndex) {
        final RetroItemGroup group = groups.get(groupIndex);
        if (group == VanillaItemGroups.SEARCH) {
            return new int[]{0, 6};
        }
        if (group == VanillaItemGroups.OPERATOR) {
            return new int[]{1, 5};
        }
        if (group == VanillaItemGroups.INVENTORY) {
            return new int[]{1, 6};
        }
        return null;
    }

    private boolean isCommon(final int groupIndex) {
        return pinnedPosition(groupIndex) != null;
    }

    private int paginatedIndexOf(final int groupIndex) {
        int position = 0;
        for (int index = 0; index < groupIndex; index++) {
            if (!isCommon(index)) {
                position++;
            }
        }
        return position;
    }

    /** How many tabs a page holds; later pages also use the {@link #GAP_COLUMN}. */
    private static int capacityOf(final int page) {
        return page == 0 ? TABS_PER_FIRST_PAGE : TABS_PER_LATER_PAGE;
    }

    /** The page a paginated tab lands on, walking pages because the first one is smaller. */
    private int pageOf(final int groupIndex) {
        if (groupIndex >= groups.size() || isCommon(groupIndex)) {
            return currentPage;
        }
        int remaining = paginatedIndexOf(groupIndex);
        int page = 0;
        while (remaining >= capacityOf(page)) {
            remaining -= capacityOf(page);
            page++;
        }
        return page;
    }

    /** Its position within that page, or -1 when the page being shown is not its page. */
    private int slotOf(final int groupIndex) {
        if (isCommon(groupIndex)) {
            return -1;
        }
        int remaining = paginatedIndexOf(groupIndex);
        int page = 0;
        while (remaining >= capacityOf(page)) {
            remaining -= capacityOf(page);
            page++;
        }
        return page == currentPage ? remaining : -1;
    }

    private int pageCount() {
        int paginated = 0;
        for (int index = 0; index < groups.size(); index++) {
            if (!isCommon(index)) {
                paginated++;
            }
        }

        int pages = 1;
        int remaining = paginated;
        while (remaining > capacityOf(pages - 1)) {
            remaining -= capacityOf(pages - 1);
            pages++;
        }
        return pages;
    }

    /**
     * Where a page slot sits: {@code {row, column}}, row 0 for the top. The first five are the top
     * row, the next five the bottom row, and a later page's eleventh is the gap at top-5.
     */
    private int[] slotPosition(final int slot) {
        if (currentPage > 0 && slot == TABS_PER_PAGE) {
            return new int[]{0, GAP_COLUMN};
        }
        return slot < TABS_PER_ROW
            ? new int[]{0, slot}
            : new int[]{1, slot - TABS_PER_ROW};
    }

    private boolean isTabVisible(final int groupIndex) {
        return isCommon(groupIndex) || slotOf(groupIndex) >= 0;
    }

    private boolean isSearchTab() {
        return !groups.isEmpty() && groups.get(selectedGroup) == VanillaItemGroups.SEARCH;
    }

    private boolean isInventoryTab() {
        return !groups.isEmpty() && groups.get(selectedGroup) == VanillaItemGroups.INVENTORY;
    }

    private void switchToPage(final int page) {
        final int clamped = Math.max(0, Math.min(pageCount() - 1, page));
        if (clamped == currentPage) {
            return;
        }
        currentPage = clamped;

        if (!isTabVisible(selectedGroup)) {
            for (int index = 0; index < groups.size(); index++) {
                if (isTabVisible(index) && !isCommon(index)) {
                    selectedGroup = index;
                    break;
                }
            }
            refresh();
        }
    }

    /** Rebuilds the list behind the grid, then hands the visible page to the container. */
    private void refresh() {
        // Modern swaps the menu's whole slot list when the inventory tab is picked; so does this.
        if (isInventoryTab() != creativeHandler.isInventoryTab()) {
            if (isInventoryTab()) {
                creativeHandler.showInventory();
            } else {
                creativeHandler.showPicker();
            }
        }
        if (isInventoryTab()) {
            visible = List.of();
            scrollOffs = 0.0F;
            return;
        }

        final List<ItemStack> all = groups.isEmpty() ? List.of() : groups.get(selectedGroup).collect();

        visible = new ArrayList<>();
        final String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        for (final ItemStack stack : all) {
            if (query.isEmpty() || displayName(stack).toLowerCase(Locale.ROOT).contains(query)) {
                visible.add(stack);
            }
        }
        scrollOffs = 0.0F;
        updateSlots();
    }

    private void updateSlots() {
        if (!creativeHandler.isInventoryTab()) {
            creativeHandler.setContents(visible, scrollRow() * NUM_COLS);
        }
    }

    /** Never null: beta returns no translation key for more items than you would think. */
    private static String displayName(final ItemStack stack) {
        if (stack == null) {
            return "";
        }
        try {
            final String key = stack.getTranslationKey();
            if (key == null) {
                return String.valueOf(stack.itemId);
            }
            final String name = I18n.getTranslation(key + ".name");
            return name == null || name.equals(key + ".name") ? key : name;
        } catch (final RuntimeException | LinkageError ignored) {
            return String.valueOf(stack.itemId);
        }
    }

    private int offscreenRows() {
        return Math.max(0, (visible.size() + NUM_COLS - 1) / NUM_COLS - NUM_ROWS);
    }

    private boolean canScroll() {
        return offscreenRows() > 0;
    }

    private int scrollRow() {
        return Math.round(scrollOffs * offscreenRows());
    }

    // --- geometry, all of it modern's ---------------------------------------------------------------

    private int tabX(final int groupIndex) {
        // Pinned tabs use modern's right-aligned formula; paginated ones are 27 apart from the left.
        final int[] position = positionOf(groupIndex);
        return isCommon(groupIndex)
            ? backgroundWidth - TAB_SPACING * (7 - position[1]) + 1
            : TAB_SPACING * position[1];
    }

    private boolean isTopRow(final int groupIndex) {
        return positionOf(groupIndex)[0] == 0;
    }

    /** Which of modern's seven column sprites a tab uses, so neighbouring tabs join up. */
    private int tabColumn(final int groupIndex) {
        return positionOf(groupIndex)[1];
    }

    private int[] positionOf(final int groupIndex) {
        final int[] pinned = pinnedPosition(groupIndex);
        return pinned != null ? pinned : slotPosition(slotOf(groupIndex));
    }

    private int tabScreenY(final int groupIndex) {
        return isTopRow(groupIndex) ? top() - 28 : top() + backgroundHeight - 4;
    }

    // --- drawing ------------------------------------------------------------------------------------

    /**
     * Binds a sheet, and survives one that is not there: beta's own miss path throws an NPE from
     * {@code TextureManager.load}, so a failed bind is logged once and the panel is skipped.
     */
    private void bind(final String texture) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        try {
            minecraft.textureManager.bindTexture(minecraft.textureManager.getTextureId(texture));
        } catch (final RuntimeException | LinkageError failed) {
            if (missingTextures.add(texture)) {
                RetroAPI.LOGGER.error("Creative screen texture {} could not be loaded", texture, failed);
            }
        }
    }

    /** Reported once each, because this runs every frame. */
    private static final Set<String> missingTextures = new HashSet<>();

    /** Everything behind the slots; {@code HandledScreen} draws the slots, items and tooltips on top. */
    @Override
    protected void drawBackground(final float delta) {
        final int left = left();
        final int top = top();

        // Unselected tabs first, then the panel over them, then the selected tab: the order that
        // makes the selected tab look joined to the panel.
        for (int index = 0; index < groups.size(); index++) {
            if (index != selectedGroup && isTabVisible(index)) {
                drawTab(index);
            }
        }

        bind(isInventoryTab() ? INVENTORY_PANEL_TEXTURE
            : isSearchTab() ? SEARCH_PANEL_TEXTURE : PANEL_TEXTURE);
        drawTexture(left, top, 0, 0, backgroundWidth, backgroundHeight);

        if (isTabVisible(selectedGroup)) {
            drawTab(selectedGroup);
        }

        if (!isInventoryTab()) {
            drawScroller();
        }
        pageTooltip = null;
        if (pageCount() > 1) {
            drawPageButtons(lastMouseX, lastMouseY);
        }
        if (isInventoryTab()) {
            drawArmorSilhouettes(left, top);
            drawPlayer();
        }
        // drawTabIcon leaves the depth test off; HandledScreen draws the slots right after this assuming it is on
        // (vanilla only re-enables it after a hovered slot's highlight), so 3D items before the hovered slot would
        // draw their back faces over their front ones.
        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }

    /**
     * Modern's empty armour slot sprites, creative only: beta's survival {@code inventory.png} has
     * plain armour slots, but beta's {@code items.png} still carries the helmet/chestplate/leggings/
     * boots outlines in its last column (sprites 15, 31, 47, 63), so an empty armour slot here draws
     * that outline, as modern's creative inventory does. Drawn here rather than through
     * {@code Slot.getBackgroundTextureId}, whose vanilla draw assumes a 256-pixel items.png and so
     * lands on the wrong sprite once RetroAPI has grown the item atlas.
     */
    private static final boolean STATIONAPI =
        net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("stationapi");
    private static Object armorOutlinePack;
    private static int armorOutlineTexture = -1;

    /**
     * Under StationAPI {@code /gui/items.png} binds StationAPI's stitched atlas, which only holds the sprites
     * items use - the four armour outlines are not in it (they draw as the missing texture). So cut that
     * column out of the selected texture pack's own items.png into a small texture of its own, once per pack.
     *
     * @return its GL id, or -1 when the sheet cannot be read (then the atlas path is used)
     */
    private int armorOutlineColumn() {
        final Object pack = minecraft.texturePacks.selected;
        if (pack == armorOutlinePack) {
            return armorOutlineTexture;
        }
        armorOutlinePack = pack;
        armorOutlineTexture = -1;
        try (java.io.InputStream in = minecraft.texturePacks.selected.getResource("/gui/items.png")) {
            final java.awt.image.BufferedImage sheet = in == null ? null : javax.imageio.ImageIO.read(in);
            if (sheet != null) {
                final int size = sheet.getWidth() / 16;
                final java.awt.image.BufferedImage column = new java.awt.image.BufferedImage(size, size * 4,
                    java.awt.image.BufferedImage.TYPE_INT_ARGB);
                column.getGraphics().drawImage(sheet.getSubimage(15 * size, 0, size, size * 4), 0, 0, null);
                armorOutlineTexture = minecraft.textureManager.load(column);
            }
        } catch (java.io.IOException | RuntimeException e) {
            armorOutlineTexture = -1;
        }
        return armorOutlineTexture;
    }

    private void drawArmorSilhouettes(final int left, final int top) {
        boolean bound = false;
        for (final Slot candidate : creativeHandler.slots) {
            if (!(candidate instanceof CreativeScreenHandler.ArmorSlot slot) || slot.hasStack()) {
                continue;
            }
            final int column = STATIONAPI ? armorOutlineColumn() : -1;
            if (!bound) {
                if (column >= 0) {
                    minecraft.textureManager.bindTexture(column);
                } else {
                    bind("/gui/items.png");
                }
                bound = true;
            }
            final float u0, v0, u1, v1;
            if (column >= 0) {
                // The outlines cut out of items.png on their own: one column, four sprites.
                u0 = 0.0F;
                u1 = 1.0F;
                v0 = slot.armorType / 4.0F;
                v1 = (slot.armorType + 1) / 4.0F;
            } else {
                // Through RetroAtlas: the sheet is RetroAPI's grown items atlas.
                final int sprite = 15 + slot.armorType * 16;
                u0 = (float) RetroAtlas.itemU(sprite, 0);
                v0 = (float) RetroAtlas.itemV(sprite, 0);
                u1 = (float) RetroAtlas.itemU(sprite, 16);
                v1 = (float) RetroAtlas.itemV(sprite, 16);
            }
            final int x = left + slot.x;
            final int y = top + slot.y;
            final Tessellator tessellator = Tessellator.INSTANCE;
            tessellator.startQuads();
            tessellator.vertex(x, y + 16, zOffset, u0, v1);
            tessellator.vertex(x + 16, y + 16, zOffset, u1, v1);
            tessellator.vertex(x + 16, y, zOffset, u1, v0);
            tessellator.vertex(x, y, zOffset, u0, v0);
            tessellator.draw();
        }
    }

    /**
     * The player in the inventory tab's black box: beta's own {@code InventoryScreen} block with
     * modern's creative measurements (box {@code (73,6)-(105,49)} at size 20, where survival's is
     * size 30). Beta anchors the render three pixels above the box's lower edge, so the anchor is
     * scaled with the render: {@code 49 - 3 * 20 / 30}; the head offset ({@code 50} at 30) likewise.
     */
    private void drawPlayer() {
        final PlayerEntity player = minecraft.player;
        if (player == null) {
            return;
        }

        final int x = left() + PLAYER_X;
        final int y = top() + PLAYER_Y;

        // Unlike a vanilla container screen, this one turns the depth test off (drawTabIcon), and the
        // entity renderer relies on it instead of face culling. Left on afterwards, which is the state
        // HandledScreen draws its slots in.
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_COLOR_MATERIAL);
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 50.0F);
        GL11.glScalef(-PLAYER_SCALE, PLAYER_SCALE, PLAYER_SCALE);
        GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);

        final float bodyYaw = player.bodyYaw;
        final float yaw = player.yaw;
        final float pitch = player.pitch;
        final float towardsX = x - lastMouseX;
        final float towardsY = y - PLAYER_HEAD_OFFSET - lastMouseY;

        GL11.glRotatef(135.0F, 0.0F, 1.0F, 0.0F);
        Lighting.turnOn();
        GL11.glRotatef(-135.0F, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(-((float) Math.atan(towardsY / 40.0F)) * 20.0F, 1.0F, 0.0F, 0.0F);

        player.bodyYaw = (float) Math.atan(towardsX / 40.0F) * 20.0F;
        player.yaw = (float) Math.atan(towardsX / 40.0F) * 40.0F;
        player.pitch = -((float) Math.atan(towardsY / 40.0F)) * 20.0F;
        player.minBrightness = 1.0F;

        GL11.glTranslatef(0.0F, player.standingEyeHeight, 0.0F);
        EntityRenderDispatcher.INSTANCE.yaw = 180.0F;
        EntityRenderDispatcher.INSTANCE.render(player, 0.0, 0.0, 0.0, 0.0F, 1.0F);

        player.minBrightness = 0.0F;
        player.bodyYaw = bodyYaw;
        player.yaw = yaw;
        player.pitch = pitch;

        GL11.glPopMatrix();
        Lighting.turnOff();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
    }

    private void drawTab(final int groupIndex) {
        final boolean top = isTopRow(groupIndex);
        final boolean selected = groupIndex == selectedGroup;
        final int x = left() + tabX(groupIndex);
        final int y = tabScreenY(groupIndex);

        // The sheet has modern's sprite per column so neighbouring tabs join up; tab state runs down.
        final int column = tabColumn(groupIndex);
        final int variant = (top ? 0 : 2) + (selected ? 1 : 0);

        bind(TABS_TEXTURE);
        drawTexture(x, y, column * TAB_SHEET_PITCH_X, variant * TAB_SHEET_PITCH_Y, TAB_WIDTH, TAB_HEIGHT);

        // Modern nudges the icon a pixel towards the panel so it centres on the visible part.
        drawTabIcon(groups.get(groupIndex).getIcon(), x + 13 - 8, y + 16 - 8 + (top ? 1 : -1));
    }

    /**
     * Tab icons are not slots, so this sets up the item-drawing state itself, exactly as
     * {@code HandledScreen} does for its slots. Both {@code Lighting.turnOn()} (aims the lights) and
     * {@code GL_RESCALE_NORMAL} (items are drawn scaled) are required, or icons come out dim; do not
     * rely on state inherited from earlier in the frame, which differs under StationAPI.
     */
    private void drawTabIcon(final ItemStack stack, final int x, final int y) {
        if (stack == null) {
            return;
        }

        // Aiming the lights: the rotate is for them, not for the item, which is why it is popped again.
        GL11.glPushMatrix();
        GL11.glRotatef(120.0F, 1.0F, 0.0F, 0.0F);
        Lighting.turnOn();
        GL11.glPopMatrix();

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_DEPTH_TEST);

        tabIconRenderer.renderGuiItem(textRenderer, minecraft.textureManager, stack, x, y);

        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        Lighting.turnOff();
        GL11.glDisable(GL11.GL_DEPTH_TEST);
    }

    private void drawScroller() {
        final int x = left() + 175;
        final int top = top() + 18;
        final int bottom = top + 112;

        bind(WIDGETS_TEXTURE);
        drawTexture(x, top + (int) ((bottom - top - 17) * scrollOffs),
            canScroll() ? 0 : 16, 0, SCROLLER_WIDTH, SCROLLER_HEIGHT);
    }

    /**
     * Fabric API's page arrows, drawn by hand because beta's {@code ButtonWidget} lacks the states:
     * shown only with more than one page, greyed out at the ends rather than hidden, and captioned
     * "Page n/m" while hovered, greyed or not.
     */
    private void drawPageButtons(final int mouseX, final int mouseY) {
        drawPageButton(left() + BUTTON_PREVIOUS_X, top() + BUTTON_Y, false, currentPage > 0, mouseX, mouseY);
        drawPageButton(left() + BUTTON_NEXT_X, top() + BUTTON_Y, true, currentPage + 1 < pageCount(), mouseX, mouseY);
    }

    private void drawPageButton(final int x, final int y, final boolean forward, final boolean enabled,
                                final int mouseX, final int mouseY) {
        final boolean hovered = mouseX >= x && mouseX < x + BUTTON_WIDTH
            && mouseY >= y && mouseY < y + BUTTON_HEIGHT;
        // Fabric's sheet: hovering moves 20 across, disabled moves 12 down, the forward arrow is the
        // 10 pixels after the back one. A disabled button has no hover state.
        final int u = enabled && hovered ? 20 : 0;
        final int v = enabled ? 0 : BUTTON_HEIGHT;

        bind(BUTTONS_TEXTURE);
        drawTexture(x, y, u + (forward ? BUTTON_WIDTH : 0), v, BUTTON_WIDTH, BUTTON_HEIGHT);

        if (hovered) {
            pageTooltip = "Page " + (currentPage + 1) + "/" + pageCount();
        }
    }

    /** Beta's own button click, the one {@code Screen} plays when a {@code ButtonWidget} is pressed. */
    private void playClick() {
        minecraft.soundManager.playSound("random.click", 1.0F, 1.0F);
    }

    /** Set while drawing a hovered page button; drawn after the panel so it is not covered. */
    private String pageTooltip;

    /** Drawn in the panel's own coordinate space by {@code HandledScreen}, as vanilla titles are. */
    @Override
    protected void drawForeground() {
        if (groups.isEmpty()) {
            return;
        }

        // Vanilla calls this with item lighting off, but the "items no longer draw under container
        // text" fix (ours or UniTweaks') calls it earlier, while lighting is still on, and lit text
        // comes out grey. Handled here because only one of those call sites is ours to patch.
        final boolean lit = retroapi$drawnLit();
        if (lit) {
            Lighting.turnOff();
        }

        // Modern hides the title only on the inventory tab.
        if (!isInventoryTab()) {
            textRenderer.draw(groups.get(selectedGroup).getDisplayName().getString(), 8, 6, 0x404040);
        }

        if (isSearchTab()) {
            // Modern's box is focused the whole time the tab is open; here an overlay's box can take
            // the keyboard, and then this one draws no cursor.
            searchField.setFocused(searchFocused);
            searchField.render(SEARCH_X, SEARCH_Y);
        }

        if (lit) {
            // Only the enable bits, NOT Lighting.turnOn(): that re-issues glLight, whose directions
            // depend on the modelview, and the rotation they were aimed under has been popped.
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_LIGHT0);
            GL11.glEnable(GL11.GL_LIGHT1);
            GL11.glEnable(GL11.GL_COLOR_MATERIAL);
        }
    }

    /**
     * Whether the early-foreground fix is in force, i.e. this is drawn inside the lit part of the
     * render. Asked of the setting, not {@code glIsEnabled}: a replacement renderer may stub that
     * entry point and always answer false.
     */
    private static boolean retroapi$drawnLit() {
        return drawnLit.getAsBoolean();
    }

    /** Set by whoever applies the early-foreground fix (RetroTweaks); RetroAPI alone never does. */
    public static BooleanSupplier drawnLit = () -> false;

    @Override
    public void tick() {
        super.tick();
        ticks++;
        searchField.tick();
    }

    /** {@code drawBackground} is not handed the pointer, and the buttons need it for their hover state. */
    private int lastMouseX;
    private int lastMouseY;

    @Override
    public void render(final int mouseX, final int mouseY, final float delta) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        if (searchFocused && RetroScreenOverlays.hasTextFocus(this)) {
            searchFocused = false;
        }

        if (scrolling) {
            // Dragging the knob: modern maps the pointer onto the track, less the knob height.
            scrollOffs = Math.max(0.0F, Math.min(1.0F,
                (mouseY - (top() + 18) - SCROLLER_HEIGHT / 2.0F) / (112.0F - SCROLLER_HEIGHT - 2.0F)));
            updateSlots();
        }

        // Beta reports presses and releases only, so a drag-selection follows the held button here.
        if (selecting) {
            if (Mouse.isButtonDown(0)) {
                searchField.click(mouseX - left() - SEARCH_X, true);
            } else {
                selecting = false;
            }
        }

        super.render(mouseX, mouseY, delta);

        // Tab tooltips sit above everything, including the item tooltips vanilla just drew; not
        // under an overlay, which draws its own.
        if (overlayOwns(mouseX, mouseY)) {
            return;
        }
        if (pageTooltip != null) {
            drawItemStyleTooltip(pageTooltip, mouseX, mouseY);
        } else {
            drawTabTooltip(mouseX, mouseY);
        }
    }

    private void drawTabTooltip(final int mouseX, final int mouseY) {
        for (int index = 0; index < groups.size(); index++) {
            if (!isTabVisible(index)) {
                continue;
            }
            final int x = left() + tabX(index);
            final int y = tabScreenY(index);
            // Modern's hover box is inset three pixels on each side of the tab.
            if (mouseX >= x + 3 && mouseX < x + 3 + 21 && mouseY >= y + 3 && mouseY < y + 3 + 27) {
                drawItemStyleTooltip(groups.get(index).getDisplayName().getString(), mouseX, mouseY);
                return;
            }
        }
    }

    /**
     * A tooltip drawn the way beta draws an item slot's: same offsets, padding, gradient box and
     * shadowed text, with lighting and the depth test off first so the text is not drawn under the
     * box or the block models in the slots.
     */
    private void drawItemStyleTooltip(final String text, final int mouseX, final int mouseY) {
        if (text == null || text.isEmpty()) {
            return;
        }

        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);

        final int x = mouseX + 12;
        final int y = mouseY - 12;
        final int width = textRenderer.getWidth(text);
        fillGradient(x - 3, y - 3, x + width + 3, y + 8 + 3, 0xC0000000, 0xC0000000);
        textRenderer.drawWithShadow(text, x, y, -1);

        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }

    // --- input --------------------------------------------------------------------------------------

    /** The draggable part of the scrollbar: the whole track {@code 18..130}, as modern has it. */
    private boolean insideScrollbar(final int mouseX, final int mouseY) {
        // The inventory tab draws no scrollbar, and its destroy slot at (173, 112) sits under the
        // track: claiming the area there would swallow clicks on the bin.
        if (isInventoryTab()) {
            return false;
        }

        final int x = left() + 175;
        final int top = top() + 18;
        final int bottom = top() + 130;
        return mouseX >= x && mouseX < x + SCROLLER_WIDTH && mouseY >= top && mouseY < bottom;
    }

    @Override
    protected void mouseClicked(final int mouseX, final int mouseY, final int button) {
        // A click on an overlay (NEI's panel, its search box, a drop-down over the tabs) is the
        // overlay's: none of this screen's widgets, and the base class passes it to the overlay.
        if (button == 0 && !overlayOwns(mouseX, mouseY)) {
            // A page button swallows the click either way, but a greyed one does nothing and stays
            // silent.
            if (pageCount() > 1 && mouseY >= top() + BUTTON_Y && mouseY < top() + BUTTON_Y + BUTTON_HEIGHT) {
                if (mouseX >= left() + BUTTON_PREVIOUS_X && mouseX < left() + BUTTON_PREVIOUS_X + BUTTON_WIDTH) {
                    if (currentPage > 0) {
                        playClick();
                        switchToPage(currentPage - 1);
                    }
                    return;
                }
                if (mouseX >= left() + BUTTON_NEXT_X && mouseX < left() + BUTTON_NEXT_X + BUTTON_WIDTH) {
                    if (currentPage + 1 < pageCount()) {
                        playClick();
                        switchToPage(currentPage + 1);
                    }
                    return;
                }
            }

            if (isSearchTab() && insideSearchBox(mouseX, mouseY)) {
                searchField.click(mouseX - left() - SEARCH_X, RetroKeys.isShiftDown());
                selecting = true;
                focusSearch();
                return;
            }

            for (int index = 0; index < groups.size(); index++) {
                if (!isTabVisible(index)) {
                    continue;
                }
                final int x = left() + tabX(index);
                final int y = tabScreenY(index);
                if (mouseX >= x && mouseX <= x + TAB_WIDTH && mouseY >= y && mouseY <= y + TAB_HEIGHT) {
                    selectedGroup = index;
                    searchField.setText("");
                    refresh();
                    if (isSearchTab()) {
                        focusSearch();
                    }
                    return;
                }
            }

            if (insideScrollbar(mouseX, mouseY)) {
                scrolling = canScroll();
                return;
            }
        }

        // A click anywhere else on the search tab (a result, the panel, outside it) takes the keyboard
        // off the search box, as a click outside any modern text field does; number keys then swap
        // into the hotbar instead of typing. Clicking the box, or picking the tab again, focuses it.
        if (isSearchTab() && !overlayOwns(mouseX, mouseY) && !insideSearchBox(mouseX, mouseY)) {
            searchFocused = false;
        }

        // Everything else is a slot click, which is vanilla's job.
        super.mouseClicked(mouseX, mouseY, button);
    }

    /**
     * Which hotbar slot a key means, or -1. Falls back to the typed character because a
     * character-only event carries no usable key code and must still be recognised (and swallowed).
     */
    private static int retroapi$hotbarDigit(final char typed, final int keyCode) {
        if (keyCode >= KEY_1 && keyCode <= KEY_1 + NUM_COLS - 1) {
            return keyCode - KEY_1;
        }
        return typed >= '1' && typed <= '9' ? typed - '1' : -1;
    }

    /** Beta's own hit box, which {@code HandledScreen} keeps private: a pixel of slop on each side. */
    private int hoveredSlotId(final int mouseX, final int mouseY) {
        final int x = mouseX - left();
        final int y = mouseY - top();

        for (int id = 0; id < handler.slots.size(); id++) {
            final Slot slot = handler.slots.get(id);
            if (x >= slot.x - 1 && x < slot.x + 17 && y >= slot.y - 1 && y < slot.y + 17) {
                return id;
            }
        }
        return -1;
    }

    private boolean insideSearchBox(final int mouseX, final int mouseY) {
        final int x = left() + SEARCH_X;
        final int y = top() + SEARCH_Y;
        return mouseX >= x && mouseX < x + SEARCH_WIDTH && mouseY >= y && mouseY < y + SEARCH_HEIGHT;
    }

    @Override
    protected void mouseReleased(final int mouseX, final int mouseY, final int button) {
        super.mouseReleased(mouseX, mouseY, button);
        if (button == 0) {
            scrolling = false;
            selecting = false;
        }
    }

    @Override
    protected void keyPressed(final char typed, final int keyCode) {
        // A key aimed at the item under the pointer (NEI's recipe/usage keys, its panel's hotbar
        // digits) comes before any text box, focused or not.
        if (RetroScreenOverlays.hoverKeyPressed(this, typed, keyCode)) {
            return;
        }

        // Modern's hotbar swap: a number key over any slot puts what is under the pointer into that
        // hotbar slot. While a slot is hovered the number is always swallowed, whatever the swap did,
        // because a key can arrive twice (the press, and on some backends a character-only echo);
        // the same-tick guard stops the echo swapping a second time and undoing the first.
        // The hovered slot wins over a focused search box (this one or an overlay's): over a slot the
        // digit swaps, elsewhere it is text.
        final int digit = retroapi$hotbarDigit(typed, keyCode);
        if (digit >= 0) {
            final int hovered = hoveredSlotId(lastMouseX, lastMouseY);
            if (hovered >= 0) {
                if (ticks != lastSwapTick || digit != lastSwapDigit) {
                    creativeHandler.swapToHotbar(hovered, digit);
                    lastSwapTick = ticks;
                    lastSwapDigit = digit;
                }
                return;
            }
        }

        // An overlay's text box has the keyboard: every other key is its, none of the shortcuts below
        // (page keys, the inventory key) and not this screen's search box. The base
        // class is where the overlay reads keys.
        if (RetroScreenOverlays.hasTextFocus(this)) {
            searchFocused = false;
            super.keyPressed(typed, keyCode);
            return;
        }

        if (keyCode == RetroKeys.PAGE_UP) {
            switchToPage(currentPage - 1);
            return;
        }
        if (keyCode == RetroKeys.PAGE_DOWN) {
            switchToPage(currentPage + 1);
            return;
        }

        // The search field only exists on the search tab; elsewhere the keys belong to vanilla, so E
        // still closes the screen. Results are rebuilt only when the key actually changed the text.
        // Unfocused (an overlay's box took the keyboard and let go), the keys are vanilla's too.
        if (isSearchTab() && searchFocused) {
            final String before = searchField.getText();
            if (searchField.keyPressed(typed, keyCode)) {
                if (!before.equals(searchField.getText())) {
                    refresh();
                }
                return;
            }

            // While searching, every key the box did not take is swallowed too; only Escape reaches
            // the base class (it closes). Backends that split a press into a key-only event
            // (code, '\0') and a character-only event (0, 'o') - RetroDragon's SDL window does -
            // would otherwise hand the bare key code to every HandledScreen.keyPressed hook: NEI's
            // hide key (O), its recipe/usage keys away from an item (over one they were taken above), the
            // inventory key, any mod's keybind check.
            if (keyCode != RetroKeys.ESCAPE) {
                return;
            }
        }

        super.keyPressed(typed, keyCode);
    }

    /** Beta routes every mouse event through here, wheel included. */
    @Override
    public void onMouseEvent() {
        super.onMouseEvent();

        final int wheel = Mouse.getEventDWheel();
        if (wheel == 0 || isInventoryTab() || !canScroll()) {
            return;
        }
        // Over an overlay (NEI's item panel) the wheel is the overlay's alone.
        final int mouseX = Mouse.getEventX() * width / minecraft.displayWidth;
        final int mouseY = height - Mouse.getEventY() * height / minecraft.displayHeight - 1;
        if (overlayOwns(mouseX, mouseY)) {
            return;
        }
        scrollOffs = Math.max(0.0F, Math.min(1.0F, scrollOffs - (wheel > 0 ? 1.0F : -1.0F) / offscreenRows()));
        updateSlots();
    }
}
