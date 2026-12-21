package server.samurai;
import net.minecraftforge.common.ForgeConfigSpec;
public final class Settings {
 public static final ForgeConfigSpec SPEC;
 public static final ForgeConfigSpec.DoubleValue PARRY_ANGLE,DASH_DISTANCE,THRUST_REACH,MOON_REACH,MOON_ANGLE,NOTO_MULTIPLIER,HEAL_FRACTION,BUSHIDO_SPEED,BUSHIDO_CRIT;
 static{var b=new ForgeConfigSpec.Builder();b.comment("Server-authoritative Samurai prototype. Spell damage/cooldowns/buff duration are also data-driven: data/samurai_rpg/spell/*.json.");
  PARRY_ANGLE=b.defineInRange("parry_angle_degrees",120.0,1,180);
  DASH_DISTANCE=b.defineInRange("issen_distance",5.0,0,12);THRUST_REACH=b.defineInRange("tenko_reach_multiplier",3,.1,6);MOON_REACH=b.defineInRange("full_moon_reach_multiplier",1.5,.1,6);MOON_ANGLE=b.defineInRange("full_moon_angle_degrees",130.0,1,180);
  NOTO_MULTIPLIER=b.defineInRange("noto_damage_multiplier",1.5,1,10);HEAL_FRACTION=b.defineInRange("shinto_heal_max_health_fraction",.06,0,1);BUSHIDO_SPEED=b.defineInRange("bushido_speed_multiplier_bonus",.07,0,2);BUSHIDO_CRIT=b.defineInRange("bushido_critical_percentage_points_fraction",.07,0,1);SPEC=b.build();
 }
}
