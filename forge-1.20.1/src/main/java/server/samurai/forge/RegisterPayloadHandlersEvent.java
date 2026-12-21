package server.samurai.forge;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
/** One versioned, server-to-client-only channel; handlers enqueue on the game thread. */
public final class RegisterPayloadHandlersEvent extends Event implements IModBusEvent {
 static final String PROTOCOL="samurai-forge-1";
 public static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(new ResourceLocation("samurai_rpg","sync"),()->PROTOCOL,PROTOCOL::equals,PROTOCOL::equals);
 private int nextId;
 public RegisterPayloadHandlersEvent registrar(String version) { return this; }
 public <T extends CustomPacketPayload> void playToClient(CustomPacketPayload.Type<T> type, StreamCodec<FriendlyByteBuf,T> codec, BiConsumer<T,NetworkEvent.Context> handler) {
  CHANNEL.registerMessage(nextId++,type.javaClass(),(p,b)->codec.encoder().accept(b,p),codec.decoder(),(p,ctx)->{
   var c=ctx.get();handler.accept(p,c);c.setPacketHandled(true);
  },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
 }
}
