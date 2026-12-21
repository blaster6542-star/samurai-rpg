package server.samurai;
/** Isolated optional Combat Roll linkage. */
public final class TreeRoll {
 public static void register(){net.combatroll.api.event.ServerSideRollEvents.PLAYER_START_ROLLING.register((p,d)->TreeCombat.roll(p));}
}
