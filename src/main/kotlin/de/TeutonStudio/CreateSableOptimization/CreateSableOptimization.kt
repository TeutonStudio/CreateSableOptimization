package de.TeutonStudio.CreateSableOptimization

import com.mojang.logging.LogUtils
import net.neoforged.fml.common.Mod

@Mod(CreateSableOptimization.MOD_ID)
class CreateSableOptimization {
    companion object {
        const val MOD_ID = "cso"
        @JvmField val LOGGER = LogUtils.getLogger()
    }

    init { LOGGER.info("Create Sable Optimization loaded: cross-sublevel cogwheel bridging enabled") }
}
