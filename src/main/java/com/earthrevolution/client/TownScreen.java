package com.earthrevolution.client;

import com.earthrevolution.NationService;
import com.earthrevolution.data.Town;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

/** Founds a town (townId == null) or renames one. */
public class TownScreen extends FormScreen {
    private final BlockPos pos;
    private final UUID nationId, townId;
    private String name = "";

    TownScreen(BlockPos pos, UUID nationId, UUID townId) {
        super(tr(townId == null ? "found_town" : "edit_town"));
        this.pos = pos;
        this.nationId = nationId;
        this.townId = townId;
        Town town = townId == null ? null : ClientHooks.data.towns.get(townId);
        if (town != null) name = town.name;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = top() + 44;
        EditBox box = addRenderableWidget(new EditBox(font, x, y, 200, 20, tr("town_name")));
        box.setMaxLength(NationService.MAX_NAME);
        box.setValue(name);
        box.setResponder(value -> name = value);
        setInitialFocus(box);
        addRenderableWidget(Button.builder(tr("save"), b -> submit()).bounds(x, y + 30, 98, 20).build());
        addRenderableWidget(Button.builder(tr("cancel"), b -> onClose()).bounds(x + 102, y + 30, 98, 20).build());
    }

    private void submit() {
        CompoundTag tag = new CompoundTag();
        tag.putString("action", townId == null ? "create_town" : "rename_town");
        tag.putString("name", name);
        tag.putUUID("nation", nationId);
        if (townId != null) tag.putUUID("town", townId);
        if (pos != null) tag.putLong("pos", pos.asLong());
        ClientHooks.send(tag);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawString(font, tr("town_name"), width / 2 - 100, top() + 32, 0xA0A0A0);
    }
}
