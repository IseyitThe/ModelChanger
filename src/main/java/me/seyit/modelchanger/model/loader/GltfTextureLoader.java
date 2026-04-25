package me.seyit.modelchanger.model.loader;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GltfTextureLoader {
    private final Identifier modelId;
    private final JsonObject root;
    private final byte[] binaryChunk;
    private final Path baseDirectory;
    private final boolean forceOpaqueTextures;
    private final Map<Integer, Identifier> imageCache = new HashMap<>();
    private Identifier whiteTexture;

    public GltfTextureLoader(Identifier modelId, JsonObject root, byte[] binaryChunk, Path baseDirectory, boolean forceOpaqueTextures) {
        this.modelId = modelId;
        this.root = root;
        this.binaryChunk = binaryChunk;
        this.baseDirectory = baseDirectory;
        this.forceOpaqueTextures = forceOpaqueTextures;
    }

    public Identifier texture(JsonObject textureInfo, List<Identifier> dynamicTextures) throws IOException {
        if (textureInfo == null || !textureInfo.has("index")) {
            return whiteTexture(dynamicTextures);
        }

        JsonArray textures = root.getAsJsonArray("textures");
        if (textures == null) {
            return TextureManager.MISSING_IDENTIFIER;
        }

        int textureIndex = textureInfo.get("index").getAsInt();
        if (textureIndex < 0 || textureIndex >= textures.size()) {
            return TextureManager.MISSING_IDENTIFIER;
        }

        JsonObject texture = textures.get(textureIndex).getAsJsonObject();
        if (!texture.has("source")) {
            return TextureManager.MISSING_IDENTIFIER;
        }

        return image(texture.get("source").getAsInt(), dynamicTextures);
    }

    public Identifier whiteTexture(List<Identifier> dynamicTextures) throws IOException {
        if (whiteTexture != null) {
            return whiteTexture;
        }

        whiteTexture = Identifier.of(modelId.getNamespace(), "dynamic/" + sanitize(modelId.getPath()) + "/white");
        NativeImage image = new NativeImage(1, 1, false);
        image.setColor(0, 0, argbToAbgr(0xFFFFFFFF));
        NativeImageBackedTexture texture = new NativeImageBackedTexture(image);
        MinecraftClient.getInstance().getTextureManager().registerTexture(whiteTexture, texture);
        texture.upload();
        dynamicTextures.add(whiteTexture);
        return whiteTexture;
    }

    private Identifier image(int imageIndex, List<Identifier> dynamicTextures) throws IOException {
        Identifier cached = imageCache.get(imageIndex);
        if (cached != null) {
            return cached;
        }

        JsonArray images = root.getAsJsonArray("images");
        if (images == null || imageIndex < 0 || imageIndex >= images.size()) {
            return TextureManager.MISSING_IDENTIFIER;
        }

        JsonObject image = images.get(imageIndex).getAsJsonObject();
        Identifier identifier;

        if (image.has("bufferView")) {
            identifier = registerDynamicTexture(imageIndex, readBufferView(image.get("bufferView").getAsInt()));
            dynamicTextures.add(identifier);
        } else if (image.has("uri")) {
            String uri = image.get("uri").getAsString();
            if (uri.startsWith("data:")) {
                identifier = registerDynamicTexture(imageIndex, decodeDataUri(uri));
                dynamicTextures.add(identifier);
            } else {
                identifier = resolveExternalUri(imageIndex, uri, dynamicTextures);
            }
        } else {
            identifier = TextureManager.MISSING_IDENTIFIER;
        }

        imageCache.put(imageIndex, identifier);
        return identifier;
    }

    private Identifier registerDynamicTexture(int imageIndex, byte[] data) throws IOException {
        Identifier identifier = Identifier.of(modelId.getNamespace(), "dynamic/" + sanitize(modelId.getPath()) + "/" + imageIndex);
        NativeImage image = readImage(data);
        if (forceOpaqueTextures) {
            makeOpaque(image);
        }
        NativeImageBackedTexture texture = new NativeImageBackedTexture(image);
        MinecraftClient.getInstance().getTextureManager().registerTexture(identifier, texture);
        texture.upload();
        return identifier;
    }

    private NativeImage readImage(byte[] data) throws IOException {
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(data)) {
            return NativeImage.read(inputStream);
        } catch (IOException pngException) {
            try (ByteArrayInputStream inputStream = new ByteArrayInputStream(data)) {
                BufferedImage bufferedImage = ImageIO.read(inputStream);
                if (bufferedImage == null) {
                    throw pngException;
                }

                NativeImage image = new NativeImage(bufferedImage.getWidth(), bufferedImage.getHeight(), false);
                for (int y = 0; y < bufferedImage.getHeight(); y++) {
                    for (int x = 0; x < bufferedImage.getWidth(); x++) {
                        image.setColor(x, y, argbToAbgr(bufferedImage.getRGB(x, y)));
                    }
                }
                return image;
            }
        }
    }

    private void makeOpaque(NativeImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                image.setColor(x, y, image.getColor(x, y) | 0xFF000000);
            }
        }
    }

    private static int argbToAbgr(int argb) {
        return (argb & 0xFF00FF00) | ((argb & 0x00FF0000) >> 16) | ((argb & 0x000000FF) << 16);
    }

    private byte[] readBufferView(int bufferViewIndex) throws IOException {
        if (binaryChunk == null) {
            throw new IOException("GLB image buffer is missing");
        }

        JsonArray bufferViews = root.getAsJsonArray("bufferViews");
        if (bufferViews == null || bufferViewIndex < 0 || bufferViewIndex >= bufferViews.size()) {
            throw new IOException("Invalid image bufferView: " + bufferViewIndex);
        }

        JsonObject bufferView = bufferViews.get(bufferViewIndex).getAsJsonObject();
        int offset = getInt(bufferView, "byteOffset", 0);
        int length = getInt(bufferView, "byteLength", 0);
        byte[] result = new byte[length];
        System.arraycopy(binaryChunk, offset, result, 0, length);
        return result;
    }

    private byte[] decodeDataUri(String uri) throws IOException {
        int comma = uri.indexOf(',');
        if (comma < 0) {
            throw new IOException("Invalid data URI texture");
        }

        String metadata = uri.substring(0, comma);
        String payload = uri.substring(comma + 1);
        if (metadata.endsWith(";base64")) {
            return Base64.getDecoder().decode(payload);
        }
        return java.net.URLDecoder.decode(payload, StandardCharsets.UTF_8).getBytes(StandardCharsets.UTF_8);
    }

    private Identifier resolveExternalUri(int imageIndex, String uri, List<Identifier> dynamicTextures) throws IOException {
        if (baseDirectory != null) {
            Path rootPath = baseDirectory.toAbsolutePath().normalize();
            Path resolved = rootPath.resolve(uri.replace('\\', '/')).normalize();
            if (resolved.startsWith(rootPath) && Files.isRegularFile(resolved)) {
                Identifier identifier = registerDynamicTexture(imageIndex, Files.readAllBytes(resolved));
                dynamicTextures.add(identifier);
                return identifier;
            }
        }

        Identifier direct = Identifier.tryParse(uri);
        if (direct != null && uri.indexOf(':') > 0) {
            return direct;
        }

        String basePath = modelId.getPath();
        int slash = basePath.lastIndexOf('/');
        String prefix = slash >= 0 ? basePath.substring(0, slash + 1) : "";
        return Identifier.of(modelId.getNamespace(), normalizePath(prefix + uri));
    }

    private static String normalizePath(String path) {
        List<String> parts = new ArrayList<>();
        for (String part : path.replace('\\', '/').split("/")) {
            if (part.isEmpty() || part.equals(".")) {
                continue;
            }
            if (part.equals("..")) {
                if (!parts.isEmpty()) {
                    parts.remove(parts.size() - 1);
                }
                continue;
            }
            parts.add(part);
        }
        return String.join("/", parts);
    }

    private static String sanitize(String path) {
        return path.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_");
    }

    private static int getInt(JsonObject object, String key, int fallback) {
        return object.has(key) ? object.get(key).getAsInt() : fallback;
    }
}
