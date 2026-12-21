package server.samurai.client;
import net.bettercombat.api.fx.TrailAppearanceOverride;
import server.samurai.BushidoAttacks;

/** Reached only after the optional mod is confirmed present. */
final class BetterCombatVisuals {
 static void register(){TrailAppearanceOverride.register(BushidoAttacks::tint);}
}
