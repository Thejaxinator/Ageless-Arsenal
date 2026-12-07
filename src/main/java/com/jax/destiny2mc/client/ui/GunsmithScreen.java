package com.jax.destiny2mc.client.ui;

import com.jax.destiny2mc.ageless.materials.FactionComponents;
import com.jax.destiny2mc.binder.client.GearHoverCard;
import com.jax.destiny2mc.client.ClientScreenHelper;
import com.jax.destiny2mc.client.HudConfig;
import com.jax.destiny2mc.gunsmith.GunsmithRecipes;
import com.jax.destiny2mc.item.DestinyGunItem;
import com.jax.destiny2mc.network.GunsmithPerkSwapPayload;
import com.jax.destiny2mc.progression.FoundryEngine;
import com.jax.destiny2mc.progression.GearProgressionEngine;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.jax.destiny2mc.progression.ProgressionComponents;
import com.jax.destiny2mc.progression.ProgressionItems;
import com.jax.destiny2mc.progression.ProgressionPayloads;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import com.jax.destiny2mc.tenno.client.TennoFoundryPage;
import com.jax.destiny2mc.tenno.client.TennoModPage;
import com.jax.destiny2mc.vendor.client.VanguardVendorPage;
import com.jax.destiny2mc.weapon.WeaponPerkRegistry;
import com.jax.destiny2mc.weapon.WeaponSpec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import static com.jax.destiny2mc.client.ui.GunsmithNavigation.*;

/**
 * Station-isolated Workstation Controller:
 * - Armory Foundry Block (vendorOnly = false): strictly Foundry (Engram Crafting & Single-Column Reroll) + Tenno (Blueprints & 8-Slot Weapon Mods).
 * - Vanguard Bounty Board Block (vendorOnly = true): strictly Vanguard Quartermaster & Bounty Board.
 */
public class GunsmithScreen extends Screen {
    private final boolean vendorOnly;
    private int franchise = DESTINY;
    private final int[] tools = {FIRST_TOOL, FIRST_TOOL, FIRST_TOOL};
    private int selected, scroll, socket, chosen = -1, cooldown;
    private final TennoFoundryPage foundry = new TennoFoundryPage();
    private final TennoModPage mods = new TennoModPage();
    private final VanguardVendorPage vendor = new VanguardVendorPage();
    private String status = "";

    public GunsmithScreen() {
        this(DESTINY);
    }

    public GunsmithScreen(int initialFranchise) {
        super(Component.literal(initialFranchise == VENDOR ? "Vanguard Terminal" : "Armory Foundry"));
        this.vendorOnly = (initialFranchise == VENDOR);
        this.franchise = this.vendorOnly ? VENDOR : Math.clamp(initialFranchise, DESTINY, WARFRAME);
    }

