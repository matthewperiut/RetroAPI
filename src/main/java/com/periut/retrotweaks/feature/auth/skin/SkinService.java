package com.periut.retrotweaks.feature.auth.skin;

import com.periut.retrotweaks.RetroTweaks;
import com.periut.retrotweaks.config.Config;
import com.periut.retrotweaks.feature.auth.profile.GameProfile;
import com.periut.retrotweaks.feature.auth.profile.PlayerProfile;
import com.periut.retrotweaks.feature.auth.profile.provider.MineToolsProfileProvider;
import com.periut.retrotweaks.feature.auth.profile.provider.MojangProfileProvider;
import com.periut.retrotweaks.feature.auth.profile.provider.ProfileProvider;
import com.periut.retrotweaks.feature.auth.skin.data.PlayerEntitySkinData;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;

public class SkinService {
    public static final String STEVE_TEXTURE = "/assets/retrotweaks/mob/steve.png";
    public static final String ALEX_TEXTURE = "/assets/retrotweaks/mob/alex.png";

    private static final SkinService INSTANCE = new SkinService();
    private final ConcurrentMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();
    /** A failed lookup is not repeated for this long; after it, the next time the player appears tries again. */
    private static final long RETRY_AFTER_MS = 60_000;

    private final Map<String, PlayerProfile> profiles = new ConcurrentHashMap<>();
    private final Map<String, Long> failedAt = new ConcurrentHashMap<>();
    private final List<ProfileProvider> providers = List.of(new MineToolsProfileProvider(), new MojangProfileProvider());

    public static SkinService getInstance() {
        return INSTANCE;
    }

    private void updatePlayer(PlayerEntity player, PlayerProfile playerProfile) {
        PlayerEntitySkinData skinData = (PlayerEntitySkinData) player;

        if (playerProfile == null) {
            RetroTweaks.LOGGER.debug("Profile not found for player {}, using default skin.", player.name);
            skinData.setTextureModel("default");
        } else {
            skinData.setTextureModel(playerProfile.textureModel());
            player.skinUrl = playerProfile.skinUrl();
            // Capes are a separate option: some players want the modern skin but not the cape.
            if (Config.MULTIPLAYER.renderCapes) {
                player.capeUrl = player.playerCapeUrl = playerProfile.capeUrl();
            }
        }

        // Makes the world renderer pick up the new skin/cape URLs.
        ((Minecraft) FabricLoader.getInstance().getGameInstance()).worldRenderer.notifyEntityAdded(player);
    }

    private boolean updatePlayer(PlayerEntity player) {
        if (!profiles.containsKey(player.name)) return false;
        updatePlayer(player, profiles.get(player.name));
        return true;
    }

    private void initOffline(PlayerEntity player) {
        ((PlayerEntitySkinData) player).setTextureModel("default");
    }

    /** Fetches and applies this player's skin and cape, unless the option is off. */
    public void init(PlayerEntity player) {
        if (!Config.MULTIPLAYER.fetchSkins) return;
        if (updatePlayer(player)) return;

        initOffline(player);

        (new Thread(() -> {
            try {
                init(player.name);
                updatePlayer(player);
            } catch (Exception e) {
                RetroTweaks.LOGGER.error("Error initializing profile for player {}", player.name, e);
                initOffline(player);
            }
        })).start();
    }

    public void init(String name) {
        if (!Config.MULTIPLAYER.fetchSkins) return;
        if (profiles.containsKey(name)) return;

        ReentrantLock lock = locks.computeIfAbsent(name, k -> new ReentrantLock());

        lock.lock();
        try {
            if (profiles.containsKey(name)) return;
            Long failed = failedAt.get(name);
            if (failed != null && System.currentTimeMillis() - failed < RETRY_AFTER_MS) return;

            for (ProfileProvider provider : providers) {
                GameProfile gameProfile;

                try {
                    gameProfile = provider.get(name).get();
                } catch (Exception e) {
                    RetroTweaks.LOGGER.warn("Profile lookup failed using {} for player {}: {}", provider.getClass().getSimpleName(), name, e.getMessage());
                    continue;
                }

                // A provider can know the name and still come back without textures (MineTools does when
                // its detail lookup fails); the next one may do better.
                if (gameProfile == null || gameProfile.getSkinUrl() == null) continue;

                try {
                    PlayerProfile playerProfile = new PlayerProfile(
                            UUID.fromString(gameProfile.getId()),
                            // null = no download; the renderer falls back to the bundled Steve/Alex texture.
                            gameProfile.getSkinUrl(),
                            gameProfile.getCapeUrl(),
                            gameProfile.getModel() != null ? gameProfile.getModel() : "default"
                    );

                    RetroTweaks.LOGGER.debug("[{}] Downloaded profile: {} ({})", provider.getProviderName(), gameProfile.getName(), gameProfile.getId());
                    profiles.put(name, playerProfile);
                } catch (Exception e) {
                    RetroTweaks.LOGGER.error("[{}] Failed to map GameProfile to PlayerProfile for player {}: {}", provider.getProviderName(), name, e.getMessage());
                    continue;
                }

                return;
            }

            // Not cached as an answer: one flaky lookup would otherwise mean the default skin all session.
            RetroTweaks.LOGGER.debug("No profile found for player {}, using the default skin for now.", name);
            failedAt.put(name, System.currentTimeMillis());
        } finally {
            lock.unlock();
        }
    }
}
