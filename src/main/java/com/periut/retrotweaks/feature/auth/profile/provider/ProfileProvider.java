package com.periut.retrotweaks.feature.auth.profile.provider;

import com.periut.retrotweaks.RetroTweaks;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.periut.retrotweaks.feature.auth.profile.GameProfile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.Future;

public interface ProfileProvider {
    Future<GameProfile> get(String username);
    String getProviderName();

    /** Fetches a JSON object from {@code urlString}, or null on any non-200 response or error. */
    static JsonObject readJsonFromUrl(String urlString, String userAgent) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(urlString).openConnection();
            conn.setRequestProperty("User-Agent", userAgent);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return null; // e.g. 204/404 when the user is not found
            }

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                return JsonParser.parseString(response.toString()).getAsJsonObject();
            }
        } catch (Exception ex) {
            RetroTweaks.LOGGER.debug("Request to {} failed: {}", urlString, ex.toString());
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
