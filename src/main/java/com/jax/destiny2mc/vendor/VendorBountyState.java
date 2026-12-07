package com.jax.destiny2mc.vendor;

import com.jax.destiny2mc.ageless.materials.BenchAccess;
import com.jax.destiny2mc.binder.FactionEnemies;
import com.jax.destiny2mc.binder.progression.CareerProgress;
import com.jax.destiny2mc.progression.ElementalPrimerEngine;
import com.jax.destiny2mc.progression.PlayerWallet;
import com.jax.destiny2mc.progression.WeaponTierClassifier;
import com.jax.destiny2mc.weapon.ServerBallisticsEngine;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server-authoritative Vanguard Bounty & Quartermaster ledger with pure-Java client sync mirror.
 * Strictly requires proximity to a Vanguard Bounty Board block (or Creative Mode) for terminal actions.
 */
@EventBusSubscriber(modid = "destiny2mc")
public final class VendorBountyState {
    public static final int MAX_ACTIVE_BOUNTIES = 6;
    private static final String ROOT = "AgelessVendor80";
    private static final String KEY_REP = "VanguardRep";
    private static final String KEY_DAY = "BoardDay";
    private static final String KEY_SALT = "RefreshSalt";
    private static final String KEY_ACTIVE = "ActiveBounties";
    private static final String KEY_PROGRESS = "Progress";
    private static final String KEY_CLAIMED = "ClaimedIds";

    private static volatile int clientRep = 0;
    private static volatile long clientDay = 0L;
    private static volatile int clientSalt = 0;
    private static volatile Set<String> clientActive = Set.of();
    private static volatile Map<String, Integer> clientProgress = Map.of();
    private static volatile Set<String> clientClaimed = Set.of();

    private VendorBountyState() {}

    private static CompoundTag root(Player p) {
        CompoundTag pd = p.getPersistentData();
        if (!pd.contains(ROOT, Tag.TAG_COMPOUND)) {
            pd.put(ROOT, new CompoundTag());
        }
        return pd.getCompound(ROOT);
    }

    public static long currentDay(ServerPlayer sp) {
        return Math.max(0L, sp.serverLevel().getServer().overworld().getDayTime() / 24000L);
    }

    private static void ensureDayCurrent(ServerPlayer sp) {
        CompoundTag r = root(sp);
        long day = currentDay(sp);
        long prev = r.getLong(KEY_DAY);
        if (prev != day) {
            r.putLong(KEY_DAY, day);
            r.putInt(KEY_SALT, 0);
            ListTag claimed = r.getList(KEY_CLAIMED, Tag.TAG_STRING);
            ListTag keptWeekly = new ListTag();
            if (prev / 7L == day / 7L) {
                for (int i = 0; i < claimed.size(); i++) {
                    String cid = claimed.getString(i);
                    if (cid.startsWith("w_")) keptWeekly.add(StringTag.valueOf(cid));
                }
            }
            r.put(KEY_CLAIMED, keptWeekly);
        }
    }

    public static int vanguardRep(Player p) {
        if (p == null) return 0;
        if (p.level().isClientSide()) return clientRep;
        return Math.max(0, root(p).getInt(KEY_REP));
    }

    public static int vanguardRank(Player p) {
        return 1 + (vanguardRep(p) / 500);
    }

    public static List<VendorCatalog.BountySpec> currentBoard(Player p) {
        if (p == null) return VendorCatalog.activeBoard(0L, 0);
        if (p.level().isClientSide()) return VendorCatalog.activeBoard(clientDay, clientSalt);
        if (p instanceof ServerPlayer sp) {
            ensureDayCurrent(sp);
            CompoundTag r = root(sp);
            return VendorCatalog.activeBoard(r.getLong(KEY_DAY), r.getInt(KEY_SALT));
        }
        return VendorCatalog.activeBoard(0L, 0);
    }

    public static Set<String> activeIds(Player p) {
        if (p == null) return Set.of();
        if (p.level().isClientSide()) return clientActive;
        ListTag list = root(p).getList(KEY_ACTIVE, Tag.TAG_STRING);
        Set<String> out = new LinkedHashSet<>();
        for (int i = 0; i < list.size(); i++) out.add(list.getString(i));
        return out;
    }

    public static Set<String> claimedIds(Player p) {
        if (p == null) return Set.of();
        if (p.level().isClientSide()) return clientClaimed;
        ListTag list = root(p).getList(KEY_CLAIMED, Tag.TAG_STRING);
        Set<String> out = new LinkedHashSet<>();
        for (int i = 0; i < list.size(); i++) out.add(list.getString(i));
        return out;
    }

    public static int progress(Player p, String bountyId) {
        if (p == null || bountyId == null) return 0;
        if (p.level().isClientSide()) return clientProgress.getOrDefault(bountyId, 0);
        return Math.max(0, root(p).getCompound(KEY_PROGRESS).getInt(bountyId));
    }

