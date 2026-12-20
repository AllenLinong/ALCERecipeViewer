package com.linong.recipelookup;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.profile.PlayerProfile;
import org.bukkit.profile.PlayerTextures;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

interface MenuHead {
    PlayerProfile profile();

    static MenuHead fixedTexture(String value) {
        URL url = textureUrl(value);
        UUID id = UUID.nameUUIDFromBytes(url.toExternalForm().getBytes(StandardCharsets.UTF_8));
        PlayerProfile profile = Bukkit.createPlayerProfile(id);
        PlayerTextures textures = profile.getTextures();
        textures.setSkin(url);
        profile.setTextures(textures);
        return profile::clone;
    }

    static URL textureUrl(String value) {
        String input = value.strip();
        if (input.matches("[0-9a-fA-F]{1,64}")) {
            input = "https://textures.minecraft.net/texture/" + input;
        } else if (!input.contains("://")) {
            input = decodeTextureUrl(input);
        }

        URI uri = URI.create(input);
        if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                || !"textures.minecraft.net".equalsIgnoreCase(uri.getRawAuthority())
                || !uri.getRawPath().matches("/texture/[0-9a-fA-F]{1,64}")
                || uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new IllegalArgumentException("无效的 Minecraft 纹理地址");
        }
        try {
            return URI.create("https://textures.minecraft.net" + uri.getRawPath().toLowerCase(Locale.ROOT)).toURL();
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("无效的 Minecraft 纹理地址", e);
        }
    }

    private static String decodeTextureUrl(String value) {
        byte[] data = Base64.getDecoder().decode(value.replaceAll("\\s+", ""));
        try {
            JsonObject root = JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject textures = root.getAsJsonObject("textures");
            JsonObject skin = textures == null ? null : textures.getAsJsonObject("SKIN");
            JsonPrimitive url = skin == null ? null : skin.getAsJsonPrimitive("url");
            if (url != null && url.isString()) return url.getAsString();
        } catch (JsonParseException | IllegalStateException | ClassCastException e) {
            throw new IllegalArgumentException("无效的 Base64 纹理数据", e);
        }
        throw new IllegalArgumentException("Base64 纹理数据缺少 textures.SKIN.url");
    }

    final class Owner implements MenuHead {
        private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
        private static final long RETRY_NANOS = TimeUnit.MINUTES.toNanos(5);

        private final String name;
        private final UUID id;
        private PlayerProfile cachedProfile;
        private CompletableFuture<PlayerProfile> lookup;
        private long lastLookup;

        Owner(String identity) {
            if (PLAYER_NAME.matcher(identity).matches()) {
                name = identity;
                id = null;
            } else {
                name = null;
                id = UUID.fromString(identity);
                if (!id.toString().equalsIgnoreCase(identity)) {
                    throw new IllegalArgumentException("无效的玩家 UUID");
                }
            }
        }

        @Override
        public synchronized PlayerProfile profile() {
            Player online = id == null ? Bukkit.getPlayerExact(name) : Bukkit.getPlayer(id);
            if (online != null) {
                PlayerProfile current = online.getPlayerProfile();
                if (hasSkin(current)) {
                    cachedProfile = current;
                    return current.clone();
                }
            }

            if (cachedProfile == null && lookup != null) cachedProfile = lookup.getNow(null);
            if (cachedProfile != null) return cachedProfile.clone();

            long now = System.nanoTime();
            if (lookup == null || (lookup.isDone() && now - lastLookup >= RETRY_NANOS)) {
                lastLookup = now;
                // 只复用 Bukkit 的异步查询。查询期间显示普通头颅，后续渲染时应用皮肤。
                lookup = Bukkit.createPlayerProfile(id, name).update()
                        .thenApply(updated -> hasSkin(updated) ? updated : null)
                        .exceptionally(error -> null);
            }
            return null;
        }

        private static boolean hasSkin(PlayerProfile profile) {
            return profile != null && profile.getTextures().getSkin() != null;
        }
    }
}
