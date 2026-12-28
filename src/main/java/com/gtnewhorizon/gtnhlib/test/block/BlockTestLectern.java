package com.gtnewhorizon.gtnhlib.test.block;

import cpw.mods.fml.common.registry.GameRegistry;

public class BlockTestLectern extends BlockTestAo {

    public BlockTestLectern() {
        super();
        setHardness(2f);
    }

    public static void register() {
        final var testBlock = new BlockTestLectern();
        testBlock.setBlockName("model_test_lectern");
        GameRegistry.registerBlock(testBlock, "model_test_lectern");
    }
}
