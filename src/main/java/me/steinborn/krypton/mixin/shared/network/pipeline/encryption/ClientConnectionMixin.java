package me.steinborn.krypton.mixin.shared.network.pipeline.encryption;

import com.velocitypowered.natives.encryption.VelocityCipher;
import com.velocitypowered.natives.util.Natives;
import io.netty.channel.Channel;
import io.netty.channel.ChannelPipeline;
import me.steinborn.krypton.mod.shared.misc.KryptonPipelineEvent;
import me.steinborn.krypton.mod.shared.network.ClientConnectionEncryptionExtension;
import me.steinborn.krypton.mod.shared.network.pipeline.MinecraftCipherDecoder;
import me.steinborn.krypton.mod.shared.network.pipeline.MinecraftCipherEncoder;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.encryption.PacketDecryptor;
import net.minecraft.network.encryption.PacketEncryptor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import javax.crypto.SecretKey;
import java.security.GeneralSecurityException;

@Mixin(ClientConnection.class)
public class ClientConnectionMixin implements ClientConnectionEncryptionExtension {
    @Shadow private boolean encrypted;
    @Shadow private Channel channel;

    @Unique private boolean kryptonEncryptionEnabled;

    @Override
    public void setupEncryption(SecretKey key) throws GeneralSecurityException {
        if (this.kryptonEncryptionEnabled) {
            return;
        }

        ChannelPipeline pipeline = this.channel.pipeline();
        if (pipeline.get("decrypt") instanceof PacketDecryptor) {
            pipeline.remove("decrypt");
        }
        if (pipeline.get("encrypt") instanceof PacketEncryptor) {
            pipeline.remove("encrypt");
        }

        // Mods such as e4mc can return a null secret key to disable encryption.
        if (key == null) {
            return;
        }

        VelocityCipher decryption = Natives.cipher.get().forDecryption(key);
        VelocityCipher encryption = Natives.cipher.get().forEncryption(key);

        pipeline.addBefore("splitter", "decrypt", new MinecraftCipherDecoder(decryption));
        pipeline.addBefore("prepender", "encrypt", new MinecraftCipherEncoder(encryption));
        this.encrypted = true;
        this.kryptonEncryptionEnabled = true;
        pipeline.fireUserEventTriggered(KryptonPipelineEvent.ENCRYPTION_ENABLED);
    }
}