    private static void saveSet(CompoundTag r, String key, Set<String> vals) {
        ListTag list = new ListTag();
        for (String v : vals) list.add(StringTag.valueOf(v));
        r.put(key, list);
    }

    public static void handleAction(ServerPlayer sp, VendorBountyPayloads.VendorActionPayload payload) {
        if (sp == null || sp.isSpectator()) return;
        if (!BenchAccess.permitsBountyBoard(sp) && !sp.isCreative()) {
            sp.displayClientMessage(Component.literal("Visit a Vanguard Bounty Board to access Bounties and Quartermaster Requisitions.")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        ensureDayCurrent(sp);
        switch (payload.action()) {
            case VendorBountyPayloads.ACT_ACCEPT_BOUNTY -> acceptBounty(sp, payload.bountyId());
            case VendorBountyPayloads.ACT_CLAIM_BOUNTY -> claimBounty(sp, payload.bountyId());
            case VendorBountyPayloads.ACT_ABANDON_BOUNTY -> abandonBounty(sp, payload.bountyId());
            case VendorBountyPayloads.ACT_BUY_OFFER -> buyOffer(sp, payload.offerId());
            case VendorBountyPayloads.ACT_REFRESH_DAILY -> refreshBoard(sp);
            default -> {}
        }
    }

    private static void acceptBounty(ServerPlayer sp, String bountyId) {
        VendorCatalog.BountySpec spec = VendorCatalog.byId(bountyId);
        if (spec == null) return;
        boolean onBoard = currentBoard(sp).stream().anyMatch(b -> b.id().equals(bountyId));
        if (!onBoard) return;
        Set<String> active = new LinkedHashSet<>(activeIds(sp));
        Set<String> claimed = claimedIds(sp);
        if (active.contains(bountyId) || claimed.contains(bountyId)) return;
        if (active.size() >= MAX_ACTIVE_BOUNTIES) {
            sp.displayClientMessage(Component.literal("Bounty log full (max " + MAX_ACTIVE_BOUNTIES + " active bounties).").withStyle(ChatFormatting.RED), true);
            return;
        }
        int fee = spec.weekly() ? 250 : 100;
        if (!sp.isCreative() && !PlayerWallet.spend(sp, fee, 0, 0, 0)) {
            sp.displayClientMessage(Component.literal("Accepting bounty requires " + fee + " Glimmer.").withStyle(ChatFormatting.RED), true);
            return;
        }
        CompoundTag r = root(sp);
        active.add(bountyId);
        saveSet(r, KEY_ACTIVE, active);
        if (!r.contains(KEY_PROGRESS, Tag.TAG_COMPOUND)) r.put(KEY_PROGRESS, new CompoundTag());
        r.getCompound(KEY_PROGRESS).putInt(bountyId, 0);
        sync(sp);
        ServerBallisticsEngine.playSound(sp.level(), sp.getX(), sp.getY(), sp.getZ(), "ui.button.click", 0.7f, 1.3f);
        sp.displayClientMessage(Component.literal("Accepted Bounty: " + spec.title()).withStyle(ChatFormatting.AQUA), true);
    }

    private static void abandonBounty(ServerPlayer sp, String bountyId) {
        CompoundTag r = root(sp);
        Set<String> active = new LinkedHashSet<>(activeIds(sp));
        if (active.remove(bountyId)) {
            saveSet(r, KEY_ACTIVE, active);
            r.getCompound(KEY_PROGRESS).remove(bountyId);
            sync(sp);
        }
    }

    private static void claimBounty(ServerPlayer sp, String bountyId) {
        VendorCatalog.BountySpec spec = VendorCatalog.byId(bountyId);
        if (spec == null) return;
        Set<String> active = new LinkedHashSet<>(activeIds(sp));
        if (!active.contains(bountyId)) return;
        int prog = progress(sp, bountyId);
        if (prog < spec.goal() && !sp.isCreative()) {
            sp.displayClientMessage(Component.literal("Bounty incomplete (" + prog + "/" + spec.goal() + ")."), true);
            return;
        }

        CompoundTag r = root(sp);
        active.remove(bountyId);
        saveSet(r, KEY_ACTIVE, active);
        r.getCompound(KEY_PROGRESS).remove(bountyId);
        Set<String> claimed = new LinkedHashSet<>(claimedIds(sp));
        claimed.add(bountyId);
        saveSet(r, KEY_CLAIMED, claimed);

        r.putInt(KEY_REP, r.getInt(KEY_REP) + spec.vanguardRepReward());
        PlayerWallet.addGlimmer(sp, spec.glimmerReward());
        if (spec.modCompReward() > 0) PlayerWallet.addModComponents(sp, spec.modCompReward());
        if (spec.shardReward() > 0) PlayerWallet.addLegendaryShards(sp, spec.shardReward());
        CareerProgress.grantXp(sp, spec.careerXpReward());

        ItemStack bonus = VendorCatalog.bonusStack(spec);
        if (!bonus.isEmpty()) {
            if (!sp.getInventory().add(bonus)) sp.drop(bonus, false);
            sp.getInventory().setChanged();
            sp.containerMenu.broadcastChanges();
        }
        sync(sp);
        ServerBallisticsEngine.playSound(sp.level(), sp.getX(), sp.getY(), sp.getZ(), "ui.toast.challenge_complete", 0.9f, 1.3f);
        sp.displayClientMessage(Component.literal("Bounty Completed: +" + spec.careerXpReward() + " Paracausal XP, +"
                + spec.glimmerReward() + "G!").withStyle(ChatFormatting.GOLD), true);
    }

    private static void refreshBoard(ServerPlayer sp) {
        if (!sp.isCreative() && !PlayerWallet.spend(sp, 250, 0, 0, 0)) {
            sp.displayClientMessage(Component.literal("Refreshing Tactical Bounties costs 250 Glimmer.").withStyle(ChatFormatting.RED), true);
            return;
        }
        CompoundTag r = root(sp);
        r.putInt(KEY_SALT, r.getInt(KEY_SALT) + 1);
        sync(sp);
        ServerBallisticsEngine.playSound(sp.level(), sp.getX(), sp.getY(), sp.getZ(), "block.enchantment_table.use", 0.8f, 1.4f);
        sp.displayClientMessage(Component.literal("Rotated Tactical Bounties!").withStyle(ChatFormatting.AQUA), true);
    }

    private static void buyOffer(ServerPlayer sp, int offerId) {
        if (!BenchAccess.permitsBountyBoard(sp) && !sp.isCreative()) {
            sp.displayClientMessage(Component.literal("Visit a Vanguard Bounty Board to purchase Quartermaster supplies.")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        if (offerId < 0 || offerId >= VendorCatalog.SHOP_OFFERS.size()) return;
        VendorCatalog.ShopOffer offer = VendorCatalog.SHOP_OFFERS.get(offerId);
        if (!sp.isCreative() && vanguardRank(sp) < offer.requiredVanguardRank()) {
            sp.displayClientMessage(Component.literal("Requires Vanguard Rank " + offer.requiredVanguardRank() + " (Complete Bounties to rank up!).")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!sp.isCreative() && !PlayerWallet.spend(sp, offer.glimmerCost(), offer.modCompCost(), offer.shardCost(), offer.coreCost())) {
            sp.displayClientMessage(Component.literal("Insufficient Wallet Currency for " + offer.title() + ".").withStyle(ChatFormatting.RED), true);
            return;
        }

        if (offer.id() == 5) {
            PlayerWallet.addEnhancementCores(sp, 1);
        } else {
            Item item = BuiltInRegistries.ITEM.get(offer.resultItem());
            ItemStack out = new ItemStack(item, offer.resultCount());
            if (!sp.getInventory().add(out)) sp.drop(out, false);
            if (offer.extraItem() != null && offer.extraCount() > 0) {
                Item extra = BuiltInRegistries.ITEM.get(offer.extraItem());
                ItemStack extraStack = new ItemStack(extra, offer.extraCount());
                if (!sp.getInventory().add(extraStack)) sp.drop(extraStack, false);
            }
            sp.getInventory().setChanged();
            sp.containerMenu.broadcastChanges();
        }
        ServerBallisticsEngine.playSound(sp.level(), sp.getX(), sp.getY(), sp.getZ(), "entity.experience_orb.pickup", 0.85f, 1.35f);
        sp.displayClientMessage(Component.literal("Purchased: " + offer.title()).withStyle(ChatFormatting.GREEN), true);
    }

    /** Live combat hook called from GearProgressionEngine.awardCombatXp and AbilityCombat! */
    public static void recordCombatEvent(ServerPlayer sp, ItemStack weapon, LivingEntity victim,
                                         boolean precision, boolean killed, boolean abilityDirectHit) {
        if (sp == null || victim == null || sp.isSpectator()) return;
        Set<String> active = activeIds(sp);
        if (active.isEmpty()) return;

        ensureDayCurrent(sp);
        CompoundTag r = root(sp);
        if (!r.contains(KEY_PROGRESS, Tag.TAG_COMPOUND)) r.put(KEY_PROGRESS, new CompoundTag());
        CompoundTag progTag = r.getCompound(KEY_PROGRESS);

        boolean faction = FactionEnemies.isEnemy(victim);
        boolean boss = faction && FactionEnemies.isBoss(victim);
        boolean elite = faction && !boss && victim.getMaxHealth() >= 45.0f;
        String mobFaction = resolveVictimFaction(victim);
        String arch = weapon != null && !weapon.isEmpty() ? WeaponTierClassifier.archetypeKey(weapon) : "";
        long now = sp.level().getGameTime();
        boolean elementalPrimed = victim.getPersistentData().getLong("aa_binder_last_tick") + 160L >= now
                || ElementalPrimerEngine.countActiveStatuses(victim, now) > 0;

        boolean changed = false;
        for (String id : active) {
            VendorCatalog.BountySpec spec = VendorCatalog.byId(id);
            if (spec == null) continue;
            int cur = progTag.getInt(id);
            if (cur >= spec.goal()) continue;

            int delta = 0;
            switch (spec.kind()) {
                case FACTION_SLAYER -> {
                    if (killed && matchesFactionFilter(spec.targetFilter(), mobFaction)) delta = 1;
                }
                case PRECISION_KILLS -> {
                    if (killed && precision) delta = 1;
                }
                case FOUNDRY_ARCHETYPE -> {
                    if (killed && matchesArchetypeFilter(spec.targetFilter(), arch)) delta = 1;
                }
                case ELEMENTAL_ABILITY -> {
                    if (abilityDirectHit || (killed && elementalPrimed)) delta = 1;
                }
                case BOSS_HUNT -> {
                    if (killed && boss) delta = 1;
                }
                case ELITE_HUNT -> {
                    if (killed && (elite || boss)) delta = 1;
                }
            }
            if (delta > 0) {
                int next = Math.min(spec.goal(), cur + delta);
                progTag.putInt(id, next);
                changed = true;
                if (next == spec.goal()) {
                    ServerBallisticsEngine.playSound(sp.level(), sp.getX(), sp.getY(), sp.getZ(),
                            "entity.player.levelup", 0.75f, 1.55f);
                    sp.displayClientMessage(Component.literal("Bounty Ready to Claim: [" + spec.title() + "]!")
                            .withStyle(ChatFormatting.GOLD), true);
                }
            }
        }
        if (changed) sync(sp);
    }

    private static String resolveVictimFaction(LivingEntity victim) {
        for (var part : com.jax.destiny2mc.ageless.materials.FactionComponents.ALL) {
            if (victim.getType().is(part.source())) return part.faction();
        }
        return "";
    }

    private static boolean matchesFactionFilter(String filter, String mobFaction) {
        if ("darkness".equals(filter)) {
            return "taken".equals(mobFaction) || "scorn".equals(mobFaction)
                    || "dread".equals(mobFaction) || "corpus".equals(mobFaction);
        }
        return filter.equals(mobFaction);
    }

    private static boolean matchesArchetypeFilter(String filter, String arch) {
        return switch (filter) {
            case "rifle" -> "auto".equals(arch) || "pulse".equals(arch) || "scout".equals(arch);
            case "cqc" -> "hc".equals(arch) || "smg".equals(arch) || "sidearm".equals(arch);
            case "special" -> "fusion".equals(arch) || "shotgun".equals(arch) || "sniper".equals(arch)
                    || "glaive".equals(arch) || "trace".equals(arch) || "linear".equals(arch);
            case "melee_bow" -> "bow".equals(arch) || "sword".equals(arch) || "polearm".equals(arch) || "gunblade".equals(arch);
            default -> !arch.isEmpty();
        };
    }

    public static void sync(ServerPlayer sp) {
        if (sp == null || sp instanceof FakePlayer) return;
        ensureDayCurrent(sp);
        CompoundTag r = root(sp);
        Set<String> active = activeIds(sp);
        Set<String> claimed = claimedIds(sp);
        Map<String, Integer> prog = new LinkedHashMap<>();
        CompoundTag pt = r.getCompound(KEY_PROGRESS);
        for (String id : active) {
            prog.put(id, pt.getInt(id));
        }
        PacketDistributor.sendToPlayer(sp, new VendorBountyPayloads.VendorSyncPayload(
                r.getInt(KEY_REP),
                r.getLong(KEY_DAY),
                r.getInt(KEY_SALT),
                List.copyOf(active),
                prog,
                List.copyOf(claimed)
        ));
    }

    public static void applyClientSync(int rep, long day, int salt,
                                       List<String> active, Map<String, Integer> prog, List<String> claimed) {
        clientRep = rep;
        clientDay = day;
        clientSalt = salt;
        clientActive = active != null ? Set.copyOf(active) : Set.of();
        clientProgress = prog != null ? Map.copyOf(prog) : Map.of();
        clientClaimed = claimed != null ? Set.copyOf(claimed) : Set.of();
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        if (old.contains(ROOT, Tag.TAG_COMPOUND)) {
            event.getEntity().getPersistentData().put(ROOT, old.getCompound(ROOT).copy());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) sync(sp);
    }
}
