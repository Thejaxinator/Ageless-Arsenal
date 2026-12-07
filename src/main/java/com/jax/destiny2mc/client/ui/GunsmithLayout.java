package com.jax.destiny2mc.client.ui;

import java.util.List;

public final class GunsmithLayout {
    private static final int BACKDROP = 0xff131e27, MARATHON_BACKDROP = 0xff10141d,
            PANE = 0xb0121b24, FOOTER = 0xff000000,
            HAIRLINE = 0x48ffffff, HAIRLINE_SOFT = 0x22ffffff,
            WHITE = 0xffffffff, TEXT = 0xfff5f5f5, MUTED = 0xffb8c4ce, DIM = 0xff8c9aa6,
            PERK_BLUE = 0xff4684b8, MARATHON_LIME = 0xff92e82c,
            UPGRADE_GREEN = 0xff68b868, EXOTIC_GOLD = 0xffceae33, EXOTIC_WASH = 0x48ceae33,
            LEGENDARY_PURPLE = 0xff6e4387, LEGENDARY_WASH = 0x524f3264, RARE_BLUE = 0xff5076a3, DANGER = 0xffd9534f;
    private static final String[] DEFAULT_TITLES = {"BARREL", "MAGAZINE", "TRAIT 1", "TRAIT 2", "MASTERWORK", "MOD"};

    public record Row(int id, String title, String subtitle) {}
    public record Cost(String name, int have, int need) {}
    public record State(int page, int selected, int scroll, List<Row> rows, String title, String subtitle, String intrinsic, int item,
                        List<Cost> costs, boolean canApply, String[] sockets, String[] socketTitles, int[] socketPerkIds,
                        boolean marathonTheme, int socket, List<Row> options, int chosen, boolean columnPinned,
                        String description, String status) {}

    public static int rowHit(double x, double y, int scroll, int count) {
        if (x < 26 || x > 224 || y < 115 || y >= 379) return -1;
        int i = scroll + (int) ((y - 115) / 22);
        return i < count ? i : -1;
    }

    public static int socketHit(double x, double y) {
        if (x < 246 || x >= 766 || y < 244 || y >= 342) return -1;
        int col = (int) ((x - 246) / 176), row = (int) ((y - 244) / 52);
        if (col > 2 || y >= 244 + row * 52 + 44 || x >= 246 + col * 176 + 168) return -1;
        return row * 3 + col;
    }

    public static int optionHit(double x, double y, int count) {
        int step = count > 4 ? 18 : 27;
        if (x < 526 || x >= 772 || y < 114 || y >= 114 + count * step) return -1;
        return (int) ((y - 114) / step);
    }

