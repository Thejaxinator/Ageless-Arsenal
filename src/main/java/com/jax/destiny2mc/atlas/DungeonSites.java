package com.jax.destiny2mc.atlas;
import java.util.*;
/** Permanent places in the Overworld: 4 mechanic dungeons, 9 boss-guarded strongholds, and 9 faction landmarks. */
public final class DungeonSites {
 public record Site(String id,String name,String boss,String origin,String habitat,int color){}
 public static final List<Site> ALL=List.of(
  new Site("petition_court","Court of Petitions","vorgeth","The Shattered Throne","Dark forests and old-growth taigas",0xffb8a8dd),
  new Site("heresy_pit","Cradle of Embers","zulmak","Pit of Heresy","Hive Crags",0xffd08a66),
  new Site("avarice_vault","Rusted Vault","phryzhia","Grasp of Avarice","Fallen Timberland and Hive Crags",0xffd0ad68),
  new Site("siren_spire","Siren's Watch","akelous","Spire of the Watcher","Radiolarian Expanse",0xff8acbc9));
 public static Site site(String id){return ALL.stream().filter(s->s.id.equals(id)).findFirst().orElse(null);}
 public static Site boss(String id){return ALL.stream().filter(s->s.boss.equals(id)).findFirst().orElse(null);}
 public static final List<String> RUINS=List.of(
  "fallen_walker_yard",
  "fallen_ketch_bastion",
  "hive_darkblade_pit",
  "hive_scarlet_spire",
  "vex_modular_arena",
  "vex_primordial_roost",
  "cabal_land_tank",
  "cabal_arms_depot",
  "scorn_fanatic_lair",
  "fallen_outpost",
  "hive_citadel",
  "vex_citadel_conflux",
  "cabal_firebase",
  "cosmodrome_remnant",
  "vex_conduit",
  "warmind_relay",
  "exodus_bulkhead",
  "creation_annex"
 );
 public static boolean locatable(String id){return site(id)!=null||RUINS.contains(id);}
}
