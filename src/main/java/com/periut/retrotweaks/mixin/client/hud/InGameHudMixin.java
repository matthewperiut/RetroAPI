/*
 * Ported from HudTweaks by Telvarost. Chat scrolling and chat history size are left out on purpose -
 * see TEXT_FEATURES.txt.
 */
package com.periut.retrotweaks.mixin.client.hud;

import com.periut.retrotweaks.client.gui.ConfigScreen;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.config.Enums;
import com.periut.retrotweaks.feature.hud.HudLayout;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.resource.language.TranslationStorage;
import net.minecraft.client.util.ScreenScaler;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Random;

@Environment(EnvType.CLIENT)
@Mixin(InGameHud.class)
public abstract class InGameHudMixin extends DrawContext {

    @Shadow private Minecraft minecraft;
    @Shadow private List messages;
    @Shadow private Random random;
    @Shadow private int overlayRemaining;
    @Shadow private String overlayMessage;

    @Shadow protected abstract void renderHotbarItem(int slot, int x, int y, float f);
    @Unique private int prevSelectedSlot = 0;
    @Unique private int scaledWidth    = 0;
    @Unique private int scaledHeight   = 0;
    @Unique private boolean isHotbarRaised = false;
    @Unique private boolean hotbarVisibility  = true;
    @Unique private int xOffsetHotbar  = 0;
    @Unique private int yOffsetHotbar  = 0;
    @Unique private boolean heartsVisibility  = true;
    @Unique private int xOffsetHearts  = 0;
    @Unique private int yOffsetHearts  = 0;
    @Unique private boolean armorVisibility   = true;
    @Unique private int xOffsetArmor   = 0;
    @Unique private int yOffsetArmor   = 0;
    @Unique private boolean oxygenVisibility  = true;
    @Unique private int xOffsetOxygen  = 0;
    @Unique private int yOffsetOxygen  = 0;
    @Unique private boolean overlayVisibility = true;
    @Unique private int xOffsetOverlay = 0;
    @Unique private int yOffsetOverlay = 0;

    /** Matches the vanilla hotbar's 20px slot pitch, so grid lines land on real HUD units. */
    @Unique private static final int PREVIEW_GRID_SPACING = 20;
    /** Grey, ~50% opaque - dims the world without hiding it. */
    @Unique private static final int PREVIEW_DIM_COLOR = 0x80202020;
    @Unique private static final int PREVIEW_GRID_COLOR = 0x28FFFFFF;
    /** Centre lines and screen edges: the six anchors a HorizontalPosition/VerticalPosition can target. */
    @Unique private static final int PREVIEW_AXIS_COLOR = 0x90FFD040;

