# Deprecated classes

Old mods still use these classes, so they still work. Do not use them in new code: they will be removed one day.

| Do not use                                                   | Use instead                                                              |
|--------------------------------------------------------------|--------------------------------------------------------------------------|
| `com.gtnewhorizon.gtnhlib.mixin.*` (`IMixins`, `MixinBuilder`…) | `com.gtnewhorizon.gtnhmixins.builders.*`, which comes with UniMixins      |
| `com.gtnewhorizon.gtnhlib.blockstate.*`                      | `com.gtnewhorizon.gtnhlib.api.blockstate.*` ([guide](models-and-block-states.md)) |
| `ModelRegistry.registerModid`                                | `BlockModels.registerModid`                                              |
| `BlockColor.registerBlockColors`                             | `BlockModels.registerBlockColors`                                        |
| `ModelISBRH.JSON_ISBRH_ID`                                   | `BlockModels.getModelRenderType()`                                       |
| `CapturingTessellator`                                       | `DirectTessellator` ([guide](rendering.md#store-a-shape-in-a-vbo))       |
| `IModelCustomExt`                                            | `WavefrontVBOBuilder` ([guide](rendering.md#load-an-obj-model))          |
| `LoreHandler.registerLoreHolder`                             | Nothing. `@LoreHolder` now works on its own.                             |
