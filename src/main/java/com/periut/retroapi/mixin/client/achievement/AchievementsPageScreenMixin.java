package com.periut.retroapi.mixin.client.achievement;

import com.periut.retroapi.achievement.AchievementPage;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.achievement.Achievement;
import net.minecraft.achievement.Achievements;
import net.minecraft.client.gui.screen.AchievementsScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.resource.language.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Adds StationAPI-style multi-page navigation to the vanilla achievements screen, for RetroAPI's own
 * {@link AchievementPage} registry.
 *
 * <p>Applies with or without StationAPI: StationAPI's navigation only appears once ITS page registry
 * holds more than one page, and a RetroAPI page never enters that registry, so disabling this under
 * StationAPI would make RetroAPI pages unreachable. StationAPI's buttons stay dormant at its single
 * page while these drive RetroAPI's.
 *
 * <p>Intentionally SEPARATE from the atlas {@code AchievementsScreenMixin}'s {@code drawTexture
 * @Redirect}, and uses only COARSE injection points (method HEAD/TAIL). Per-page icon/line filtering
 * temporarily swaps {@link Achievements#ACHIEVEMENTS} (which {@code renderIcons} reads directly) to
 * the current page's list for the duration of the method.
 */
@Mixin(AchievementsScreen.class)
@Environment(EnvType.CLIENT)
public abstract class AchievementsPageScreenMixin extends Screen {

	// textRenderer/buttons/width/height are inherited from Screen and accessed directly, NOT via
	// @Shadow: Mixin would look for them on AchievementsScreen, where they are not declared.

	@Unique
	private static final int RETROAPI$PREV_BUTTON_ID = "retroapi:achievement_prev".hashCode();
	@Unique
	private static final int RETROAPI$NEXT_BUTTON_ID = "retroapi:achievement_next".hashCode();

	@Unique
	private List<Achievement> retroapi$savedAchievements;

	@SuppressWarnings("unchecked")
	@Inject(method = "init", at = @At("TAIL"))
	private void retroapi$addPageButtons(CallbackInfo ci) {
		if (AchievementPage.getPageCount() <= 1) return;
		this.buttons.add(new ButtonWidget(RETROAPI$PREV_BUTTON_ID, this.width / 2 - 113, this.height / 2 + 74, 20, 20, "<"));
		this.buttons.add(new ButtonWidget(RETROAPI$NEXT_BUTTON_ID, this.width / 2 - 93, this.height / 2 + 74, 20, 20, ">"));
	}

	@Inject(method = "buttonClicked", at = @At("HEAD"))
	private void retroapi$handlePageButtons(ButtonWidget button, CallbackInfo ci) {
		if (AchievementPage.getPageCount() <= 1) return;
		if (button.id == RETROAPI$PREV_BUTTON_ID) AchievementPage.prevPage();
		else if (button.id == RETROAPI$NEXT_BUTTON_ID) AchievementPage.nextPage();
	}

	/**
	 * The page's own name under the {@code </>} buttons, on every page (the implicit vanilla one reads
	 * "Minecraft"). Black with no exception for the default page, matching StationAPI's copy of this
	 * screen. An untranslated page falls back to its bare name: beta's {@code I18n} hands back the key.
	 */
	@Inject(method = "setTitle", at = @At("TAIL"))
	private void retroapi$drawPageTitle(CallbackInfo ci) {
		if (AchievementPage.getPageCount() <= 1) return;
		String name = AchievementPage.getCurrentPageName();
		String key = "gui.retroapi.achievementPage." + name;
		String text = I18n.getTranslation(key);
		if (text == null || text.equals(key)) {
			// Untranslated: the owning mod's display name reads better than "namespace.path".
			int dot = name.indexOf('.');
			text = dot < 0 ? name : net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(name.substring(0, dot))
				.map(mod -> mod.getMetadata().getName()).orElse(name);
		}
		this.textRenderer.draw(text, this.width / 2 - 69, this.height / 2 + 80, 0x000000);
	}

	// --- Per-page filtering: swap the static list renderIcons reads, then restore. ---

	@Inject(method = "renderIcons", at = @At("HEAD"))
	private void retroapi$filterToCurrentPage(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		// Not getPageCount() > 1: with every custom page hidden or disabled navigation has only the
		// vanilla page, and skipping the filter then drew the custom pages' achievements on it.
		if (!AchievementPage.hasCustomPages()) return;
		AchievementPage page = AchievementPage.getCurrentPage();
		retroapi$savedAchievements = Achievements.ACHIEVEMENTS;
		Achievements.ACHIEVEMENTS = page == null ? new ArrayList<>() : new ArrayList<>(page.getAchievements());
	}

	@Inject(method = "renderIcons", at = @At("RETURN"))
	private void retroapi$restoreAllAchievements(int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (retroapi$savedAchievements != null) {
			Achievements.ACHIEVEMENTS = retroapi$savedAchievements;
			retroapi$savedAchievements = null;
		}
	}
}
