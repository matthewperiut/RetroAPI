package com.periut.retrotweaks.feature.auth.profile.provider;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.periut.retrotweaks.feature.auth.profile.GameProfile;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;

/** Fetches profile data from Mojang's public API. */
public class MojangProfileProvider implements ProfileProvider {

    private static final String USER_AGENT = "MojangFixStation/1.0";

    @Override
    public Future<GameProfile> get(String username) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // 1) The basic profile (UUID + name); null when Mojang knows no such user.
                JsonObject basicProfile = ProfileProvider.readJsonFromUrl(
                        "https://api.mojang.com/users/profiles/minecraft/" + username, USER_AGENT);
                if (basicProfile == null || !basicProfile.has("id")) {
                    return null;
                }

                String uuid = basicProfile.get("id").getAsString();
                String name = basicProfile.get("name").getAsString();

                // 2) The detailed profile, which carries the textures.
                JsonObject detailedProfile = ProfileProvider.readJsonFromUrl(
                        "https://sessionserver.mojang.com/session/minecraft/profile/" + uuid + "?unsigned=false",
                        USER_AGENT);
                if (detailedProfile == null) {
                    return null;
                }

                JsonArray properties = detailedProfile.getAsJsonArray("properties");
                if (properties.size() == 0) {
                    return new GameProfile(uuid, name, null, null, null);
                }

                JsonObject textureProperty = properties.get(0).getAsJsonObject();
                String textureValue = textureProperty.get("value").getAsString();
                // Read, though unused, so a profile without a signature still fails this provider.
                textureProperty.get("signature").getAsString();

                return new GameProfile(uuid, name, textureValue, null, null);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Override
    public String getProviderName() {
        return "MojangAPI";
    }
}
