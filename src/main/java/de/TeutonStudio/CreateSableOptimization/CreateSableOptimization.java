package de.TeutonStudio.CreateSableOptimization;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(CreateSableOptimization.MOD_ID)
public final class CreateSableOptimization {
    public static final String MOD_ID = "cso";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateSableOptimization() {
        LOGGER.info("Create Sable Optimization loaded: cross-sublevel cogwheel bridging enabled");
    }
}
