package com.linong.recipelookup;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MenuHeadTest {
    private static final String HASH = "b3fbd454b599df593f57101bfca34e67d292a8861213d2202bb575da7fd091ac";
    private static final String TEXTURE_URL = "https://textures.minecraft.net/texture/" + HASH;

    @Test
    void textureFormatsResolveToTheSameUrl() {
        assertEquals(TEXTURE_URL, MenuHead.textureUrl(HASH).toExternalForm());
        assertEquals(TEXTURE_URL, MenuHead.textureUrl(TEXTURE_URL).toExternalForm());
        String base64 = encode("""
                {"textures":{"SKIN":{"url":"http://textures.minecraft.net/texture/%s"}}}
                """.formatted(HASH));
        assertEquals(TEXTURE_URL, MenuHead.textureUrl(base64).toExternalForm());
        assertEquals(TEXTURE_URL, MenuHead.textureUrl(base64.substring(0, 20)
                + System.lineSeparator() + base64.substring(20)).toExternalForm());
    }

    @Test
    void rejectsMalformedTextureData() {
        assertThrows(IllegalArgumentException.class, () -> MenuHead.textureUrl("invalid base64!"));
        assertThrows(IllegalArgumentException.class, () -> MenuHead.textureUrl(encode("{}")));
        assertThrows(IllegalArgumentException.class, () -> MenuHead.textureUrl(encode("""
                {"textures":false}
                """)));
        assertThrows(IllegalArgumentException.class, () -> MenuHead.textureUrl(encode("""
                {"textures":{"SKIN":{"url":42}}}
                """)));
    }

    @Test
    void textureUrlsMustPointToMinecraftTextures() {
        assertThrows(IllegalArgumentException.class, () -> MenuHead.textureUrl("https://example.com/texture/" + HASH));
        assertThrows(IllegalArgumentException.class, () -> MenuHead.textureUrl("https://textures.minecraft.net/cape/" + HASH));
    }

    private static String encode(String json) {
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
