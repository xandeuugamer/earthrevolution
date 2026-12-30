package com.earthrevolution.client;

import com.earthrevolution.Banners;
import com.earthrevolution.NationService;
import com.earthrevolution.data.Nation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatternLayers;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

/** Creates or edits a nation: name, map color and banner. */
public class NationScreen extends FormScreen {
    private static final int[] SWATCHES = {
            0xB02E26, 0xF9801D, 0xFED83D, 0x80C71F, 0x5E7C16, 0x169C9C, 0x3AB3DA, 0x3C44AA,
            0x8932B8, 0xC74EBD, 0xF38BAA, 0x835432, 0xF9FFFE, 0x9D9D97, 0x474F52, 0x1D1D21};

    private final BlockPos pos;
    private final boolean editing;
    private final Nation draft = new Nation();
    private final List<Holder.Reference<BannerPattern>> patterns = new ArrayList<>();
    private int patternIndex, dye = DyeColor.WHITE.getId();
    private EditBox hex;

    NationScreen(BlockPos pos, Nation existing) {
        super(tr(existing == null ? "create_nation" : "edit_nation"));
        this.pos = pos;
        this.editing = existing != null;
        if (existing != null) {
            Nation copy = Nation.load(existing.save());
            draft.id = copy.id;
            draft.name = copy.name;
            draft.color = copy.color;
            draft.baseDye = copy.baseDye;
            draft.layers.addAll(copy.layers);
        }
    }

    private int left() {
        return width / 2 - 150;
    }

    @Override
    protected void init() {
        patterns.clear();
        minecraft.level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN).listElements()
                .filter(p -> !p.key().location().getPath().equals("base"))
                .forEach(patterns::add);

        int x = left(), y = top();
        EditBox name = addRenderableWidget(new EditBox(font, x, y + 22, 200, 18, tr("nation_name")));
        name.setMaxLength(NationService.MAX_NAME);
        name.setValue(draft.name);
        name.setHint(tr("nation_name"));
        name.setResponder(value -> draft.name = value);

        hex = addRenderableWidget(new EditBox(font, x, y + 54, 60, 18, tr("map_color")));
        hex.setMaxLength(6);
        hex.setValue(String.format(Locale.ROOT, "%06X", draft.color));
        hex.setResponder(value -> {
            if (value.matches("[0-9a-fA-F]{6}")) draft.color = Integer.parseInt(value, 16);
        });

        cycler(y + 80, tr("base_color", dyeName(draft.baseDye)),
                step -> draft.baseDye = Math.floorMod(draft.baseDye + step, 16));
        cycler(y + 104, patterns.isEmpty() ? Component.literal("-") : Component.translatable(
                        patterns.get(patternIndex).value().translationKey() + "." + DyeColor.byId(dye).getName()),
                step -> patternIndex = Math.floorMod(patternIndex + step, Math.max(1, patterns.size())));
        cycler(y + 128, tr("layer_color", dyeName(dye)), step -> dye = Math.floorMod(dye + step, 16));

        Button add = addRenderableWidget(Button.builder(tr("add_layer"), b -> {
            draft.layers.add(new Nation.Layer(patterns.get(patternIndex).key().location().toString(), dye));
            rebuildWidgets();
        }).bounds(x, y + 152, 98, 20).build());
        add.active = draft.layers.size() < Nation.MAX_LAYERS && !patterns.isEmpty();
        Button remove = addRenderableWidget(Button.builder(tr("remove_layer"), b -> {
            draft.layers.remove(draft.layers.size() - 1);
            rebuildWidgets();
        }).bounds(x + 102, y + 152, 98, 20).build());
        remove.active = !draft.layers.isEmpty();

        addRenderableWidget(Button.builder(tr("copy_banner"), b -> copyFromHand())
                .bounds(x, y + 176, 200, 20).build());
        addRenderableWidget(Button.builder(tr("save"), b -> submit()).bounds(x, y + 204, 98, 20).build());
        addRenderableWidget(Button.builder(tr("cancel"), b -> onClose()).bounds(x + 102, y + 204, 98, 20).build());
    }

    private void cycler(int y, Component label, IntConsumer change) {
        int x = left();
        addRenderableWidget(Button.builder(Component.literal("<"), b -> {
            change.accept(-1);
            rebuildWidgets();
        }).bounds(x, y, 20, 20).build());
        addRenderableWidget(Button.builder(label, b -> {
            change.accept(1);
            rebuildWidgets();
        }).bounds(x + 22, y, 156, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            change.accept(1);
            rebuildWidgets();
        }).bounds(x + 180, y, 20, 20).build());
    }

    private static Component dyeName(int id) {
        return Component.translatable("color.minecraft." + DyeColor.byId(id).getName());
    }

    private void copyFromHand() {
        ItemStack held = minecraft.player.getMainHandItem();
        if (!(held.getItem() instanceof BannerItem banner)) {
            error = tr("hold_banner");
            return;
        }
        draft.baseDye = banner.getColor().getId();
        draft.layers.clear();
        for (var layer : held.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY).layers()) {
            if (draft.layers.size() >= Nation.MAX_LAYERS) break;
            layer.pattern().unwrapKey().ifPresent(key ->
                    draft.layers.add(new Nation.Layer(key.location().toString(), layer.color().getId())));
        }
        error = null;
        rebuildWidgets();
    }

    private void submit() {
        CompoundTag tag = new CompoundTag();
        tag.putString("action", "nation");
        tag.put("draft", draft.save());
        if (editing) tag.putUUID("nation", draft.id);
        if (pos != null) tag.putLong("pos", pos.asLong());
        ClientHooks.send(tag);
    }

    private int swatchX(int i) {
        return left() + 68 + (i % 8) * 16;
    }

    private int swatchY(int i) {
        return top() + 46 + (i / 8) * 14;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < SWATCHES.length; i++) {
            if (mouseX >= swatchX(i) && mouseX < swatchX(i) + 14 && mouseY >= swatchY(i) && mouseY < swatchY(i) + 12) {
                draft.color = SWATCHES[i];
                hex.setValue(String.format(Locale.ROOT, "%06X", draft.color));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawString(font, tr("map_color"), left(), top() + 43, 0xA0A0A0);
        for (int i = 0; i < SWATCHES.length; i++) {
            g.fill(swatchX(i), swatchY(i), swatchX(i) + 14, swatchY(i) + 12, 0xFF000000 | SWATCHES[i]);
        }
        int px = width / 2 + 70, py = top() + 22;
        g.fill(px, py, px + 80, py + 130, 0x80000000);
        g.fill(px, py + 134, px + 80, py + 146, 0xFF000000 | draft.color);
        g.pose().pushPose();
        g.pose().translate(px, py + 20, 0);
        g.pose().scale(5, 5, 5);
        g.renderItem(Banners.stack(draft, minecraft.level.registryAccess()), 0, 0);
        g.pose().popPose();
        g.drawCenteredString(font, tr("layers", draft.layers.size(), Nation.MAX_LAYERS), px + 40, py + 150, 0xA0A0A0);
    }
}
