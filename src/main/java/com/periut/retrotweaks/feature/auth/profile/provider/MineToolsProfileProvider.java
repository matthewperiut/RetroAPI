package com.periut.retrotweaks.feature.auth.profile.provider;

import com.periut.retrotweaks.RetroTweaks;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.periut.retrotweaks.feature.auth.profile.GameProfile;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;

/**
 * A ProfileProvider backed by the MineTools API: /uuid/{username} for the basic profile (UUID and
 * name), then /profile/{uuid} for the texture data (skin/cape URLs).
 */
public class MineToolsProfileProvider implements ProfileProvider {

    private static final String USER_AGENT = "MineToolsProfileProvider/1.0";
    private static final String UUID_ENDPOINT = "https://api.minetools.eu/uuid/";
    private static final String PROFILE_ENDPOINT = "https://api.minetools.eu/profile/";

    @Override
    public Future<GameProfile> get(String username) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String uuidUrl = UUID_ENDPOINT + username;
                JsonObject basicProfileJson = ProfileProvider.readJsonFromUrl(uuidUrl, USER_AGENT);
                if (basicProfileJson == null || !basicProfileJson.has("status")) {
                    RetroTweaks.LOGGER.debug("No valid response from {}", uuidUrl);
                    return null;
                }
                String status = basicProfileJson.get("status").getAsString();
                if (!"OK".equalsIgnoreCase(status)) {
                    RetroTweaks.LOGGER.debug("Status not OK for {}: {}", username, status);
                    return null;
                }

                String uuid = basicProfileJson.get("id").getAsString();
                String name = basicProfileJson.get("name").getAsString();

                String textureUrl = PROFILE_ENDPOINT + uuid;
                JsonObject detailJson = ProfileProvider.readJsonFromUrl(textureUrl, USER_AGENT);
                if (detailJson == null || !detailJson.has("raw")) {
                    RetroTweaks.LOGGER.debug("No valid response from {}", textureUrl);
                    return new GameProfile(uuid, name, null, null, null);
                }

                // /profile/{uuid} answers { "decoded": { "textures": { "SKIN": {"url"}, "CAPE": {"url"} } },
                //                           "raw": { "properties": [ { "value", "signature" } ] } }.
                JsonObject raw = detailJson.getAsJsonObject("raw");
                if (!raw.has("properties")) {
                    return new GameProfile(uuid, name, null, null, null);
                }

                JsonArray properties = raw.getAsJsonArray("properties");
                if (properties.size() == 0) {
                    return new GameProfile(uuid, name, null, null, null);
                }

                JsonObject textureProperty = properties.get(0).getAsJsonObject();
                String textureValue = textureProperty.get("value").getAsString();
                // Read, though unused, so a profile without a signature still fails this provider.
                textureProperty.get("signature").getAsString();

                JsonObject decoded = detailJson.getAsJsonObject("decoded");
                JsonObject textures = decoded.getAsJsonObject("textures");

                String skinUrl = null;
                if (textures.has("SKIN")) {
                    JsonObject skinObj = textures.getAsJsonObject("SKIN");
                    if (skinObj.has("url")) {
                        skinUrl = skinObj.get("url").getAsString();
                    }
                }

                String capeUrl = null;
                if (textures.has("CAPE")) {
                    JsonObject capeObj = textures.getAsJsonObject("CAPE");
                    if (capeObj.has("url")) {
                        capeUrl = capeObj.get("url").getAsString();
                    }
                }

                return new GameProfile(uuid, name, textureValue, capeUrl, skinUrl);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Override
    public String getProviderName() {
        return "MineToolsAPI";
    }
}
