package dev.aika.smsn;

//? if fabric {
import net.fabricmc.api.ModInitializer;

public final class SMSNFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        SMSN.init();
    }
}
//?}
