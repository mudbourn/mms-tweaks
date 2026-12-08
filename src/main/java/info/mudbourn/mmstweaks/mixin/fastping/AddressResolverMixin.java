package info.mudbourn.mmstweaks.mixin.fastping;

import com.google.common.net.InetAddresses;
import java.net.InetAddress;
import java.net.UnknownHostException;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerAddressResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ServerAddressResolver.class)
public interface AddressResolverMixin {

    @ModifyVariable(
        method = "lambda$static$0",
        at = @At(
            value = "INVOKE_ASSIGN",
            target = "Ljava/net/InetAddress;getByName(Ljava/lang/String;)Ljava/net/InetAddress;",
            shift = At.Shift.AFTER
        ),
        remap = false
    )
    private static InetAddress mmsTweaks$keepLiteralIp(
        InetAddress resolved,
        ServerAddress address
    )
        throws UnknownHostException {
        if (InetAddresses.isInetAddress(address.getHost())) {
            return InetAddress.getByAddress(
                resolved.getHostAddress(),
                resolved.getAddress()
            );
        }
        return resolved;
    }
}
