package server.samurai.forge;
import net.minecraft.resources.ResourceLocation;
public interface CustomPacketPayload {
 record Type<T extends CustomPacketPayload>(ResourceLocation id, Class<T> javaClass) {}
 Type<? extends CustomPacketPayload> type();
}
