package com.periut.retrotweaks.feature.auth.profile;

import java.util.UUID;

public record PlayerProfile(UUID uuid, String skinUrl, String capeUrl, String textureModel) {
}