    public static void draw(UiCanvas c, State s) {
        c.fill(0, 0, 800, 450, s.marathonTheme ? MARATHON_BACKDROP : BACKDROP);
        for (int i = 5; i >= 1; i--) {
            c.fill(380 - i * 66, 224 - i * 42, i * 132, i * 84, s.marathonTheme ? 0x121d2d22 : 0x122c4659);
        }
        c.ring(380, 220, 148, 148, 0x16ffffff);
        c.ring(380, 220, 108, 108, 0x20ffffff);
        if (!s.marathonTheme) {
            c.guiTexture("destiny/crest_gunsmith.png", 698, 344, 68, 68, 0x18dce8f2);
        }

        int primaryAccent = s.marathonTheme ? MARATHON_LIME : PERK_BLUE;

        c.fill(0, 422, 800, 28, FOOTER);

        c.fill(26, 82, 200, 326, PANE);
        c.fill(26, 82, 200, 1, HAIRLINE);
        c.fill(26, 108, 200, 1, HAIRLINE_SOFT);
        String railHeader = s.page == 0
                ? (s.marathonTheme ? "RUNNER SCHEMATICS" : "ENGRAMS & FRAMES")
                : (s.marathonTheme ? "CARRIED RUNNER ARMS" : "CARRIED WEAPONS");
        c.text(36, 92, railHeader, MUTED, .85f);

        int end = Math.min(s.rows.size(), s.scroll + 12);
        for (int i = s.scroll; i < end; i++) {
            Row r = s.rows.get(i);
            int y = 115 + (i - s.scroll) * 22;
            boolean sel = i == s.selected;
            String subLow = r.subtitle != null ? r.subtitle.toLowerCase() : "";
            int stripe = subLow.contains("exotic") || subLow.contains("pinnacle") ? EXOTIC_GOLD
                    : (subLow.contains("rare") ? RARE_BLUE
                    : (subLow.contains("starter") || subLow.contains("uncommon") ? UPGRADE_GREEN : LEGENDARY_PURPLE));
            c.fill(29, y, 194, 21, sel ? (s.marathonTheme ? 0x3892e82c : 0x444684b8) : 0x12ffffff);
            c.fill(29, y, 3, 21, stripe);
            if (sel) c.outline(29, y, 194, 21, s.marathonTheme ? MARATHON_LIME : WHITE);
            c.text(37, y + 7, r.title, sel ? WHITE : TEXT, .80f);
        }
        if (s.rows.isEmpty()) {
            c.wrap(37, 140, s.marathonTheme
                    ? "Carry a Tau Ceti Runner firearm to calibrate chips, pin sockets, or reroll columns."
                    : "Carry an Arsenal weapon to reroll a perk column, pin sockets, or polarize.", 25, MUTED);
        }
        c.text(36, 390, s.rows.size() + " entries  •  SCROLL", DIM, .75f);

        String subLow = s.subtitle != null ? s.subtitle.toLowerCase() : "";
        boolean exotic = subLow.contains("exotic") || subLow.contains("pinnacle");
        int headerW = s.page == 0 ? 526 : 264;
        c.fill(246, 82, headerW, 38, exotic ? EXOTIC_WASH : LEGENDARY_WASH);
        c.fill(246, 82, 3, 38, exotic ? EXOTIC_GOLD : (s.marathonTheme ? MARATHON_LIME : LEGENDARY_PURPLE));
        c.fill(246, 82, headerW, 1, HAIRLINE);
        c.text(256, 87, s.title, WHITE, 1.12f);
        c.text(256, 106, s.subtitle, TEXT, .80f);

        if (s.page == 0) {
            c.ring(374, 224, 112, 94, 0x28ffffff);
            c.ring(374, 224, 118, 100, 0x14ffffff);
            c.item(s.item, 272, 137, 202);

            c.fill(526, 128, 246, 224, PANE);
            c.fill(526, 128, 246, 1, HAIRLINE);
            c.text(540, 139, s.marathonTheme ? "FABRICATOR REQUISITION" : "FOUNDRY REQUIREMENTS", MUTED, .85f);
            c.line(540, 158, 757, 158, HAIRLINE_SOFT);
            int i = 0;
            for (Cost cost : s.costs) {
                if (i >= 4) break;
                int y = 168 + i++ * 42;
                boolean enough = cost.have >= cost.need;
                c.text(540, y, cost.name, TEXT, .78f);
                c.text(540, y + 12, cost.have + " / " + cost.need, enough ? WHITE : DANGER, .92f);
                c.fill(540, y + 25, 217, 3, 0x26ffffff);
                int fillW = cost.need <= 0 ? 217 : Math.min(217, (int) Math.round(217.0 * cost.have / cost.need));
                c.fill(540, y + 25, fillW, 3, enough ? UPGRADE_GREEN : DANGER);
            }
            c.fill(246, 336, 266, 72, PANE);
            c.fill(246, 336, 266, 1, HAIRLINE_SOFT);
            c.wrap(254, 344, s.intrinsic, 38, TEXT);
            String actionLbl = s.item >= 2000
                    ? (s.canApply ? "SYNTHESIZE / FOCUS ENGRAM" : "REQUIREMENTS MISSING")
                    : (s.canApply ? (s.marathonTheme ? "FABRICATE RUNNER ARM" : "ASSEMBLE FRAME") : "MATERIALS MISSING");
            button(c, 526, 363, 246, actionLbl, s.canApply, primaryAccent);
        } else {
            c.ring(375, 182, 70, 47, 0x28ffffff);
            c.item(s.item, 297, 123, 155);

            c.fill(520, 82, 253, 156, PANE);
            c.fill(520, 82, 253, 1, HAIRLINE);
            String[] titles = (s.socketTitles != null && s.socketTitles.length == 6) ? s.socketTitles : DEFAULT_TITLES;
            String colHdr = s.sockets.length == 6
                    ? ("COLUMN: " + titles[s.socket] + " (" + s.options.size() + " ROLLED)")
                    : "SELECT A WEAPON";
            c.text(532, 92, colHdr, s.columnPinned ? EXOTIC_GOLD : MUTED, .80f);
            c.line(532, 108, 761, 108, HAIRLINE_SOFT);

            boolean compact = s.options.size() > 4;
            int step = compact ? 18 : 27;
            int boxH = compact ? 16 : 24;
            int oi = 0;
            for (Row r : s.options) {
                int y = 114 + oi * step;
                boolean sel = r.id == s.chosen;
                boolean lockedOpt = r.subtitle != null && r.subtitle.contains("LOCKED");
                c.fill(526, y, 240, boxH, sel ? (s.marathonTheme ? 0x3892e82c : 0x524684b8) : (lockedOpt ? 0x10ffffff : 0x241d2e3d));
                c.outline(526, y, 240, boxH, sel ? (s.marathonTheme ? MARATHON_LIME : WHITE) : (lockedOpt ? HAIRLINE_SOFT : UPGRADE_GREEN));
                int icSz = compact ? 12 : 16;
                c.fill(530, y + 3, icSz + 2, icSz + 2, sel ? primaryAccent : (lockedOpt ? 0x331c2630 : 0x77243a4c));
                c.perkIcon(r.id, 531, y + 4, icSz, lockedOpt ? 0x77b8c4ce : 0xffffffff);
                c.text(536 + icSz, y + (compact ? 4 : 8), r.title, sel ? WHITE : (lockedOpt ? DIM : TEXT), compact ? .70f : .77f);
                oi++;
            }

            for (int slot = 0; slot < 6; slot++) {
                int x = 246 + (slot % 3) * 176, y = 244 + (slot / 3) * 52;
                boolean sel = slot == s.socket;
                int pid = (s.socketPerkIds != null && slot < s.socketPerkIds.length) ? s.socketPerkIds[slot] : (101 + slot * 100);
                boolean pinnedCard = s.sockets.length == 6 && s.sockets[slot] != null && s.sockets[slot].startsWith("★");
                c.fill(x, y, 168, 44, sel ? (s.marathonTheme ? 0x3892e82c : 0x524684b8) : PANE);
                c.outline(x, y, 168, 44, sel ? (s.marathonTheme ? MARATHON_LIME : WHITE) : (pinnedCard ? EXOTIC_GOLD : HAIRLINE_SOFT));
                c.fill(x + 7, y + 7, 28, 28, sel ? primaryAccent : 0x881d2f3e);
                c.outline(x + 7, y + 7, 28, 28, sel ? WHITE : (pinnedCard ? EXOTIC_GOLD : UPGRADE_GREEN));
                c.perkIcon(pid, x + 11, y + 11, 20, 0xffffffff);
                c.text(x + 41, y + 8, titles[slot] + (sel ? " [TARGET]" : ""), sel ? WHITE : (pinnedCard ? EXOTIC_GOLD : MUTED), .71f);
                c.text(x + 41, y + 23, s.sockets.length == 6 ? s.sockets[slot] : "--", TEXT, .74f);
            }
            c.wrap(248, 349, s.description, 72, TEXT);
            String colTarget = s.sockets.length == 6 ? titles[s.socket] : "COLUMN";
            c.text(248, 375, s.columnPinned
                    ? ("★ Column [" + colTarget + "] is Pinned: press [F] to unpin or [R] to switch columns.")
                    : ("Target Column: [" + colTarget + "]. Rerolls this column while preserving the other five."),
                    s.columnPinned ? EXOTIC_GOLD : UPGRADE_GREEN, .70f);

            boolean hasGun = s.item >= 1000;
            button(c, 246, 391, 96, "EXAMINE", hasGun, primaryAccent);
            button(c, 348, 391, 130, "[R] NEXT COL: " + shortCol(s.socket, s.marathonTheme), hasGun, UPGRADE_GREEN);
            button(c, 484, 391, 158, "REROLL " + colTarget, hasGun && !s.columnPinned, LEGENDARY_PURPLE);
            button(c, 648, 391, 124, s.columnPinned ? "UNPIN COL [F]" : "PIN COL [F]", hasGun, EXOTIC_GOLD);
        }

        if (!s.status.isEmpty()) c.text(476, 431, s.status, 0xff8fd0ff, .74f);
        c.text(20, 431, "[Click] Inspect   [R] Next Column   [F] Pin Col   [P] Polarize   [K] Awaken   [L] Lock   [Shift+X] Dismantle", TEXT, .69f);
    }

    private static String shortCol(int sock, boolean marathon) {
        if (marathon) {
            return switch (sock) {
                case 0 -> "BRL";
                case 1 -> "MAG";
                case 2 -> "CHP 1";
                case 3 -> "CHP 2";
                case 4 -> "OPT";
                default -> "CORE";
            };
        }
        return switch (sock) {
            case 0 -> "BRL";
            case 1 -> "MAG";
            case 2 -> "TRT 1";
            case 3 -> "TRT 2";
            case 4 -> "MW";
            default -> "MOD";
        };
    }

    private static void button(UiCanvas c, int x, int y, int w, String label, boolean enabled, int accent) {
        c.fill(x, y, w, 25, enabled ? ((0x58 << 24) | (accent & 0x00ffffff)) : 0x10ffffff);
        c.fill(x, y, 3, 25, enabled ? accent : HAIRLINE_SOFT);
        c.outline(x, y, w, 25, enabled ? WHITE : HAIRLINE_SOFT);
        c.text(x + 9, y + 9, label, enabled ? WHITE : DIM, .74f);
    }
}
