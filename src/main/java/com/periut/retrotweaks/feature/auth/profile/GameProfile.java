package com.periut.retrotweaks.feature.auth.profile;

import com.periut.retrotweaks.RetroTweaks;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.Base64;

public class GameProfile {
    private final String id;
    private final String name;
    private final String textureValue;
    private final String capeUrl;
    private final String skinUrl;

    /** {@code capeUrl}/{@code skinUrl}, when given, win over what {@code textureValue} decodes to. */
    public GameProfile(String id, String name, String textureValue, String capeUrl, String skinUrl) {
        this.id = id;
        this.name = name;
        this.textureValue = textureValue;
        this.capeUrl = capeUrl;
        this.skinUrl = skinUrl;
    }

    private static String addDashesToUUID(String uuid32) {
        return uuid32.replaceFirst(
                "([0-9a-fA-F]{8})([0-9a-fA-F]{4})([0-9a-fA-F]{4})([0-9a-fA-F]{4})([0-9a-fA-F]{12})",
                "$1-$2-$3-$4-$5"
        );
    }

    public String getId() {
        return addDashesToUUID(id);
    }

    public String getName() {
        return name;
    }

    /** The skin model named by the texture data, "default" if none. */
    public String getModel() {
        JsonObject textures = parseTextureData();
        if (textures != null && textures.has("SKIN")) {
            JsonObject skin = textures.getAsJsonObject("SKIN");
            if (skin.has("metadata") && skin.getAsJsonObject("metadata").has("model")) {
                return skin.getAsJsonObject("metadata").get("model").getAsString();
            }
        }
        return "default";
    }

    /** The explicit skin URL, else the one in the texture data, else null. */
    public String getSkinUrl() {
        if (skinUrl != null)
            return skinUrl;

        JsonObject textures = parseTextureData();
        if (textures != null && textures.has("SKIN")) {
            return textures.getAsJsonObject("SKIN").get("url").getAsString();
        }
        return null;
    }

    /** The explicit cape URL, else the one in the texture data, else null. */
    public String getCapeUrl() {
        if (capeUrl != null)
            return capeUrl;

        JsonObject textures = parseTextureData();
        if (textures != null && textures.has("CAPE")) {
            return textures.getAsJsonObject("CAPE").get("url").getAsString();
        }
        return null;
    }

    /** The "textures" object of the Base64-encoded texture value, or null if it does not parse. */
    private JsonObject parseTextureData() {
        // A name with no account behind it comes back as a profile with no texture value.
        if (textureValue == null) return null;
        try {
            String decodedData = new String(Base64.getDecoder().decode(textureValue));
            JsonObject json = JsonParser.parseString(decodedData).getAsJsonObject();
            return json.getAsJsonObject("textures");
        } catch (Exception e) {
            RetroTweaks.LOGGER.debug("Unreadable texture data for {}: {}", name, e.toString());
            return null;
        }
    }
}
