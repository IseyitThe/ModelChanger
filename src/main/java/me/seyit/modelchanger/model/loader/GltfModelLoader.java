package me.seyit.modelchanger.model.loader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import me.seyit.modelchanger.model.ExternalModel;
import me.seyit.modelchanger.model.Material;
import me.seyit.modelchanger.model.Material.AlphaMode;
import me.seyit.modelchanger.model.MeshPart;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class GltfModelLoader {
    private static final int GLB_MAGIC = 0x46546C67;
    private static final int JSON_CHUNK = 0x4E4F534A;
    private static final int BIN_CHUNK = 0x004E4942;

    public ExternalModel load(Identifier modelId, byte[] data) throws IOException {
        return load(modelId, data, null, true, true);
    }

    public ExternalModel load(Identifier modelId, byte[] data, Path baseDirectory) throws IOException {
        return load(modelId, data, baseDirectory, true, true);
    }

    public ExternalModel load(Identifier modelId, byte[] data, Path baseDirectory, boolean ignoreMaterialAlpha, boolean forceDoubleSided) throws IOException {
        GlbChunks chunks = readChunks(data);
        JsonObject root = JsonParser.parseString(new String(chunks.json(), StandardCharsets.UTF_8).trim()).getAsJsonObject();
        GltfTextureLoader textureLoader = new GltfTextureLoader(modelId, root, chunks.binary(), baseDirectory, ignoreMaterialAlpha);
        List<Identifier> dynamicTextures = new ArrayList<>();
        List<Material> materials = loadMaterials(root, textureLoader, dynamicTextures, ignoreMaterialAlpha, forceDoubleSided);
        List<MeshPart> parts = new ArrayList<>();
        ByteBuffer binaryBuffer = chunks.binary() == null ? null : ByteBuffer.wrap(chunks.binary()).order(ByteOrder.LITTLE_ENDIAN);

        JsonArray scenes = root.getAsJsonArray("scenes");
        JsonArray nodes = root.getAsJsonArray("nodes");
        if (scenes != null && nodes != null && !scenes.isEmpty()) {
            int sceneIndex = getInt(root, "scene", 0);
            JsonObject scene = scenes.get(sceneIndex).getAsJsonObject();
            JsonArray sceneNodes = scene.getAsJsonArray("nodes");
            if (sceneNodes != null) {
                for (JsonElement element : sceneNodes) {
                    loadNode(root, binaryBuffer, element.getAsInt(), new Matrix4f(), materials, parts);
                }
            }
        }

        if (parts.isEmpty()) {
            loadAllMeshes(root, binaryBuffer, materials, parts);
        }

        if (parts.isEmpty()) {
            throw new IOException("GLB does not contain renderable triangle meshes");
        }

        return new ExternalModel(parts, dynamicTextures);
    }

    private GlbChunks readChunks(byte[] data) throws IOException {
        ByteBuffer buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        if (buffer.remaining() < 12 || buffer.getInt() != GLB_MAGIC) {
            throw new IOException("File is not a GLB asset");
        }

        int version = buffer.getInt();
        if (version != 2) {
            throw new IOException("Unsupported GLB version: " + version);
        }

        int length = buffer.getInt();
        if (length > data.length) {
            throw new IOException("Invalid GLB length");
        }

        byte[] json = null;
        byte[] binary = null;

        while (buffer.remaining() >= 8) {
            int chunkLength = buffer.getInt();
            int chunkType = buffer.getInt();
            if (chunkLength < 0 || chunkLength > buffer.remaining()) {
                throw new IOException("Invalid GLB chunk length");
            }

            byte[] chunkData = new byte[chunkLength];
            buffer.get(chunkData);

            if (chunkType == JSON_CHUNK) {
                json = chunkData;
            } else if (chunkType == BIN_CHUNK) {
                binary = chunkData;
            }
        }

        if (json == null) {
            throw new IOException("GLB JSON chunk is missing");
        }

        return new GlbChunks(json, binary);
    }

    private List<Material> loadMaterials(JsonObject root, GltfTextureLoader textureLoader, List<Identifier> dynamicTextures, boolean ignoreMaterialAlpha, boolean forceDoubleSided) throws IOException {
        JsonArray materialArray = root.getAsJsonArray("materials");
        if (materialArray == null || materialArray.isEmpty()) {
            return List.of(Material.DEFAULT);
        }

        List<Material> materials = new ArrayList<>();
        for (JsonElement element : materialArray) {
            JsonObject material = element.getAsJsonObject();
            JsonObject pbr = material.has("pbrMetallicRoughness") ? material.getAsJsonObject("pbrMetallicRoughness") : null;
            int color = readColor(pbr == null ? null : pbr.getAsJsonArray("baseColorFactor"));
            Identifier texture = pbr == null ? TextureManager.MISSING_IDENTIFIER : textureLoader.texture(pbr.getAsJsonObject("baseColorTexture"), dynamicTextures);
            AlphaMode alphaMode = ignoreMaterialAlpha ? AlphaMode.OPAQUE : readAlphaMode(material);
            int finalColor = ignoreMaterialAlpha ? 0xFF000000 | color & 0x00FFFFFF : color;
            boolean doubleSided = forceDoubleSided || getBoolean(material, "doubleSided", false);
            materials.add(new Material(texture, finalColor, alphaMode, doubleSided));
        }
        return materials;
    }

    private AlphaMode readAlphaMode(JsonObject material) {
        if (!material.has("alphaMode")) {
            return AlphaMode.OPAQUE;
        }

        return switch (material.get("alphaMode").getAsString()) {
            case "MASK" -> AlphaMode.MASK;
            case "BLEND" -> AlphaMode.BLEND;
            default -> AlphaMode.OPAQUE;
        };
    }

    private void loadAllMeshes(JsonObject root, ByteBuffer binaryBuffer, List<Material> materials, List<MeshPart> parts) throws IOException {
        JsonArray meshes = root.getAsJsonArray("meshes");
        if (meshes == null) {
            return;
        }

        for (int i = 0; i < meshes.size(); i++) {
            loadMesh(root, binaryBuffer, i, new Matrix4f(), materials, parts);
        }
    }

    private void loadNode(JsonObject root, ByteBuffer binaryBuffer, int nodeIndex, Matrix4f parentTransform, List<Material> materials, List<MeshPart> parts) throws IOException {
        JsonArray nodes = root.getAsJsonArray("nodes");
        if (nodes == null || nodeIndex < 0 || nodeIndex >= nodes.size()) {
            return;
        }

        JsonObject node = nodes.get(nodeIndex).getAsJsonObject();
        Matrix4f transform = new Matrix4f(parentTransform).mul(readNodeTransform(node));

        if (node.has("mesh")) {
            loadMesh(root, binaryBuffer, node.get("mesh").getAsInt(), transform, materials, parts);
        }

        JsonArray children = node.getAsJsonArray("children");
        if (children != null) {
            for (JsonElement child : children) {
                loadNode(root, binaryBuffer, child.getAsInt(), transform, materials, parts);
            }
        }
    }

    private void loadMesh(JsonObject root, ByteBuffer binaryBuffer, int meshIndex, Matrix4f transform, List<Material> materials, List<MeshPart> parts) throws IOException {
        JsonArray meshes = root.getAsJsonArray("meshes");
        if (meshes == null || meshIndex < 0 || meshIndex >= meshes.size()) {
            return;
        }

        JsonObject mesh = meshes.get(meshIndex).getAsJsonObject();
        JsonArray primitives = mesh.getAsJsonArray("primitives");
        if (primitives == null) {
            return;
        }

        for (JsonElement element : primitives) {
            JsonObject primitive = element.getAsJsonObject();
            int mode = getInt(primitive, "mode", 4);
            if (mode != 4) {
                continue;
            }
            MeshPart part = loadPrimitive(root, binaryBuffer, primitive, transform, materials);
            if (part.vertexCount() > 0) {
                parts.add(part);
            }
        }
    }

    private MeshPart loadPrimitive(JsonObject root, ByteBuffer binaryBuffer, JsonObject primitive, Matrix4f transform, List<Material> materials) throws IOException {
        JsonObject attributes = primitive.getAsJsonObject("attributes");
        if (attributes == null || !attributes.has("POSITION")) {
            throw new IOException("GLB mesh primitive is missing POSITION attribute");
        }

        AccessorReader positions = new AccessorReader(root, binaryBuffer, attributes.get("POSITION").getAsInt());
        AccessorReader normals = attributes.has("NORMAL") ? new AccessorReader(root, binaryBuffer, attributes.get("NORMAL").getAsInt()) : null;
        AccessorReader texCoords = attributes.has("TEXCOORD_0") ? new AccessorReader(root, binaryBuffer, attributes.get("TEXCOORD_0").getAsInt()) : null;
        AccessorReader indices = primitive.has("indices") ? new AccessorReader(root, binaryBuffer, primitive.get("indices").getAsInt()) : null;
        int count = indices == null ? positions.count() : indices.count();

        if (count % 3 != 0) {
            throw new IOException("GLB triangle primitive has invalid vertex count: " + count);
        }

        float[] positionArray = new float[count * 3];
        float[] normalArray = new float[count * 3];
        float[] uvArray = new float[count * 2];

        for (int vertex = 0; vertex < count; vertex++) {
            int source = indices == null ? vertex : indices.readIndex(vertex);
            int positionOffset = vertex * 3;
            int uvOffset = vertex * 2;
            Vector3f position = new Vector3f(positions.readFloat(source, 0), positions.readFloat(source, 1), positions.readFloat(source, 2));
            position.mulPosition(transform);
            positionArray[positionOffset] = position.x;
            positionArray[positionOffset + 1] = position.y;
            positionArray[positionOffset + 2] = position.z;

            if (normals != null) {
                Vector3f normal = new Vector3f(normals.readFloat(source, 0), normals.readFloat(source, 1), normals.readFloat(source, 2));
                normal.mulDirection(transform);
                normalize(normal);
                normalArray[positionOffset] = normal.x;
                normalArray[positionOffset + 1] = normal.y;
                normalArray[positionOffset + 2] = normal.z;
            }

            if (texCoords != null) {
                uvArray[uvOffset] = texCoords.readFloat(source, 0);
                uvArray[uvOffset + 1] = texCoords.readFloat(source, 1);
            }
        }

        if (normals == null) {
            calculateNormals(positionArray, normalArray);
        }

        int materialIndex = getInt(primitive, "material", -1);
        Material material = materialIndex >= 0 && materialIndex < materials.size() ? materials.get(materialIndex) : Material.DEFAULT;
        return new MeshPart(positionArray, normalArray, uvArray, material);
    }

    private Matrix4f readNodeTransform(JsonObject node) {
        Matrix4f matrix = new Matrix4f();
        if (node.has("matrix")) {
            JsonArray values = node.getAsJsonArray("matrix");
            float[] raw = new float[16];
            for (int i = 0; i < 16; i++) {
                raw[i] = values.get(i).getAsFloat();
            }
            matrix.set(raw);
            return matrix;
        }

        matrix.identity();
        JsonArray translation = node.getAsJsonArray("translation");
        if (translation != null) {
            matrix.translate(translation.get(0).getAsFloat(), translation.get(1).getAsFloat(), translation.get(2).getAsFloat());
        }

        JsonArray rotation = node.getAsJsonArray("rotation");
        if (rotation != null) {
            matrix.rotate(new Quaternionf(rotation.get(0).getAsFloat(), rotation.get(1).getAsFloat(), rotation.get(2).getAsFloat(), rotation.get(3).getAsFloat()));
        }

        JsonArray scale = node.getAsJsonArray("scale");
        if (scale != null) {
            matrix.scale(scale.get(0).getAsFloat(), scale.get(1).getAsFloat(), scale.get(2).getAsFloat());
        }

        return matrix;
    }

    private static void calculateNormals(float[] positions, float[] normals) {
        for (int vertex = 0; vertex < positions.length / 3; vertex += 3) {
            int a = vertex * 3;
            int b = a + 3;
            int c = a + 6;
            Vector3f first = new Vector3f(positions[a], positions[a + 1], positions[a + 2]);
            Vector3f second = new Vector3f(positions[b], positions[b + 1], positions[b + 2]);
            Vector3f third = new Vector3f(positions[c], positions[c + 1], positions[c + 2]);
            Vector3f normal = second.sub(first, new Vector3f()).cross(third.sub(first, new Vector3f()));
            normalize(normal);

            for (int offset = a; offset <= c; offset += 3) {
                normals[offset] = normal.x;
                normals[offset + 1] = normal.y;
                normals[offset + 2] = normal.z;
            }
        }
    }

    private static void normalize(Vector3f vector) {
        if (vector.lengthSquared() <= 1.0E-8F) {
            vector.set(0.0F, 1.0F, 0.0F);
        } else {
            vector.normalize();
        }
    }

    private static int readColor(JsonArray factor) {
        float red = factor == null || factor.size() < 1 ? 1.0F : factor.get(0).getAsFloat();
        float green = factor == null || factor.size() < 2 ? 1.0F : factor.get(1).getAsFloat();
        float blue = factor == null || factor.size() < 3 ? 1.0F : factor.get(2).getAsFloat();
        float alpha = factor == null || factor.size() < 4 ? 1.0F : factor.get(3).getAsFloat();
        return channel(alpha) << 24 | channel(red) << 16 | channel(green) << 8 | channel(blue);
    }

    private static int channel(float value) {
        return Math.max(0, Math.min(255, Math.round(value * 255.0F)));
    }

    private static int getInt(JsonObject object, String key, int fallback) {
        return object.has(key) ? object.get(key).getAsInt() : fallback;
    }

    private static boolean getBoolean(JsonObject object, String key, boolean fallback) {
        return object.has(key) ? object.get(key).getAsBoolean() : fallback;
    }

    private record GlbChunks(byte[] json, byte[] binary) {
    }

    private static final class AccessorReader {
        private final ByteBuffer buffer;
        private final int count;
        private final int componentType;
        private final int components;
        private final int baseOffset;
        private final int stride;
        private final boolean normalized;

        private AccessorReader(JsonObject root, ByteBuffer buffer, int accessorIndex) throws IOException {
            JsonArray accessors = root.getAsJsonArray("accessors");
            if (buffer == null || accessors == null || accessorIndex < 0 || accessorIndex >= accessors.size()) {
                throw new IOException("Invalid GLB accessor: " + accessorIndex);
            }

            JsonObject accessor = accessors.get(accessorIndex).getAsJsonObject();
            if (!accessor.has("bufferView")) {
                throw new IOException("Sparse or empty GLB accessors are not supported");
            }

            JsonArray bufferViews = root.getAsJsonArray("bufferViews");
            int bufferViewIndex = accessor.get("bufferView").getAsInt();
            if (bufferViews == null || bufferViewIndex < 0 || bufferViewIndex >= bufferViews.size()) {
                throw new IOException("Invalid GLB bufferView: " + bufferViewIndex);
            }

            JsonObject bufferView = bufferViews.get(bufferViewIndex).getAsJsonObject();
            this.buffer = buffer;
            this.count = accessor.get("count").getAsInt();
            this.componentType = accessor.get("componentType").getAsInt();
            this.components = componentCount(accessor.get("type").getAsString());
            this.normalized = accessor.has("normalized") && accessor.get("normalized").getAsBoolean();
            this.baseOffset = getInt(bufferView, "byteOffset", 0) + getInt(accessor, "byteOffset", 0);
            this.stride = getInt(bufferView, "byteStride", componentSize(componentType) * components);
        }

        private int count() {
            return count;
        }

        private int readIndex(int element) throws IOException {
            return switch (componentType) {
                case 5121 -> buffer.get(offset(element, 0)) & 255;
                case 5123 -> buffer.getShort(offset(element, 0)) & 65535;
                case 5125 -> buffer.getInt(offset(element, 0));
                default -> throw new IOException("Unsupported GLB index component type: " + componentType);
            };
        }

        private float readFloat(int element, int component) throws IOException {
            int offset = offset(element, component);
            return switch (componentType) {
                case 5120 -> normalizeSigned(buffer.get(offset), 127.0F);
                case 5121 -> normalizeUnsigned(buffer.get(offset) & 255, 255.0F);
                case 5122 -> normalizeSigned(buffer.getShort(offset), 32767.0F);
                case 5123 -> normalizeUnsigned(buffer.getShort(offset) & 65535, 65535.0F);
                case 5125 -> normalizeUnsigned(Integer.toUnsignedLong(buffer.getInt(offset)), 4294967295.0F);
                case 5126 -> buffer.getFloat(offset);
                default -> throw new IOException("Unsupported GLB accessor component type: " + componentType);
            };
        }

        private int offset(int element, int component) throws IOException {
            if (element < 0 || element >= count || component < 0 || component >= components) {
                throw new IOException("GLB accessor read is out of bounds");
            }
            return baseOffset + element * stride + component * componentSize(componentType);
        }

        private float normalizeSigned(float value, float max) {
            if (!normalized) {
                return value;
            }
            return Math.max(value / max, -1.0F);
        }

        private float normalizeUnsigned(long value, float max) {
            if (!normalized) {
                return value;
            }
            return value / max;
        }

        private static int componentSize(int componentType) throws IOException {
            return switch (componentType) {
                case 5120, 5121 -> 1;
                case 5122, 5123 -> 2;
                case 5125, 5126 -> 4;
                default -> throw new IOException("Unsupported GLB component size: " + componentType);
            };
        }

        private static int componentCount(String type) throws IOException {
            return switch (type) {
                case "SCALAR" -> 1;
                case "VEC2" -> 2;
                case "VEC3" -> 3;
                case "VEC4" -> 4;
                case "MAT4" -> 16;
                default -> throw new IOException("Unsupported GLB accessor type: " + type);
            };
        }
    }
}