    public boolean isVendorOnly() { return vendorOnly; }
    public int activeFranchise() { return franchise; }
    public int activeTool() { return tools[franchise]; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void tick() { if (cooldown > 0) cooldown--; }
    @Override public void removed() { mods.close(); super.removed(); }
    private float scale() { return Math.min(width / 800f, height / 450f); }
    private double mx(double x) { return (x - (width - 800 * scale()) / 2) / scale(); }
    private double my(double y) { return (y - (height - 450 * scale()) / 2) / scale(); }
    private boolean onMods() { return franchise == WARFRAME && activeTool() == SECOND_TOOL; }

    private void navigate(int nextFranchise, int nextTool) {
        if (vendorOnly) return;
        nextFranchise = Math.clamp(nextFranchise, DESTINY, WARFRAME);
        nextTool = Math.clamp(nextTool, 0, 1);
        if (nextFranchise == franchise && nextTool == activeTool()) return;
        if (nextFranchise == DESTINY && nextTool != tools[DESTINY]) {
            selected = 0; scroll = 0; socket = 0; chosen = -1; status = "";
        }
        franchise = nextFranchise;
        tools[franchise] = nextTool;
        if (onMods()) mods.enter();
        if (minecraft != null) {
            minecraft.getNarrator().sayNow(Component.literal(location(franchise, activeTool())));
        }
    }

    private ItemStack item(int id) {
        if (minecraft == null || minecraft.player == null || id < 0) return ItemStack.EMPTY;
        if (id >= 2000) return FoundryEngine.previewStack(id - 2000);
        return id >= 1000 ? minecraft.player.getInventory().getItem(id - 1000) : GunsmithRecipes.createResultStack(id);
    }

    private GunsmithLayout.State snapshot() {
        Player player = minecraft.player;
        boolean crafting = activeTool() == FIRST_TOOL;
        List<GunsmithLayout.Row> rows = new ArrayList<>();
        if (player != null && crafting) {
            for (FoundryEngine.FoundryProgram prog : FoundryEngine.programs()) {
                rows.add(new GunsmithLayout.Row(2000 + prog.id(), prog.title(), prog.subtitle()));
            }
            for (WeaponSpec gun : WeaponSpec.ALL) {
                if (GunsmithRecipes.visible(player, gun)) {
                    String tag = gun.isExotic ? "Exotic Collection Re-Pull" : "Starter / Uncommon Frame";
                    rows.add(new GunsmithLayout.Row(GunsmithRecipes.recipeForWeapon(gun), gun.displayName, tag));
                }
            }
        } else if (player != null) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.getItem() instanceof DestinyGunItem gun) {
                    boolean locked = ProgressionComponents.isItemLocked(stack);
                    int nodes = ProgressionComponents.getWeaponRank(stack);
                    int maxN = WeaponPerkRegistry.getTotalUnlockableNodes(stack, gun.spec);
                    rows.add(new GunsmithLayout.Row(1000 + i,
                            (locked ? "🔒 " : "") + gun.spec.displayName,
                            "Nodes " + Math.min(nodes, maxN) + "/" + maxN + " • Slot " + (i + 1)));
                }
            }
        }

        selected = Mth.clamp(selected, 0, Math.max(0, rows.size() - 1));
        scroll = Mth.clamp(scroll, 0, Math.max(0, rows.size() - 12));
        int id = rows.isEmpty() ? -1 : rows.get(selected).id();
        ItemStack stack = item(id);
        List<GunsmithLayout.Cost> costs = new ArrayList<>();
        List<GunsmithLayout.Row> options = new ArrayList<>();
        String title = "NO WEAPON SELECTED";
        String subtitle = "";
        String intrinsic = "";
        String[] sockets = new String[0];
        int[] socketPerkIds = new int[0];
        boolean colPinned = false;
        String description = "Select an owned weapon to Reroll any Perk Column (1-2 lower / 2-4 Legendary+ perks), Pin sockets, or Polarize.";
        boolean canApply = false;

        if (crafting && id >= 2000 && player != null) {
            FoundryEngine.FoundryProgram prog = FoundryEngine.programById(id - 2000);
            title = prog.title();
            subtitle = prog.subtitle();
            intrinsic = prog.detail();
            buildProgramCosts(player, prog, costs);
            canApply = FoundryEngine.canExecuteProgram(player, prog.id()) && cooldown == 0;
        } else if (crafting && stack.getItem() instanceof DestinyGunItem weapon) {
            WeaponSpec gun = weapon.spec;
            title = gun.displayName;
            subtitle = gun.frameLabel + (gun.isExotic ? " • Exotic Collection" : " • Starter/Uncommon");
            intrinsic = gun.perkTitle + ": " + gun.perkDesc;
            if (gun.isExotic) {
                costs.add(new GunsmithLayout.Cost("Glimmer", PlayerWallet.glimmer(player), 1500));
                costs.add(new GunsmithLayout.Cost("Legendary Shards", PlayerWallet.legendaryShards(player), 10));
            }
            for (var cost : GunsmithRecipes.costs(player, id)) {
                if (cost.item() != null && cost.count() > 0) {
                    costs.add(new GunsmithLayout.Cost(cost.item().getDescription().getString(),
                            GunsmithRecipes.countInInventory(player, cost.item()), cost.count()));
                }
            }
            canApply = GunsmithRecipes.canCraft(player, id) && cooldown == 0;
        } else if (!crafting && stack.getItem() instanceof DestinyGunItem weapon) {
            WeaponSpec gun = weapon.spec;
            int nodes = ProgressionComponents.getWeaponRank(stack);
            int maxNodes = WeaponPerkRegistry.getTotalUnlockableNodes(stack, gun);
            int pols = ProgressionComponents.getPolarizationCount(stack);
            title = gun.displayName + (ProgressionComponents.isItemLocked(stack) ? " [LOCKED]" : "");
            subtitle = "Nodes " + Math.min(nodes, maxNodes) + "/" + maxNodes
                    + (pols > 0 ? "  ★x" + pols : "") + "  •  " + gun.frameLabel;
            sockets = new String[6];
            socketPerkIds = new int[6];
            var roll = WeaponPerkRegistry.resolveRoll(stack, gun);
            for (int i = 0; i < 6; i++) {
                boolean pin = WeaponPerkRegistry.isSlotPinned(stack, i);
                int activeChoice = roll.activeChoice(i);
                socketPerkIds[i] = activeChoice;
                sockets[i] = (pin ? "★ " : "") + WeaponPerkRegistry.getPerkName(activeChoice)
                        + " (" + roll.columnSize(i) + ")";
            }
            colPinned = WeaponPerkRegistry.isSlotPinned(stack, socket);
            int active = roll.activeChoice(socket);
            List<Integer> colList = roll.column(socket);
            for (int rIdx = 0; rIdx < colList.size(); rIdx++) {
                int pid = colList.get(rIdx);
                boolean unl = (player != null && player.isCreative()) || WeaponPerkRegistry.isNodeUnlocked(stack, gun, socket, rIdx);
                int reqN = WeaponPerkRegistry.requiredNodeNumber(stack, gun, socket, rIdx);
                String tag = unl ? ("[R" + (rIdx + 1) + "] ") : ("[N" + reqN + "] ");
                options.add(new GunsmithLayout.Row(pid, tag + WeaponPerkRegistry.getPerkName(pid), unl ? "UNLOCKED" : "LOCKED"));
            }
            if (!colList.contains(chosen)) chosen = active;
            description = WeaponPerkRegistry.getPerkDesc(chosen);
            canApply = cooldown == 0;
        }

        return new GunsmithLayout.State(activeTool(), selected, scroll, rows,
                title, subtitle, intrinsic, id, costs, canApply,
                sockets, socketPerkIds, socket, options, chosen, colPinned, description, status);
    }

    private static void buildProgramCosts(Player p, FoundryEngine.FoundryProgram prog, List<GunsmithLayout.Cost> costs) {
        if (prog.glimmerCost() > 0) {
            costs.add(new GunsmithLayout.Cost("Glimmer", PlayerWallet.glimmer(p), prog.glimmerCost()));
        }
        if (prog.modCompCost() > 0) {
            costs.add(new GunsmithLayout.Cost("Mod Components", PlayerWallet.modComponents(p), prog.modCompCost()));
        }
        if (prog.shardCost() > 0) {
            costs.add(new GunsmithLayout.Cost("Legendary Shards", PlayerWallet.legendaryShards(p), prog.shardCost()));
        }
        if (prog.id() == 1) {
            costs.add(new GunsmithLayout.Cost("Carried Floor Engram", FoundryEngine.countCarryFloorEngrams(p), 1));
            return;
        }
        if (prog.id() == 12) {
            costs.add(new GunsmithLayout.Cost("Stabilized Exotic Engram", FoundryEngine.countStabilizedExoticEngrams(p), 1));
            return;
        }
        if (prog.engramOrPartItem() != null && prog.engramOrPartCount() > 0) {
            Item req = BuiltInRegistries.ITEM.get(prog.engramOrPartItem());
            costs.add(new GunsmithLayout.Cost(req.getDescription().getString(),
                    GunsmithRecipes.countInInventory(p, req), prog.engramOrPartCount()));
        }
        if ("any".equals(prog.factionSalvage())) {
            costs.add(new GunsmithLayout.Cost("Any Faction Salvage", FoundryEngine.countTotalSalvage(p), prog.salvageCount()));
        } else if ("siva".equals(prog.factionSalvage())) {
            Item cluster = ProgressionItems.item(ProgressionItems.DORMANT_SIVA_CLUSTER);
            Item part = ProgressionItems.item(ProgressionItems.SIVA_PARTICULATE);
            costs.add(new GunsmithLayout.Cost("Dormant SIVA Cluster", GunsmithRecipes.countInInventory(p, cluster), 1));
            costs.add(new GunsmithLayout.Cost("SIVA Particulate", GunsmithRecipes.countInInventory(p, part), prog.salvageCount()));
        } else if (!prog.factionSalvage().isEmpty()) {
            Item salv = FactionComponents.itemForFaction(prog.factionSalvage());
            costs.add(new GunsmithLayout.Cost(salv.getDescription().getString(),
                    GunsmithRecipes.countInInventory(p, salv), prog.salvageCount()));
        }
    }

    @Override public void renderBackground(GuiGraphics g, int x, int y, float t) {}

    @Override
    public void render(GuiGraphics g, int x, int y, float t) {
        boolean tenno = !vendorOnly && franchise == WARFRAME;
        boolean vend = vendorOnly;
        double localX = mx(x), localY = my(y);
        GunsmithLayout.State state = (tenno || vend) ? null : snapshot();
        g.fillGradient(0, 0, width, height, tenno ? 0xff151f1c : 0xff131e27, tenno ? 0xff0f1715 : 0xff0e171e);
        float factor = scale();
        g.pose().pushPose();
        g.pose().translate((width - 800 * factor) / 2, (height - 450 * factor) / 2, 0);
        g.pose().scale(factor, factor, 1);
        UiCanvas canvas = new GameCanvas(g, font, this::item);
        if (vend) {
            vendor.draw(g, font, minecraft.player, localX, localY);
        } else if (!tenno) {
            GunsmithLayout.draw(canvas, state);
            DestinyUiTextures.drawIconStylePill(g, font, 286, 39, 126, 20,
                    localX >= 286 && localX < 412 && localY >= 39 && localY < 59);
        } else if (onMods()) {
            mods.draw(g, font, minecraft.player);
        } else {
            foundry.draw(g, font, minecraft.player);
        }
        GunsmithNavigation.draw(canvas, franchise, activeTool(), vendorOnly, localX, localY);
        if (!tenno && !vend) {
            DestinyUiTextures.drawIconStylePill(g, font, 286, 39, 126, 20,
                    localX >= 286 && localX < 412 && localY >= 39 && localY < 59);
        }
        if (vend) {
            vendor.drawTooltips(g, font, minecraft.player, localX, localY);
        }
        g.pose().popPose();
        if (!tenno && !vend && state != null) hoverDestiny(g, state, localX, localY, x, y);
        else if (tenno && !onMods()) foundry.hover(g, localX, localY, x, y);
    }

    private void hoverDestiny(GuiGraphics g, GunsmithLayout.State state, double x, double y, int screenX, int screenY) {
        int row = GunsmithLayout.rowHit(x, y, scroll, state.rows().size());
        boolean model = activeTool() == FIRST_TOOL ? x >= 272 && x < 474 && y >= 137 && y < 339
                : x >= 297 && x < 452 && y >= 123 && y < 239;
        if (row < 0 && !model) return;
        ItemStack stack = item(row >= 0 ? state.rows().get(row).id() : state.item());
        if (stack.getItem() instanceof DestinyGunItem) GearHoverCard.drawItem(g, stack, screenX, screenY);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(x, y, button);
        double a = mx(x), b = my(y);
        if (vendorOnly) {
            return vendor.click(a, b, minecraft.player) || super.mouseClicked(x, y, button);
        }
        if (franchise == DESTINY && a >= 286 && a < 412 && b >= 39 && b < 59) {
            HudConfig.toggleIconArtStyle();
            status = "Icon Art switched to " + HudConfig.getIconArtStyleName() + ".";
            return true;
        }
        int group = franchiseAt(a, b, false);
        if (group >= 0) { navigate(group, tools[group]); return true; }
        int tool = toolAt(a, b);
        if (tool >= 0) { navigate(franchise, tool); return true; }
        if (franchise == WARFRAME) return onMods() ? mods.click(a, b, minecraft.player) : foundry.click(a, b, minecraft.player);

        var state = snapshot();
        int row = GunsmithLayout.rowHit(a, b, scroll, state.rows().size());
        if (row >= 0) { selected = row; chosen = -1; status = ""; return true; }

        if (activeTool() == SECOND_TOOL) {
            int slot = GunsmithLayout.socketHit(a, b);
            if (slot >= 0) { socket = slot; chosen = -1; status = "Selected Column: " + WeaponPerkRegistry.getSlotTitle(socket); return true; }
            int option = GunsmithLayout.optionHit(a, b, state.options().size());
            if (option >= 0) {
                chosen = state.options().get(option).id();
                if (state.item() >= 1000) {
                    PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                            ProgressionPayloads.ACTION_SELECT_PERK_ROW, state.item() - 1000, socket, option, ""));
                    status = "Equipped Row " + (option + 1) + " in " + WeaponPerkRegistry.getSlotTitle(socket) + ".";
                }
                return true;
            }
            if (state.item() >= 1000 && a >= 246 && a < 342 && b >= 391 && b < 416) {
                WeaponExamineScreen.openForPlayer(this, state.item() - 1000);
                return true;
            }
            if (state.item() >= 1000 && a >= 348 && a < 478 && b >= 391 && b < 416) {
                socket = Math.floorMod(socket + 1, 6);
                chosen = -1;
                status = "Targeted Column: " + WeaponPerkRegistry.getSlotTitle(socket) + ".";
                return true;
            }
            if (state.item() >= 1000 && a >= 484 && a < 642 && b >= 391 && b < 416 && cooldown == 0) {
                if (state.columnPinned()) {
                    status = "Unpin [" + WeaponPerkRegistry.getSlotTitle(socket) + "] with [F] before rerolling!";
                    return true;
                }
                PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                        ProgressionPayloads.ACTION_FOUNDRY_REFACTOR, state.item() - 1000, socket, 0, ""));
                status = "Rerolled Column [" + WeaponPerkRegistry.getSlotTitle(socket) + "]!";
                cooldown = 10;
                return true;
            }
        }

        boolean applyBox = activeTool() == FIRST_TOOL ? (a >= 526 && a < 772 && b >= 363 && b < 388)
                : (a >= 648 && a < 772 && b >= 391 && b < 416);
        if (applyBox) { applyDestiny(state); return true; }
        return super.mouseClicked(x, y, button);
    }

    private void applyDestiny(GunsmithLayout.State state) {
        if (!state.canApply() && !(activeTool() == SECOND_TOOL && state.item() >= 1000)) return;
        if (activeTool() == FIRST_TOOL) {
            if (state.item() >= 2000) {
                PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                        ProgressionPayloads.ACTION_FOUNDRY_ENGRAM_CRAFT, 0, state.item() - 2000, 0, ""));
                status = "Foundry Engram operation requested.";
            } else {
                ClientScreenHelper.sendCraftPacket(state.item());
                status = "Frame assembly requested.";
            }
        } else if (state.item() >= 1000) {
            sendPerkSwapPacket(state.item() - 1000, socket, chosen);
            status = "Toggled Pin on " + WeaponPerkRegistry.getSlotTitle(socket) + ".";
        }
        cooldown = 10;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        double a = mx(x), b = my(y);
        if (vendorOnly) return vendor.scroll(a, b, dy);
        if (franchise == WARFRAME) return onMods() ? mods.scroll(a, b, dy) : foundry.scroll(a, b, dy);
        if (a < 26 || a >= 224 || b < 115 || b >= 402 || dy == 0) return false;
        scroll = Mth.clamp(scroll + (dy > 0 ? -3 : 3), 0, Math.max(0, snapshot().rows().size() - 12));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (vendorOnly) {
            if (key == GLFW.GLFW_KEY_V) {
                HudConfig.toggleIconArtStyle();
                return true;
            }
            if (minecraft != null && minecraft.player != null && vendor.key(key, minecraft.player)) {
                return true;
            }
            return super.keyPressed(key, scan, modifiers);
        }

        if (key == GLFW.GLFW_KEY_TAB) {
            int nextGroup = franchise == DESTINY ? WARFRAME : DESTINY;
            navigate(nextGroup, tools[nextGroup]);
            return true;
        }
        if (key == GLFW.GLFW_KEY_V) {
            HudConfig.toggleIconArtStyle();
            status = "Icon Art switched to " + HudConfig.getIconArtStyleName() + ".";
            return true;
        }
        if (franchise == DESTINY && activeTool() == SECOND_TOOL && key == GLFW.GLFW_KEY_R) {
            socket = Math.floorMod(socket + 1, 6);
            chosen = -1;
            status = "Targeted Column: " + WeaponPerkRegistry.getSlotTitle(socket) + ".";
            return true;
        }
        if (key == GLFW.GLFW_KEY_LEFT_BRACKET || key == GLFW.GLFW_KEY_RIGHT_BRACKET
                || (franchise == WARFRAME && key == GLFW.GLFW_KEY_M)) {
            navigate(franchise, 1 - activeTool());
            return true;
        }
        boolean shift = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
        if (minecraft != null && minecraft.player != null && handleProgressionHotkeys(key, shift)) {
            return true;
        }
        boolean used = franchise == DESTINY ? destinyKey(key, shift)
                : onMods() ? mods.key(key, minecraft.player) : foundry.key(key, minecraft.player);
        return used || super.keyPressed(key, scan, modifiers);
    }

    private boolean handleProgressionHotkeys(int key, boolean shift) {
        Player p = minecraft.player;
        int invSlot = -1;
        if (franchise == DESTINY && activeTool() == SECOND_TOOL) {
            var st = snapshot();
            if (st.item() >= 1000) invSlot = st.item() - 1000;
        }
        if (invSlot < 0) invSlot = p.getInventory().selected;
        ItemStack target = p.getInventory().getItem(invSlot);
        if (target.isEmpty()) return false;

        if (key == GLFW.GLFW_KEY_F && franchise == DESTINY && activeTool() == SECOND_TOOL && invSlot >= 0) {
            sendPerkSwapPacket(invSlot, socket, chosen);
            status = "Toggled Pin on " + WeaponPerkRegistry.getSlotTitle(socket) + ".";
            return true;
        }
        if (key == GLFW.GLFW_KEY_L) {
            PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                    ProgressionPayloads.ACTION_TOGGLE_LOCK, invSlot, 0, 0, ""));
            status = "Toggled Item Lock.";
            return true;
        }
        if (key == GLFW.GLFW_KEY_P) {
            if (target.getItem() instanceof DestinyGunItem) {
                String stat = shift ? "STABILITY" : "RANGE";
                PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                        ProgressionPayloads.ACTION_DESTINY_POLARIZE, invSlot, 0, 0, stat));
                status = "Requested Destiny Polarization.";
            } else if (GearProgressionEngine.isProgressableArmor(target)) {
                PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                        ProgressionPayloads.ACTION_ARMOR_POLARIZE, invSlot, 0, 0, "cdr_node"));
                status = "Requested Armor Polarization.";
            } else {
                int polCode = shift ? 1 : 2;
                PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                        ProgressionPayloads.ACTION_WARFRAME_FORMA, invSlot, 0, polCode, ""));
                status = "Requested Warframe Forma Polarization.";
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_K) {
            String wid = WeaponTierClassifier.itemId(target);
            if ("khvostov_7g_02".equals(wid)) {
                PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                        ProgressionPayloads.ACTION_EVOLVE_KHVOSTOV, invSlot, 0, 0, ""));
                status = "Requested Khvostov 7G-0X Evolution.";
            } else if (shift || ProgressionComponents.isExoticAwakened(target)) {
                PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                        ProgressionPayloads.ACTION_INSTALL_CATALYST, invSlot, 0, 0, ""));
                status = "Requested Catalyst / Reactor Installation.";
            } else {
                PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                        ProgressionPayloads.ACTION_EXOTIC_AWAKEN, invSlot, 0, 0, ""));
                status = "Requested Exotic Signature Awakening.";
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_X && shift) {
            PacketDistributor.sendToServer(new ProgressionPayloads.ProgressionActionPayload(
                    ProgressionPayloads.ACTION_DISMANTLE_SLOT, invSlot, 0, 0, ""));
            status = "Requested Dismantle on slot " + (invSlot + 1) + ".";
            return true;
        }
        return false;
    }

    private boolean destinyKey(int key, boolean shift) {
        var state = snapshot();
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) { applyDestiny(state); return true; }
        if (activeTool() == SECOND_TOOL && (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT)) {
            socket = Math.floorMod(socket + (key == GLFW.GLFW_KEY_RIGHT ? 1 : -1), 6);
            chosen = -1; status = ""; return true;
        }
        if (key != GLFW.GLFW_KEY_UP && key != GLFW.GLFW_KEY_DOWN) return false;
        int step = key == GLFW.GLFW_KEY_DOWN ? 1 : -1;
        if (shift && activeTool() == SECOND_TOOL && !state.options().isEmpty()) {
            int i = 0;
            while (i < state.options().size() && state.options().get(i).id() != chosen) i++;
            chosen = state.options().get(Math.floorMod(i + step, state.options().size())).id();
        } else {
            selected = Mth.clamp(selected + step, 0, Math.max(0, state.rows().size() - 1));
            scroll = Mth.clamp(scroll, Math.max(0, selected - 11), selected);
            chosen = -1;
        }
        status = "";
        return true;
    }

    public static int findGunSlot(Player p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (p.getInventory().getItem(i).getItem() instanceof DestinyGunItem) return i;
        return -1;
    }

    public static void sendPerkSwapPacket(int inv, int slot, int perk) {
        PacketDistributor.sendToServer(new GunsmithPerkSwapPayload(inv, slot, perk));
    }
}
