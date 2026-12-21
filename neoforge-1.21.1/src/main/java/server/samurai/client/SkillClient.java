package server.samurai.client;
import server.samurai.*;import java.util.*;
import net.minecraft.client.*;import net.minecraft.client.resources.model.ModelResourceLocation;import net.minecraft.world.entity.*;
import net.neoforged.api.distmarker.Dist;import net.neoforged.bus.api.SubscribeEvent;import net.neoforged.fml.common.EventBusSubscriber;import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;import net.neoforged.neoforge.client.event.ModelEvent;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;import dev.kosmx.playerAnim.api.TransformType;import dev.kosmx.playerAnim.core.util.Vec3f;
import net.spell_engine.client.animation.AnimatablePlayer;import net.spell_engine.internals.casting.SpellCast;
@EventBusSubscriber(modid=Samurai.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class SkillClient {
 public static final ModelResourceLocation SAYA=new ModelResourceLocation(Samurai.id("item/noto_saya"),"standalone");
 public static long packets,weaponRenders,sayaRenders;static Object world;
 @SubscribeEvent public static void setup(FMLClientSetupEvent e){e.enqueueWork(()->SkillPresentation.receiver=SkillClient::accept);}
 @SubscribeEvent public static void models(ModelEvent.RegisterAdditional e){e.register(SAYA);}
 public static void accept(SkillPresentation.Cue c){
  var mc=Minecraft.getInstance();if(mc.level==null)return;packets++;var actor=mc.level.getEntity(c.actor());
  if(c.kind()==0&&actor instanceof net.minecraft.client.player.AbstractClientPlayer p){
   var layer=PlayerAnimationAccess.getPlayerAnimLayer(p);if(layer.get3DTransform("skillActive",TransformType.POSITION,0,Vec3f.ZERO).getX()>.5f)((AnimatablePlayer)p).playSpellAnimation(SpellCast.Animation.RELEASE,null,1);
  }
  SkillFx.cue(c);
 }
}
