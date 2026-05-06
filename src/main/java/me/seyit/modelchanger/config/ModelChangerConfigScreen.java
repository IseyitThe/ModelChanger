package me.seyit.modelchanger.config;

import me.seyit.modelchanger.ModelChangerClient;
import me.seyit.modelchanger.mixin.client.DrawContextAccessor;
import me.seyit.modelchanger.model.AnimationContext;
import me.seyit.modelchanger.model.ExternalModel;
import me.seyit.modelchanger.model.ModelDirectory;
import me.seyit.modelchanger.model.ModelBounds;
import me.seyit.modelchanger.render.gui.ModelPreviewGuiElementRenderState;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.gui.entries.DropdownBoxEntry;
import me.shedaniel.clothconfig2.gui.entries.TooltipListEntry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ModelChangerConfigScreen {
    private ModelChangerConfigScreen() {
    }

    public static Screen create(Screen parent) {
        ModelDirectory.ensure();

        ModelChangerConfig config = ModelChangerClient.config();
        ModelTransformConfig transform = config.transform;
        if (config.enabled && !config.selectedModel.isBlank() && !ModelChangerClient.repository().hasModel()) {
            ModelChangerClient.reloadSelectedModel();
        }
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.literal("ModelChanger"))
                .setSavingRunnable(() -> {
                    config.save();
                    ModelChangerClient.reloadSelectedModel();
                });

        ConfigEntryBuilder entries = builder.entryBuilder();
        ConfigCategory general = builder.getOrCreateCategory(Text.literal("General"));
        List<String> models = new ArrayList<>();
        models.add("");
        models.addAll(ModelDirectory.listModels());
        String selected = models.contains(config.selectedModel) ? config.selectedModel : "";

        general.addEntry(new FolderPathEntry());
        general.addEntry(entries.startTextDescription(Text.literal("Put .glb files here, then reopen this screen if the list changed."))
                .setColor(0xA0A0A0)
                .build());
        general.addEntry(entries.startBooleanToggle(Text.literal("Enabled"), config.enabled)
                .setDefaultValue(true)
                .setSaveConsumer(value -> config.enabled = value)
                .build());
        general.addEntry(entries.startBooleanToggle(Text.literal("Replace Players"), config.replacePlayers)
                .setDefaultValue(true)
                .setSaveConsumer(value -> config.replacePlayers = value)
                .build());
        general.addEntry(entries.startIntField(Text.literal("Replace Player Limit"), config.replacePlayerLimit)
                .setDefaultValue(3)
                .setMin(0)
                .setMax(64)
                .setSaveConsumer(value -> config.replacePlayerLimit = value)
                .build());
        general.addEntry(entries.startFloatField(Text.literal("Replace Player Range"), config.replacePlayerRange)
                .setDefaultValue(16.0F)
                .setMin(1.0F)
                .setMax(256.0F)
                .setSaveConsumer(value -> config.replacePlayerRange = value)
                .build());
        general.addEntry(entries.startBooleanToggle(Text.literal("Auto Scale To Player"), config.autoScaleToPlayer)
                .setDefaultValue(true)
                .setSaveConsumer(value -> config.autoScaleToPlayer = value)
                .build());
        general.addEntry(entries.startBooleanToggle(Text.literal("Allow Animations"), config.allowAnimations)
                .setDefaultValue(true)
                .setSaveConsumer(value -> config.allowAnimations = value)
                .build());
        DropdownBoxEntry<String> modelEntry = entries.startStringDropdownMenu(Text.literal("Model"), selected, ModelChangerConfigScreen::modelName)
                .setSelections(models)
                .setDefaultValue("")
                .setSuggestionMode(false)
                .setSaveConsumer(value -> config.selectedModel = value == null ? "" : value)
                .build();
        general.addEntry(modelEntry);
        general.addEntry(new ModelPreviewEntry(config, modelEntry));

        ConfigCategory transformCategory = builder.getOrCreateCategory(Text.literal("Transform"));
        transformCategory.addEntry(entries.startFloatField(Text.literal("Scale"), transform.scale)
                .setDefaultValue(1.0F)
                .setMin(0.001F)
                .setSaveConsumer(value -> transform.scale = value)
                .build());
        transformCategory.addEntry(entries.startFloatField(Text.literal("Offset X"), transform.offsetX)
                .setDefaultValue(0.0F)
                .setSaveConsumer(value -> transform.offsetX = value)
                .build());
        transformCategory.addEntry(entries.startFloatField(Text.literal("Offset Y"), transform.offsetY)
                .setDefaultValue(0.0F)
                .setSaveConsumer(value -> transform.offsetY = value)
                .build());
        transformCategory.addEntry(entries.startFloatField(Text.literal("Offset Z"), transform.offsetZ)
                .setDefaultValue(0.0F)
                .setSaveConsumer(value -> transform.offsetZ = value)
                .build());
        transformCategory.addEntry(entries.startFloatField(Text.literal("Rotation X"), transform.rotationX)
                .setDefaultValue(0.0F)
                .setSaveConsumer(value -> transform.rotationX = value)
                .build());
        transformCategory.addEntry(entries.startFloatField(Text.literal("Rotation Y"), transform.rotationY)
                .setDefaultValue(180.0F)
                .setSaveConsumer(value -> transform.rotationY = value)
                .build());
        transformCategory.addEntry(entries.startFloatField(Text.literal("Rotation Z"), transform.rotationZ)
                .setDefaultValue(0.0F)
                .setSaveConsumer(value -> transform.rotationZ = value)
                .build());

        return builder.build();
    }

    private static Text modelName(String value) {
        return value == null || value.isBlank() ? Text.literal("No model selected") : Text.literal(value);
    }

    private static final class FolderPathEntry extends TooltipListEntry<Object> {
        private static final int BUTTON_WIDTH = 100;
        private static final int BUTTON_HEIGHT = 20;
        private final ButtonWidget openButton = ButtonWidget.builder(Text.literal("Open Folder"), button -> Util.getOperatingSystem().open(ModelDirectory.path()))
                .size(BUTTON_WIDTH, BUTTON_HEIGHT)
                .build();

        private FolderPathEntry() {
            super(Text.literal("Folder"), Optional::empty);
        }

        @Override
        public void render(DrawContext context, int index, int y, int x, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean hovered, float tickDelta) {
            TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
            int buttonX = x + entryWidth - BUTTON_WIDTH;
            int buttonY = y + (entryHeight - BUTTON_HEIGHT) / 2;
            int textY = y + (entryHeight - textRenderer.fontHeight) / 2;
            int textWidth = Math.max(0, entryWidth - BUTTON_WIDTH - 10);
            String label = shortenText(textRenderer, "Models Folder: " + ModelDirectory.path(), textWidth);

            context.drawTextWithShadow(textRenderer, label, x, textY, 0xFFFFFF);
            openButton.setDimensionsAndPosition(BUTTON_WIDTH, BUTTON_HEIGHT, buttonX, buttonY);
            openButton.render(context, mouseX, mouseY, tickDelta);
        }

        @Override
        public int getItemHeight() {
            return 24;
        }

        @Override
        public Object getValue() {
            return ModelDirectory.path().toString();
        }

        @Override
        public Optional<Object> getDefaultValue() {
            return Optional.empty();
        }

        @Override
        public List<? extends Element> children() {
            return List.of(openButton);
        }

        @Override
        public List<? extends Selectable> narratables() {
            return List.of(openButton);
        }

    }

    private static final class ModelPreviewEntry extends TooltipListEntry<Object> {
        private static final int HEIGHT = 150;
        private final ModelChangerConfig config;
        private final DropdownBoxEntry<String> modelEntry;
        private String loadedSelection;

        private ModelPreviewEntry(ModelChangerConfig config, DropdownBoxEntry<String> modelEntry) {
            super(Text.literal("Preview"), Optional::empty);
            this.config = config;
            this.modelEntry = modelEntry;
            this.loadedSelection = config.selectedModel;
        }

        @Override
        public void render(DrawContext context, int index, int y, int x, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean hovered, float tickDelta) {
            TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
            int titleY = y + 4;
            int panelY = y + 18;
            int panelHeight = entryHeight - 22;
            int panelBottom = panelY + panelHeight;

            context.drawTextWithShadow(textRenderer, "Selected Model Preview", x, titleY, 0xFFFFFF);
            context.fill(x, panelY, x + entryWidth, panelBottom, 0x66000000);
            context.drawStrokedRectangle(x, panelY, entryWidth, panelHeight, 0x80FFFFFF);

            if (!config.enabled) {
                drawCentered(context, textRenderer, "Enable the mod to preview the model.", x, panelY, entryWidth, panelHeight);
                return;
            }
            String selectedModel = selectedModel();
            if (selectedModel.isBlank()) {
                drawCentered(context, textRenderer, "Select a .glb model to preview.", x, panelY, entryWidth, panelHeight);
                return;
            }
            reloadIfSelectionChanged(selectedModel);
            if (!ModelChangerClient.repository().hasModel()) {
                Exception error = ModelChangerClient.repository().lastError();
                String message = error == null ? "Save settings to load the selected model." : "Model failed to load: " + error.getMessage();
                drawCentered(context, textRenderer, shortenText(textRenderer, message, Math.max(0, entryWidth - 16)), x, panelY, entryWidth, panelHeight);
                return;
            }

            ExternalModel model = ModelChangerClient.repository().model();
            int previewSize = Math.max(48, Math.min(entryWidth - 12, panelHeight - 10));
            int previewX = x + (entryWidth - previewSize) / 2;
            int previewY = panelY + (panelHeight - previewSize) / 2;
            float scale = previewScale(model.bounds(), previewSize);
            float rotation = (System.currentTimeMillis() % 10000L) * 0.036F;
            AnimationContext animationContext = new AnimationContext((System.currentTimeMillis() % 1000000L) / 50.0F, 0.0F, false, false, false, false, false, false, false, false, config.allowAnimations);

            ((DrawContextAccessor) context).modelchanger$getState().addSpecialElement(new ModelPreviewGuiElementRenderState(model, animationContext, rotation, previewX, previewY, previewX + previewSize, previewY + previewSize, scale, null));
        }

        @Override
        public int getItemHeight() {
            return HEIGHT;
        }

        @Override
        public Object getValue() {
            return selectedModel();
        }

        @Override
        public Optional<Object> getDefaultValue() {
            return Optional.empty();
        }

        @Override
        public List<? extends Element> children() {
            return List.of();
        }

        @Override
        public List<? extends Selectable> narratables() {
            return List.of();
        }

        private static void drawCentered(DrawContext context, TextRenderer textRenderer, String text, int x, int y, int width, int height) {
            context.drawCenteredTextWithShadow(textRenderer, text, x + width / 2, y + (height - textRenderer.fontHeight) / 2, 0xA0A0A0);
        }

        private String selectedModel() {
            String value = modelEntry.getValue();
            return value == null ? "" : value;
        }

        private void reloadIfSelectionChanged(String selectedModel) {
            if (selectedModel.equals(loadedSelection)) {
                return;
            }
            loadedSelection = selectedModel;
            config.selectedModel = selectedModel;
            ModelChangerClient.reloadSelectedModel();
        }

        private static float previewScale(ModelBounds bounds, int size) {
            float width = bounds.maxX() - bounds.minX();
            float height = bounds.maxY() - bounds.minY();
            float depth = bounds.maxZ() - bounds.minZ();
            float dimension = Math.max(height, Math.max(width, depth));
            if (dimension <= 1.0E-5F) {
                return 1.0F;
            }
            return size * 0.7F / dimension;
        }
    }

    private static String shortenText(TextRenderer textRenderer, String value, int width) {
        if (textRenderer.getWidth(value) <= width) {
            return value;
        }
        String suffix = "...";
        return textRenderer.trimToWidth(value, Math.max(0, width - textRenderer.getWidth(suffix))) + suffix;
    }
}