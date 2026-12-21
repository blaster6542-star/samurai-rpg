package server.samurai.client;
import server.samurai.*;
import net.minecraft.client.Minecraft;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
/** Stable entry points for the original crimson presentation. */
public final class SkillFx {
 public static final long[] received=new long[10],rendered=new long[10],auras=new long[3];
 public static void cue(SkillPresentation.Cue c){
  if(Minecraft.getInstance().level==null||BladeVfx.sprites==null||c.kind()<0||c.kind()>9||!Double.isFinite(c.origin().lengthSqr())||!Double.isFinite(c.direction().lengthSqr())||!Float.isFinite(c.length())||!Float.isFinite(c.angle()))return;
  received[c.kind()]++;CrimsonFx.cue(c);
 }
 public static void tick(ClientTickEvent e){if(e.phase!=net.minecraftforge.event.TickEvent.Phase.END)return;CrimsonFx.tick();}
}