    /** Recomputes the layout only when the window size or the config changed. */
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    public void retrotweaks$render(float tickDelta, boolean screenOpen, int mouseX, int mouseY, CallbackInfo ci) {
        ScreenScaler screenScaler = new ScreenScaler(this.minecraft.options, this.minecraft.displayWidth, this.minecraft.displayHeight);

        if (  (scaledWidth != screenScaler.getScaledWidth())
           || (scaledHeight != screenScaler.getScaledHeight())
           || (HudLayout.configUpdated)
           )
        {
            scaledWidth = screenScaler.getScaledWidth();
            scaledHeight = screenScaler.getScaledHeight();
            HudLayout.configUpdated = false;

            Config.HudPositions positions = Config.HUD.positions;
            int statusBarShift = positions.putStatusBarIconsBelowHotbar ? 33 : 0;
            int oxygenShift = positions.putStatusBarIconsBelowHotbar ? 51 : 0;
            int overlayShift = positions.putOverlayMessagesBelowHotbar ? 74 : 0;

            if (Enums.HudPositioning.SIMPLE == positions.hudPositioningSystem) {
                // One element moves the whole HUD; when hidden the offsets keep their last values.
                boolean visible = positions.simple.visible;
                if (visible) {
                    int xOffset = retrotweaks$xOffset(positions.simple);
                    int yOffset = retrotweaks$yOffset(positions.simple);

                    xOffsetHotbar = xOffsetHearts = xOffsetArmor = xOffsetOxygen = xOffsetOverlay = xOffset;
                    yOffsetHotbar  = yOffset;
                    yOffsetHearts  = yOffset + statusBarShift;
                    yOffsetArmor   = yOffset + statusBarShift;
                    yOffsetOxygen  = yOffset + oxygenShift;
                    yOffsetOverlay = yOffset + overlayShift;
                    isHotbarRaised = retrotweaks$isRaised(positions.simple, yOffset);
                }
                hotbarVisibility = heartsVisibility = armorVisibility = oxygenVisibility = overlayVisibility = visible;
            } else if (Enums.HudPositioning.ADVANCED == positions.hudPositioningSystem) {
                // A hidden element sits at offset 0; isHotbarRaised only changes while the hotbar shows.
                hotbarVisibility = positions.hotbar.visible;
                xOffsetHotbar = hotbarVisibility ? retrotweaks$xOffset(positions.hotbar) : 0;
                yOffsetHotbar = hotbarVisibility ? retrotweaks$yOffset(positions.hotbar) : 0;
                if (hotbarVisibility) {
                    isHotbarRaised = retrotweaks$isRaised(positions.hotbar, yOffsetHotbar);
                }

                heartsVisibility = positions.hearts.visible;
                xOffsetHearts = heartsVisibility ? retrotweaks$xOffset(positions.hearts) : 0;
                yOffsetHearts = heartsVisibility ? retrotweaks$yOffset(positions.hearts) + statusBarShift : 0;

                armorVisibility = positions.armor.visible;
                xOffsetArmor = armorVisibility ? retrotweaks$xOffset(positions.armor) : 0;
                yOffsetArmor = armorVisibility ? retrotweaks$yOffset(positions.armor) + statusBarShift : 0;

                oxygenVisibility = positions.oxygen.visible;
                xOffsetOxygen = oxygenVisibility ? retrotweaks$xOffset(positions.oxygen) : 0;
                yOffsetOxygen = oxygenVisibility ? retrotweaks$yOffset(positions.oxygen) + oxygenShift : 0;

                overlayVisibility = positions.overlayMessage.visible;
                xOffsetOverlay = overlayVisibility ? retrotweaks$xOffset(positions.overlayMessage) : 0;
                yOffsetOverlay = overlayVisibility ? retrotweaks$yOffset(positions.overlayMessage) + overlayShift : 0;
            } else {
                // Enums.HudPositioning.DISABLED
                isHotbarRaised = false;
                xOffsetHotbar = xOffsetHearts = xOffsetArmor = xOffsetOxygen = xOffsetOverlay = 0;
                yOffsetHotbar = yOffsetHearts = yOffsetArmor = yOffsetOxygen = yOffsetOverlay = 0;
                hotbarVisibility = heartsVisibility = armorVisibility = oxygenVisibility = overlayVisibility = true;
            }

            // Published for the HUD-position editor (ConfigScreen drag-to-move, see HudEditorMath);
            // write-only from here.
            HudLayout.scaledWidth    = scaledWidth;
            HudLayout.scaledHeight   = scaledHeight;
            HudLayout.hotbarVisible  = hotbarVisibility;
            HudLayout.heartsVisible  = heartsVisibility;
            HudLayout.armorVisible   = armorVisibility;
            HudLayout.oxygenVisible  = oxygenVisibility;
            HudLayout.overlayVisible = overlayVisibility;
            HudLayout.xOffsetHotbar  = xOffsetHotbar;
            HudLayout.yOffsetHotbar  = yOffsetHotbar;
            HudLayout.xOffsetHearts  = xOffsetHearts;
            HudLayout.yOffsetHearts  = yOffsetHearts;
            HudLayout.xOffsetArmor   = xOffsetArmor;
            HudLayout.yOffsetArmor   = yOffsetArmor;
            HudLayout.xOffsetOxygen  = xOffsetOxygen;
            HudLayout.yOffsetOxygen  = yOffsetOxygen;
            HudLayout.xOffsetOverlay = xOffsetOverlay;
            HudLayout.yOffsetOverlay = yOffsetOverlay;
        }
    }

