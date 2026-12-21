package server.samurai.client;


import server.samurai.*;

public final class BushidoVisuals {
 public static void setup(){
  if(OptionalModVersions.betterCombatModern())BetterCombatVisuals.register();
 }
}
