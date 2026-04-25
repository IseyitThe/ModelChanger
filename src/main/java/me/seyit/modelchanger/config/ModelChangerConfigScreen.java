package me.seyit.modelchanger.config;

import me.seyit.modelchanger.ModelChangerClient;
import me.seyit.modelchanger.model.ModelDirectory;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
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
        general.addEntry(entries.startBooleanToggle(Text.literal("Ignore Material Alpha"), config.ignoreMaterialAlpha)
            .setDefaultValue(true)
            .setSaveConsumer(value -> config.ignoreMaterialAlpha = value)
            .build());
        general.addEntry(entries.startBooleanToggle(Text.literal("Force Double Sided"), config.forceDoubleSided)
            .setDefaultValue(true)
            .setSaveConsumer(value -> config.forceDoubleSided = value)
            .build());
        general.addEntry(entries.startBooleanToggle(Text.literal("Auto Scale To Player"), config.autoScaleToPlayer)
            .setDefaultValue(true)
            .setSaveConsumer(value -> config.autoScaleToPlayer = value)
            .build());
        general.addEntry(entries.startBooleanToggle(Text.literal("Allow Animations"), config.allowAnimations)
            .setDefaultValue(true)
            .setSaveConsumer(value -> config.allowAnimations = value)
            .build());
        general.addEntry(entries.startStringDropdownMenu(Text.literal("Model"), selected, ModelChangerConfigScreen::modelName)
            .setSelections(models)
            .setDefaultValue("")
            .setSaveConsumer(value -> config.selectedModel = value == null ? "" : value)
            .build());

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
            String label = shorten(textRenderer, "Folder: " + ModelDirectory.path(), textWidth);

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

        private static String shorten(TextRenderer textRenderer, String value, int width) {
            if (textRenderer.getWidth(value) <= width) {
                return value;
            }
            String suffix = "...";
            return textRenderer.trimToWidth(value, Math.max(0, width - textRenderer.getWidth(suffix))) + suffix;
        }
    }
}