    /** Horizontal shift from the vanilla (centred) position; 91 is half the hotbar's width. */
    @Unique private int retrotweaks$xOffset(Config.HudElement element) {
        int xOffset = 0;
        if (Enums.HorizontalPosition.LEFT == element.horizontal) {
            xOffset = 91 - (scaledWidth / 2);
        } else if (Enums.HorizontalPosition.RIGHT == element.horizontal) {
            xOffset = -91 + (scaledWidth / 2) + (scaledWidth % 2);
        }
        return xOffset + element.horizontalOffset;
    }

    /** Vertical shift from the vanilla (bottom) position; 22 is the hotbar's height. */
    @Unique private int retrotweaks$yOffset(Config.HudElement element) {
        int yOffset = 0;
        if (Enums.VerticalPosition.TOP == element.vertical) {
            yOffset = 22 - (scaledHeight);
        } else if (Enums.VerticalPosition.CENTERED == element.vertical) {
            yOffset = 11 - (scaledHeight / 2) - (scaledHeight % 2);
        }
        return yOffset + element.verticalOffset;
    }

    @Unique private static boolean retrotweaks$isRaised(Config.HudElement element, int yOffset) {
        return Enums.VerticalPosition.TOP == element.vertical
            || Enums.VerticalPosition.CENTERED == element.vertical
            || 0 > yOffset;
    }

