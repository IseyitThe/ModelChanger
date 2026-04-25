package me.seyit.modelchanger.config;

import me.seyit.modelchanger.ModelChangerClient;
import me.seyit.modelchanger.mixin.client.ScreenAccessor;
import me.seyit.modelchanger.model.ModelDirectory;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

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
            .setAfterInitConsumer(ModelChangerConfigScreen::addOpenFolderButton)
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

        general.addEntry(entries.startTextDescription(Text.literal("Folder: " + ModelDirectory.path())).build());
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
        general.addEntry(entries.startSelector(Text.literal("Model"), models.toArray(String[]::new), selected)
            .setDefaultValue("")
            .setNameProvider(value -> value == null || value.isBlank() ? Text.literal("No model selected") : Text.literal(value))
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

    private static void addOpenFolderButton(Screen screen) {
        ButtonWidget button = ButtonWidget.builder(Text.literal("Open Folder"), widget -> Util.getOperatingSystem().open(ModelDirectory.path()))
            .dimensions(screen.width - 130, 8, 120, 20)
            .build();
        ((ScreenAccessor) screen).modelchanger$addDrawableChild(button);
    }
}
