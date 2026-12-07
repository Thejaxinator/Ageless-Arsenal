package com.jax.destiny2mc.client.ui;

/**
 * Station-isolated header for Armory Foundry (Destiny + Marathon) and Vanguard Bounty Board (Vendor only)
 * on an 800 x 450 virtual canvas:
 * - Armory Foundry Station: Group 0 = DESTINY (Engram Crafting | Mod & Column Reroll),
 *   Group 1 = MARATHON (Fabricator | Chips & Mods)
 * - Vanguard Bounty Board Station: Dedicated VENDOR header (Bounties & Requisitions)
 */
public final class GunsmithNavigation {
    public static final int DESTINY = 0, MARATHON = 1, VENDOR = 2, FIRST_TOOL = 0, SECOND_TOOL = 1;

    private record Tab(int x, int y, int width, int height) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + width && my >= y && my < y + height;
        }
    }

    private static final Tab[] FOUNDRY_FRANCHISES = {
            new Tab(480, 5, 144, 28),
            new Tab(630, 5, 144, 28)
    };
    private static final Tab[] TOOLS = {
            new Tab(421, 38, 172, 22),
            new Tab(600, 38, 174, 22)
    };
    private static final String[] FRANCHISE_NAMES = {"Destiny", "Marathon", "Vendor"};
    private static final String[][] TOOL_NAMES = {
            {"Engram Crafting", "Mod & Column Reroll"},
            {"Fabricator", "Chips & Mods"},
            {"Bounties & Parts", "Bounties & Parts"}
    };
    private static final int IVORY = 0xfff5f5f5;

    private GunsmithNavigation() {}

    public static int franchiseAt(double x, double y, boolean vendorOnly) {
        if (vendorOnly) return -1;
        return hit(FOUNDRY_FRANCHISES, x, y);
    }

    public static int toolAt(double x, double y) {
        return hit(TOOLS, x, y);
    }

    private static int hit(Tab[] tabs, double x, double y) {
        for (int i = 0; i < tabs.length; i++) if (tabs[i].contains(x, y)) return i;
        return -1;
    }

    public static String location(int franchise, int tool) {
        int f = Math.clamp(franchise, 0, 2);
        int t = Math.clamp(tool, 0, 1);
        return FRANCHISE_NAMES[f] + ", " + TOOL_NAMES[f][t];
    }

    public static void draw(UiCanvas c, int franchise, int tool, boolean vendorOnly, double mx, double my) {
        if (vendorOnly || franchise == VENDOR) {
            drawVendorOnlyHeader(c);
        } else if (franchise == MARATHON) {
            drawMarathon(c, franchise, tool, mx, my);
        } else {
            drawDestinyFoundry(c, franchise, tool, mx, my);
        }
    }

    private static void drawVendorOnlyHeader(UiCanvas c) {
        int headerGlass = 0x880B1015;
        int hairline = 0x48ffffff;
        int muted = 0xffb8c4ce;
        int gold = 0xffceae33;

        c.fill(0, 0, 800, 38, headerGlass);
        c.fill(0, 38, 800, 1, hairline);
        c.guiTexture("destiny/emblem_vanguard.png", 24, 9, 20, 20, gold);
        c.text(50, 10, "VANGUARD TERMINAL", IVORY, 1.25f);
        c.text(204, 14, "BOUNTIES & REQUISITIONS", muted, 0.82f);
        c.text(566, 14, "[TAB] SWITCH BOUNTIES / REQUISITIONS", muted, 0.78f);
    }

    private static void drawMarathon(UiCanvas c, int franchise, int tool, double mx, double my) {
        int headerSlate = 0xe8121620;
        int lime = 0xff92e82c;
        int cyan = 0xff34dec9;
        int edge = 0x4498a2b3;
        int muted = 0xff9fa7b5;

        c.fill(0, 0, 800, 65, headerSlate);
        c.fill(0, 65, 800, 1, lime);
        c.text(27, 11, "ARMORY FOUNDRY", IVORY, 1.65f);
        c.text(28, 40, "TRAXUS / CYBERACME ARMORY  •  TAU CETI IV", lime, .84f);

        for (int i = 0; i < FOUNDRY_FRANCHISES.length; i++) {
            Tab box = FOUNDRY_FRANCHISES[i];
            boolean current = franchise == i;
            boolean hovered = box.contains(mx, my);
            int bg = current ? 0x3892e82c : (hovered ? 0x1effffff : 0x12ffffff);
            int border = current ? lime : (hovered ? cyan : edge);
            int color = current ? 0xffffffff : (hovered ? IVORY : muted);
            c.fill(box.x, box.y, box.width, box.height, bg);
            c.outline(box.x, box.y, box.width, box.height, border);
            mark(c, i, box.x + 16, box.y + 14, current ? lime : color);
            c.text(box.x + 33, box.y + 8, FRANCHISE_NAMES[i].toUpperCase(), color, 1.08f);
            if (current) c.fill(box.x, box.y + box.height - 2, box.width, 2, lime);
        }

        for (int i = 0; i < TOOLS.length; i++) {
            Tab box = TOOLS[i];
            boolean current = i == tool, hovered = box.contains(mx, my);
            int bg = current ? 0x2834dec9 : (hovered ? 0x18ffffff : 0x0cffffff);
            int color = current || hovered ? 0xffffffff : muted;
            c.fill(box.x, box.y, box.width, box.height, bg);
            if (current || hovered) c.outline(box.x, box.y, box.width, box.height, current ? cyan : edge);
            int x = box.x + 11, y = box.y + 11;
            c.diamond(x, y, 3, current ? lime : edge);
            if (current) c.fill(x - 1, y - 1, 3, 3, lime);
            c.text(x + 12, box.y + 6, TOOL_NAMES[MARATHON][i], color, 0.94f);
            c.fill(box.x, box.y + box.height - 2, box.width, current ? 2 : 1,
                    current ? lime : (hovered ? cyan : edge));
        }
    }

    private static void drawDestinyFoundry(UiCanvas c, int franchise, int tool, double mx, double my) {
        int headerGlass = 0xB80B1015;
        int hairline = 0x48ffffff;
        int hairlineSoft = 0x24ffffff;
        int muted = 0xffb8c4ce;
        int gold = 0xffceae33;
        int d1Blue = 0x554684b8;

        c.fill(0, 0, 800, 65, headerGlass);
        c.fill(0, 65, 800, 1, hairline);

        c.guiTexture("destiny/emblem_tricorn.png", 26, 12, 22, 22, 0xddffffff);
        c.text(54, 11, "ARMORY FOUNDRY", IVORY, 1.65f);
        c.text(55, 40, "ENGRAM SYNTHESIS  •  SINGLE-COLUMN PERK REROLLING", muted, .84f);

        for (int i = 0; i < FOUNDRY_FRANCHISES.length; i++) {
            Tab box = FOUNDRY_FRANCHISES[i];
            boolean current = franchise == i;
            boolean hovered = box.contains(mx, my);
            int bg = current ? d1Blue : (hovered ? 0x26ffffff : 0x120d1013);
            int border = current ? 0xffffffff : (hovered ? 0x88ffffff : hairlineSoft);
            int color = current || hovered ? 0xffffffff : muted;
            c.fill(box.x, box.y, box.width, box.height, bg);
            c.outline(box.x, box.y, box.width, box.height, border);
            mark(c, i, box.x + 16, box.y + 14, current ? gold : color);
            c.text(box.x + 33, box.y + 8, FRANCHISE_NAMES[i].toUpperCase(), color, 1.08f);
            if (current) c.fill(box.x, box.y + box.height - 2, box.width, 2, gold);
        }

        for (int i = 0; i < TOOLS.length; i++) {
            Tab box = TOOLS[i];
            boolean current = i == tool, hovered = box.contains(mx, my);
            int bg = current ? 0x384684b8 : (hovered ? 0x18ffffff : 0x10ffffff);
            int color = current || hovered ? 0xffffffff : muted;
            c.fill(box.x, box.y, box.width, box.height, bg);
            if (current || hovered) c.outline(box.x, box.y, box.width, box.height, current ? 0xffffffff : hairline);
            int x = box.x + 11, y = box.y + 11;
            c.diamond(x, y, 3, current ? 0xff68b868 : hairline);
            if (current) c.fill(x - 1, y - 1, 3, 3, 0xff68b868);
            c.text(x + 12, box.y + 6, TOOL_NAMES[DESTINY][i], color, 0.94f);
            c.fill(box.x, box.y + box.height - 2, box.width, current ? 2 : 1,
                    current ? 0xff68b868 : (hovered ? 0x80ffffff : hairlineSoft));
        }
    }

    private static void mark(UiCanvas c, int franchise, int x, int y, int color) {
        if (franchise == DESTINY) {
            c.guiTexture("destiny/emblem_tricorn.png", x - 8, y - 8, 16, 16, color);
        } else if (franchise == MARATHON) {
            c.outline(x - 6, y - 6, 13, 13, color);
            c.fill(x - 2, y - 4, 5, 5, color);
            c.fill(x - 1, y + 3, 3, 4, color);
        } else {
            c.guiTexture("destiny/emblem_vanguard.png", x - 8, y - 8, 16, 16, color);
        }
    }
}
