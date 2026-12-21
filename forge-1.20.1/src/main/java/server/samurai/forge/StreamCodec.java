package server.samurai.forge;
import java.util.function.BiConsumer;
import java.util.function.Function;
public record StreamCodec<B,T>(BiConsumer<B,T> encoder, Function<B,T> decoder) {
 public static <B,T> StreamCodec<B,T> of(BiConsumer<B,T> encoder, Function<B,T> decoder) { return new StreamCodec<>(encoder,decoder); }
}
