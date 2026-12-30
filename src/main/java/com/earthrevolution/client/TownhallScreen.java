package com.earthrevolution.client;

import com.earthrevolution.data.Nation;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

public class TownhallScreen extends FormScreen {
    private static final int PER_PAGE = 5;
    private final BlockPos pos;
    private boolean choosing;
    private int page;

    TownhallScreen(BlockPos pos) {
        super(tr("townhall"));
        this.pos = pos;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = top() + 24;
        if (!choosing) {
            Button join = addRenderableWidget(Button.builder(tr("join_nation"), b -> {
                choosing = true;
                rebuildWidgets();
            }).bounds(x, y, 200, 20).build());
            join.active = !ClientHooks.data.nations.isEmpty();
            addRenderableWidget(Button.builder(tr("new_nation"),
                    b -> minecraft.setScreen(new NationScreen(pos, null))).bounds(x, y + 24, 200, 20).build());
            addRenderableWidget(Button.builder(tr("cancel"), b -> onClose()).bounds(x, y + 56, 200, 20).build());
            return;
        }
        List<Nation> nations = new ArrayList<>(ClientHooks.data.nations.values());
        int pages = Math.max(1, (nations.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.floorMod(page, pages);
        for (int i = page * PER_PAGE; i < Math.min(nations.size(), (page + 1) * PER_PAGE); i++) {
            Nation n = nations.get(i);
            addRenderableWidget(Button.builder(
                    net.minecraft.network.chat.Component.literal(n.name).withStyle(s -> s.withColor(n.color)),
                    b -> minecraft.setScreen(new TownScreen(pos, n.id, null)))
                    .bounds(x, y + (i % PER_PAGE) * 22, 200, 20).build());
        }
        if (pages > 1) {
            addRenderableWidget(Button.builder(tr("next_page", page + 1, pages), b -> {
                page++;
                rebuildWidgets();
            }).bounds(x, y + PER_PAGE * 22, 200, 20).build());
        }
        addRenderableWidget(Button.builder(tr("back"), b -> {
            choosing = false;
            rebuildWidgets();
        }).bounds(x, y + (PER_PAGE + 1) * 22 + 4, 200, 20).build());
    }
}