    /**
     * Backdrop (dim + alignment grid) for the live HUD-position preview, shown only while the
     * "HUD Positions" config page or one of its subsections is open
     * ({@link ConfigScreen#isHudPositionsScreen()}). The real HUD then draws on top at its real
     * offsets, so this never touches them.
     *
     * <p>Injected after {@code GameRenderer.setupHudRender()}, not at {@code HEAD}: that call sets
     * up the 2D ortho projection {@code fill}/{@code drawHorizontalLine}/{@code drawVerticalLine}
     * need; earlier the world pass's 3D matrix is still active. Depth test is off because a quad
     * with no zOffset would otherwise win against the hotbar's zOffset=-90 background and hide it.
     */
    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/GameRenderer;setupHudRender()V",
                    shift = At.Shift.AFTER
            )
    )
    private void retrotweaks$renderPositionPreview(float tickDelta, boolean screenOpen, int mouseX, int mouseY, CallbackInfo ci) {
        if (!screenOpen) return;
        if (!(this.minecraft.currentScreen instanceof ConfigScreen configScreen) || !configScreen.isHudPositionsScreen()) return;

        ScreenScaler screenScaler = new ScreenScaler(this.minecraft.options, this.minecraft.displayWidth, this.minecraft.displayHeight);
        int width = screenScaler.getScaledWidth();
        int height = screenScaler.getScaledHeight();

        // Depth test + mask are restored below; colour is reset to opaque white because every
        // vanilla HUD draw right after this expects it. No texture is bound.
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);

        this.fill(0, 0, width, height, PREVIEW_DIM_COLOR);

        for (int x = PREVIEW_GRID_SPACING; x < width; x += PREVIEW_GRID_SPACING) {
            this.drawVerticalLine(x, 0, height, PREVIEW_GRID_COLOR);
        }
        for (int y = PREVIEW_GRID_SPACING; y < height; y += PREVIEW_GRID_SPACING) {
            this.drawHorizontalLine(0, width, y, PREVIEW_GRID_COLOR);
        }

        this.drawVerticalLine(width / 2, 0, height, PREVIEW_AXIS_COLOR);
        this.drawHorizontalLine(0, width, height / 2, PREVIEW_AXIS_COLOR);
        this.drawHorizontalLine(0, width, 0, PREVIEW_AXIS_COLOR);
        this.drawHorizontalLine(0, width, height - 1, PREVIEW_AXIS_COLOR);
        this.drawVerticalLine(0, 0, height, PREVIEW_AXIS_COLOR);
        this.drawVerticalLine(width - 1, 0, height, PREVIEW_AXIS_COLOR);

        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;isFancyGraphicsEnabled()Z"
            )
    )
    private boolean retrotweaks$renderVignette(Operation<Boolean> original) {
        return !Config.HUD.disableVignette && original.call();
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V",
                    ordinal = 0
            ), require = 0)
    private void retrotweaks$renderHotbar(InGameHud instance, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (hotbarVisibility) {
            x += xOffsetHotbar;
            y += yOffsetHotbar;
            original.call(instance, x, y, u, v, width, height);
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V",
                    ordinal = 1
            ), require = 0)
    private void retrotweaks$renderSelectedItemBorder(InGameHud instance, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (hotbarVisibility) {
            x += xOffsetHotbar;
            y += yOffsetHotbar;

            if (isHotbarRaised) {
                height += 2;
            }

            original.call(instance, x, y, u, v, width, height);
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V",
                    ordinal = 3
            ), require = 0)
    private void retrotweaks$renderArmor1(InGameHud instance, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (armorVisibility) {
            x += xOffsetArmor;
            y += yOffsetArmor;
            original.call(instance, x, y, u, v, width, height);
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V",
                    ordinal = 4
            ), require = 0)
    private void retrotweaks$renderArmor2(InGameHud instance, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (armorVisibility) {
            x += xOffsetArmor;
            y += yOffsetArmor;
            original.call(instance, x, y, u, v, width, height);
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V",
                    ordinal = 5
            ), require = 0)
    private void retrotweaks$renderArmor3(InGameHud instance, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (armorVisibility) {
            x += xOffsetArmor;
            y += yOffsetArmor;
            original.call(instance, x, y, u, v, width, height);
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V",
                    ordinal = 6
            ), require = 0)
    private void retrotweaks$renderHearts1(InGameHud instance, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (heartsVisibility) {
            x += xOffsetHearts;
            y += yOffsetHearts;
            original.call(instance, x, y, u, v, width, height);
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V",
                    ordinal = 7
            ), require = 0)
    private void retrotweaks$renderHearts2(InGameHud instance, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (heartsVisibility) {
            x += xOffsetHearts;
            y += yOffsetHearts;
            original.call(instance, x, y, u, v, width, height);
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V",
                    ordinal = 8
            ), require = 0)
    private void retrotweaks$renderHearts3(InGameHud instance, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (heartsVisibility) {
            x += xOffsetHearts;
            y += yOffsetHearts;
            original.call(instance, x, y, u, v, width, height);
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V",
                    ordinal = 9
            ), require = 0)
    private void retrotweaks$renderHearts4(InGameHud instance, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (heartsVisibility) {
            x += xOffsetHearts;
            y += yOffsetHearts;
            original.call(instance, x, y, u, v, width, height);
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V",
                    ordinal = 10
            ), require = 0)
    private void retrotweaks$renderHearts5(InGameHud instance, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (heartsVisibility) {
            x += xOffsetHearts;
            y += yOffsetHearts;
            original.call(instance, x, y, u, v, width, height);
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V",
                    ordinal = 11
            ), require = 0)
    private void retrotweaks$renderOxygen1(InGameHud instance, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (oxygenVisibility) {
            x += xOffsetOxygen;
            y += yOffsetOxygen;
            original.call(instance, x, y, u, v, width, height);
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTexture(IIIIII)V",
                    ordinal = 12
            ), require = 0)
    private void retrotweaks$renderOxygen2(InGameHud instance, int x, int y, int u, int v, int width, int height, Operation<Void> original) {
        if (oxygenVisibility) {
            x += xOffsetOxygen;
            y += yOffsetOxygen;
            original.call(instance, x, y, u, v, width, height);
        }
    }

    @ModifyConstant(
            method = "render",
            constant = @Constant(intValue = 200), require = 0)
    private int retrotweaks$renderChatFadeTime(int value) {
        return (Config.HUD.chatFadeTime * 2);
    }

    @ModifyConstant(
            method = "render",
            constant = @Constant(doubleValue = 200.0), require = 0)
    private double retrotweaks$renderChatFadeTimeDivisor(double value) {
        return (Config.HUD.chatFadeTime * 2);
    }

    // The crosshair draw (drawTexture ordinal 2) lives in CrosshairRenderMixin, not here: it needs
    // priority 1100 to sit outside UniTweaks' wrap of the same call - see that class's doc.

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V",
                    ordinal = 2
            ), require = 0)
    public void retrotweaks$renderDrawCoordinate_X(InGameHud instance, TextRenderer textRenderer, String s, int i, int j, int k, Operation<Void> original) {
        original.call(instance, textRenderer, retrotweaks$coordinateText("x", s), i, j, k);
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V",
                    ordinal = 3
            ), require = 0)
    public void retrotweaks$renderDrawCoordinate_Y(InGameHud instance, TextRenderer textRenderer, String s, int i, int j, int k, Operation<Void> original) {
        original.call(instance, textRenderer, retrotweaks$coordinateText("y", s), i, j, k);
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V",
                    ordinal = 4
            ), require = 0)
    public void retrotweaks$renderDrawCoordinate_Z(InGameHud instance, TextRenderer textRenderer, String s, int i, int j, int k, Operation<Void> original) {
        original.call(instance, textRenderer, retrotweaks$coordinateText("z", s), i, j, k);
    }

    @Unique private String retrotweaks$coordinateText(String axis, String vanilla) {
        if (Enums.CoordinateDisplay.HIDE == Config.HUD.debug.coordinateDisplay) {
            return "";
        } else if (Enums.CoordinateDisplay.RANDOMIZE == Config.HUD.debug.coordinateDisplay) {
            return axis + ": " + random.nextDouble(-10000, 10000);
        }
        return vanilla;
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/hud/InGameHud;renderHotbarItem(IIIF)V"
            )
    )
    public void retrotweaks$renderHotbarItem(InGameHud instance, int slot, int x, int y, float f, Operation<Void> original) {
        if (hotbarVisibility) {
            x += xOffsetHotbar;
            y += yOffsetHotbar;
            original.call(instance, slot, x, y, f);
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/platform/Lighting;turnOff()V"
            )
    )
    public void retrotweaks$glClearAndItemSelectedTooltip(Operation<Void> original) {
        original.call();

        if (Config.HUD.enableHotbarBlockRenderingFix) {
            GL11.glClear(256);
        }

        if (Config.HUD.enableHotbarItemSelectionTooltips) {
            PlayerInventory playerInventory = this.minecraft.player.inventory;
            if (prevSelectedSlot != playerInventory.selectedSlot) {
                prevSelectedSlot = playerInventory.selectedSlot;
                ItemStack selectedItemStack = playerInventory.getSelectedItem();
                if (null != selectedItemStack) {
                    TranslationStorage translationStorage = TranslationStorage.getInstance();
                    this.overlayMessage = translationStorage.get(selectedItemStack.getTranslationKey() + ".name");
                    this.overlayRemaining = Config.HUD.hotbarItemSelectionFadeTime;
                }
            }
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/lwjgl/opengl/GL11;glTranslatef(FFF)V",
                    ordinal = 1
            ), require = 0)
    public void retrotweaks$overlayMesssagePosition(float x, float y, float z, Operation<Void> original) {
        x += xOffsetOverlay;
        y += yOffsetOverlay;
        original.call(x, y, z);
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/font/TextRenderer;draw(Ljava/lang/String;III)V"
            )
    )
    public void retrotweaks$overlayMesssagePosition(TextRenderer instance, String text, int x, int y, int color, Operation<Void> original) {
        if (overlayVisibility) {
            original.call(instance, text, x, y, color);
        }
    }

    @Inject(method = "render", at = @At("RETURN"), cancellable = true)
    public void retrotweaks$renderXboxButtons(float f, boolean bl, int i, int j, CallbackInfo ci) {
        if (Config.HUD.drawXboxXAndYButtons) {
            ScreenScaler var5 = new ScreenScaler(this.minecraft.options, this.minecraft.displayWidth, this.minecraft.displayHeight);
            int var7 = var5.getScaledHeight();
            GL11.glBindTexture(3553 /* GL_TEXTURE_2D */, minecraft.textureManager.getTextureId("/assets/retrotweaks/button_icons.png"));
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            drawTexture(10, var7 - 30, (2 % 12) * 20, (2 / 12) * 20, 20, 20);
            TextRenderer var8 = this.minecraft.textRenderer;
            var8.drawWithShadow("Crafting", 31, var7 - 24, 16777215);
            GL11.glBindTexture(3553 /* GL_TEXTURE_2D */, minecraft.textureManager.getTextureId("/assets/retrotweaks/button_icons.png"));
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            drawTexture(78, var7 - 30, (3 % 12) * 20, (3 / 12) * 20, 20, 20);
            var8.drawWithShadow("Inventory", 99, var7 - 24, 16777215);
        }
    }
}
