package server.samurai.client;
import server.samurai.*;import java.util.*;
import net.minecraft.client.*;import net.minecraft.client.resources.model.ModelResourceLocation;import net.minecraft.world.entity.*;

import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;import dev.kosmx.playerAnim.api.TransformType;import dev.kosmx.playerAnim.core.util.Vec3f;
import net.spell_engine.client.animation.AnimatablePlayer;import net.spell_engine.internals.casting.SpellCast;
public final class SkillClient {
 public static final ModelResourceLocation SAYA=new ModelResourceLocation(Samurai.id("item/noto_saya"),"fabric_resource");
 public static long packets,weaponRenders,sayaRenders;static Object world;
 public static void setup(){SkillPresentation.receiver=SkillClient::accept;}
 
 public static void accept(SkillPresentation.Cue c){
  var mc=Minecraft.getInstance();if(mc.level==null)return;packets++;var actor=mc.level.getEntity(c.actor());
  if(c.kind()==0&&actor instanceof net.minecraft.client.player.AbstractClientPlayer p){
   var layer=PlayerAnimationAccess.getPlayerAnimLayer(p);if(layer.get3DTransform("skillActive",TransformType.POSITION,0,Vec3f.ZERO).getX()>.5f)((AnimatablePlayer)p).playSpellAnimation(SpellCast.Animation.RELEASE,null,1);
  }
  SkillFx.cue(c);
 }
}
