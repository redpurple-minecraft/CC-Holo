# Legacy Forge (1.20.1) → NeoForge 26.1.x Upgrade Playbook

A reusable, mod-agnostic checklist and API reference for upgrading Minecraft mods from **Legacy Forge (1.20.1 / Forge 47)** to **NeoForge 26.1.x**.

---

## Phase 1 — Build, Toolchain & Metadata

| Area | 1.20.1 (Forge) | 26.1.x (NeoForge) |
| --- | --- | --- |
| Java | Java 17 | Java 25 |
| Gradle plugin | `net.neoforged.moddev.legacyforge` / ForgeGradle (`legacyForge {}`) | `net.neoforged.moddev` (`neoForge {}`) |
| Mappings / reobf | Parchment / SRG + `reobfJar` | Official Mojang names at runtime; publish standard `jar` task |
| Dependency scopes | `modCompileOnly`, `modRuntimeOnly`, `modImplementation` | Standard `compileOnly`, `runtimeOnly`, `implementation` |
| Datagen run config | `data()` | `clientData()` / `serverData()` |
| Mod metadata file | `META-INF/mods.toml` | `META-INF/neoforge.mods.toml` |
| Dependency fields | `modId = "forge"`, `mandatory = true` | `modId = "neoforge"`, `type = "required"` |
| Access transformers | SRG names (`m_109141_`) | Official Mojang names |

- [ ] **Java & Gradle**: Bump to **Java 25** and a compatible Gradle wrapper (9.x).
- [ ] **Gradle Plugin**: Switch to `net.neoforged.moddev` (`neoForge {}`), remove Parchment/reobf config, switch `mod*` dependency scopes to standard Gradle scopes, publish `jar` instead of `reobfJar`, and update datagen runs to `clientData()` / `serverData()`.
- [ ] **Kotlin 2.2+ Gotcha (`jvmDefault`)**: Set `compilerOptions { jvmDefault.set(JvmDefaultMode.NO_COMPATIBILITY) }`.
  - Kotlin 2.2+ defaults to `enable`, which emits `ACC_BRIDGE` forwarding stubs on implementing classes for interface default methods. Reflection scanners that skip `Method.isBridge()` (such as annotation-driven method scanners) will silently miss those interface methods unless `NO_COMPATIBILITY` is enabled.
- [ ] **Mod Metadata**: Rename `META-INF/mods.toml` → `META-INF/neoforge.mods.toml`, change `modId = "forge"` → `modId = "neoforge"`, and `mandatory = true` → `type = "required"`.
- [ ] **Access Transformers**: Rewrite `META-INF/accesstransformer.cfg` to use official Mojang names and prune entries for APIs that became public or were replaced (e.g., `Camera.getFov()`).

---

## Phase 2 — Packages, Identifiers, Event Bus & Dist Safety

- [ ] **Package Renames**:
  - `net.minecraftforge.api.distmarker.*` → `net.neoforged.api.distmarker.*`
  - `net.minecraftforge.eventbus.api.*` → `net.neoforged.bus.api.*`
  - `net.minecraftforge.fml.*` → `net.neoforged.fml.*`
  - `net.minecraftforge.*` → `net.neoforged.neoforge.*`
  - `MinecraftForge.EVENT_BUS` → `NeoForge.EVENT_BUS`
  - `net.minecraft.Util` → `net.minecraft.util.Util`
- [ ] **`ResourceLocation` → `Identifier`**:
  - `net.minecraft.resources.ResourceLocation` → `net.minecraft.resources.Identifier` (`fromNamespaceAndPath`, `withDefaultNamespace`, `tryParse`).
  - `ResourceKey.location()` → `ResourceKey.identifier()`.
  - `FriendlyByteBuf.readResourceLocation()` / `writeResourceLocation()` → `readIdentifier()` / `writeIdentifier()`.
- [ ] **Event Bus Subscribers**:
  - `@Mod.EventBusSubscriber` → top-level `@net.neoforged.fml.common.EventBusSubscriber`.
  - NeoForge automatically routes `IModBusEvent` methods to the mod bus and gameplay events to `NeoForge.EVENT_BUS` — avoid registering the same listener both manually and via `@EventBusSubscriber`.
- [ ] **Side Checks**:
  - `DistExecutor` is removed → use `FMLEnvironment.getDist() == Dist.CLIENT` or `@Mod(value = MOD_ID, dist = [Dist.CLIENT])`.
  - **Pitfall**: Never put `@OnlyIn(Dist.DEDICATED_SERVER)` on logical-server code — NeoForge strips those methods on client builds and breaks singleplayer / integrated servers with `NoSuchMethodError`.

---

## Phase 3 — Registries, Blocks, Items, Block Entities & Capabilities

- [ ] **Registry Lookups**: Replace `ForgeRegistries.*` with `BuiltInRegistries.*` (`.getKey()`, `.getValue()`) and `Registries.*` (`ResourceKey<Registry<T>>`).
- [ ] **Mandatory Block/Item Property IDs** (1.21.2+):
  - `BlockBehaviour.Properties` and `Item.Properties` require `.setId(ResourceKey)` before constructing a `Block` or `Item`.
  - Use `DeferredRegister.createBlocks(modId)` + `registerBlock("name", ::MyBlock)` (where `MyBlock` takes `BlockBehaviour.Properties` so NeoForge injects the ID automatically).
  - Use `DeferredRegister.createItems(modId)` + `registerItem("name") { props -> ... }`.
  - On custom `BlockItem` subclasses, call `props.useBlockDescriptionPrefix()` so the translation key remains `block.<modid>.<name>` rather than `item.<modid>.<name>`.
- [ ] **`BlockEntityType`**: Replace `BlockEntityType.Builder.of(::MyBE, block).build(null)` with `BlockEntityType(::MyBE, block)`.
- [ ] **Creative Tabs**: `BuildCreativeModeTabContentsEvent` uses `event.tabKey.identifier()`.
- [ ] **Capabilities**: Remove `AttachCapabilitiesEvent`, `Capability<T>`, `CapabilityManager`, `CapabilityToken`, and `LazyOptional<T>`:
  - Register via `RegisterCapabilitiesEvent` on the mod bus:
    ```kotlin
    event.registerBlockEntity(
      MyCapability.TYPE,
      MyBlockEntities.EXAMPLE.get()
    ) { blockEntity, side -> blockEntity.getCapabilityImpl(side) }
    ```
  - Query via `level.getCapability(cap, pos, state, blockEntity, side)` (returns nullable instance directly).

---

## Phase 4 — Networking

- [ ] **Payloads**: Replace `SimpleChannel`, `NetworkRegistry`, `NetworkEvent.Context`, and `PacketDistributor.PLAYER.with { ... }` with `CustomPacketPayload`:
  - Define `TYPE = CustomPacketPayload.Type<T>(Identifier.fromNamespaceAndPath(modId, "my_packet"))`
  - Define `STREAM_CODEC: StreamCodec<ByteBuf | FriendlyByteBuf | RegistryFriendlyByteBuf, T>` (`StreamCodec.composite`, `StreamCodec.of`, or `StreamCodec.ofMember`)
  - Implement `override fun type() = TYPE`
- [ ] **Registration**: Listen to `RegisterPayloadHandlersEvent` on the mod bus:
  ```kotlin
  val registrar = event.registrar("1")
  registrar.playToClient(MyS2CPacket.TYPE, MyS2CPacket.STREAM_CODEC, MyS2CPacket::handle)
  registrar.playToServer(MyC2SPacket.TYPE, MyC2SPacket.STREAM_CODEC, MyC2SPacket::handle)
  ```
- [ ] **Handlers & Sending**:
  - Handler signature: `fun handle(msg: T, ctx: IPayloadContext)` with `ctx.enqueueWork { ... }` and `ctx.player()`.
  - Client → Server: `ClientPacketDistributor.sendToServer(payload)` (`net.neoforged.neoforge.client.network.ClientPacketDistributor`).
  - Server → Client: `PacketDistributor.sendToPlayer(serverPlayer, payload)` (`net.neoforged.neoforge.network.PacketDistributor`).
- [ ] **Decode Thread Safety**: `StreamCodec.decode` runs on the **Netty I/O thread**. Never touch `Font` (`font.width`/`font.split`), `TextureManager`, or any `RenderSystem`-backed API inside `decode` — defer client layout/GPU work to `ctx.enqueueWork` or lazy render-thread initialization.

---

## Phase 5 — Data Components, NBT & Text Components

- [ ] **ItemStack Data Components**:
  - `ItemStack.tag` is removed → use `DataComponentPatch`, `stack.applyComponents(patch)`, and `stack.components`.
  - `ItemParser.parseForItem(...)` → `ItemParser(registryAccess).parse(reader)` returning `ItemInput(Holder<Item>, DataComponentPatch)`.
  - Serialize/deserialize patches via `DataComponentPatch.CODEC` (`NbtOps.INSTANCE` or `registryAccess.createSerializationContext(NbtOps.INSTANCE)`) or `DataComponentPatch.STREAM_CODEC`.
- [ ] **NBT Renames**:
  - `CompoundTag.getAllKeys()` → `keySet()`
  - `NumericTag.getAsNumber()` → `box()` / `asNumber()`
  - `StringTag.getAsString()` → `value()` / `asString()`
  - `FriendlyByteBuf.readNbt()` / `writeNbt(tag)` natively handle nullable `CompoundTag?`.
- [ ] **Text `Component` Serialization**:
  - `Component.Serializer.fromJson` / `toJson` / `toStableJson` → `ComponentSerialization.CODEC` with `JsonOps.INSTANCE` + Gson (`JsonParser.parseString` / `Gson().toJson`).
  - `FriendlyByteBuf.readComponent` / `writeComponent` → `ComponentSerialization.TRUSTED_STREAM_CODEC` (`RegistryFriendlyByteBuf`) or `ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC` (`ByteBuf`).

---

## Phase 6 — Events, Screens, Input, Window & Camera

- [ ] **Events & Profiler**:
  - `TickEvent.ClientTickEvent` / `ServerTickEvent` with `Phase` → `ClientTickEvent.Pre`/`Post`, `ServerTickEvent.Pre`/`Post`.
  - `TickEvent.RenderTickEvent` → `FlipFrameEvent` (fires at the end of each frame inside `RenderSystem.flipFrame()`).
  - `RenderLevelStageEvent` + `Stage` enum → distinct subclasses (`RenderLevelStageEvent.AfterOpaqueBlocks`, `AfterOpaqueFeatures`, `AfterTranslucentFeatures`, `AfterTranslucentBlocks`, `AfterTranslucentParticles`, `AfterWeather`, `AfterSky`, `AfterLevel`).
  - `Minecraft.getInstance().profiler` → `net.minecraft.util.profiling.Profiler.get()`.
  - `KeyMapping` category string → `KeyMapping.Category` (e.g., `KeyMapping.Category.GAMEPLAY`).
- [ ] **Screens & `GuiGraphicsExtractor`**:
  - `GuiGraphics` → `GuiGraphicsExtractor` (retained/deferred `GuiRenderState` rendered later by `GuiRenderer`).
  - `Screen.render(GuiGraphics, ...)` → `Screen.extractRenderState(GuiGraphicsExtractor, mouseX, mouseY, partialTick)`.
  - `drawCenteredString(...)` → `centeredText(...)` with **explicit ARGB alpha** (`0xFFFFFFFF`, not `0xFFFFFF`).
- [ ] **Screen Input Callbacks**:
  - `charTyped(CharacterEvent)` (`event.codepoint()`)
  - `keyPressed(KeyEvent)` / `keyReleased(KeyEvent)` (`event.key()`, `event.isPaste()`, `event.isCopy()`, etc. via `InputWithModifiers`)
  - `mouseClicked(MouseButtonEvent, isDoubleClick)` / `mouseReleased(MouseButtonEvent)` / `mouseDragged(MouseButtonEvent, dragX, dragY)` (`event.x()`, `event.y()`, `event.button()`)
  - `mouseScrolled(mouseX, mouseY, scrollX, scrollY)` (4 parameters)
- [ ] **Window, Camera & Raycasting**:
  - `window.getWindow()` → `window.handle()`; `window.getGuiScale()` returns `Int` instead of `Double`.
  - `Camera`: `position()`, `xRot()`, `yRot()`, `forwardVector()`, `upVector()`, `fov` (formerly `GameRenderer.getFov`).
  - `ProjectileUtil.getEntityHitResult(...)` takes an extra `margin: Float` parameter.

---

## Phase 7 — Rendering (Blaze3D GPU API)

- [ ] **Immutable `RenderPipeline`s**:
  - Replace global GL state (`RenderSystem.enableBlend`, `disableCull`, `enableDepthTest`, `setShader`, `setShaderColor`, `setShaderTexture`, `blendFuncSeparate`) and `BufferUploader.drawWithShader` with immutable `RenderPipeline.builder(...)` objects registered on the mod bus via `RegisterRenderPipelinesEvent`.
  - For dynamic state overrides on vanilla/external renderers (such as disabling depth test for a draw call), register a `PipelineModifier` via `RegisterPipelineModifiersEvent` (call `.withLocation(name)` on `pipeline.toBuilder()`) and wrap draws with `RenderSystem.pushPipelineModifier(key)` / `popPipelineModifier()`.
- [ ] **Vertex & Draw Submission**:
  - `Tesselator.getInstance().begin(mode, format)` returns a `BufferBuilder`.
  - Use `addVertex(...)`, `setColor(...)`, `setUv(...)`, `setNormal(...)` (no `.endVertex()`), then `builder.build()` returning a closeable `MeshData?`.
  - Upload via `pipeline.vertexFormat.uploadImmediateVertexBuffer(mesh.vertexBuffer())` and `RenderSystem.getSequentialBuffer(mode)` (or `uploadImmediateIndexBuffer`), then open a `RenderPass` via `RenderSystem.getDevice().createCommandEncoder().createRenderPass(...)`, call `RenderSystem.bindDefaultUniforms(pass)`, bind `DynamicUniforms`, bind samplers, and call `drawIndexed(...)`.
  - `DefaultVertexFormat.POSITION_COLOR_TEX` → `DefaultVertexFormat.POSITION_TEX_COLOR`.
  - `LightTexture.FULL_BRIGHT` → `LightCoordsUtil.FULL_BRIGHT`.
- [ ] **HUD Overlays & Picture-in-Picture (PIP)**:
  - `RegisterGuiOverlaysEvent` / `IGuiOverlay` / `VanillaGuiOverlay` → `RegisterGuiLayersEvent` / `GuiLayer` / `VanillaGuiLayers`.
  - Because `GuiLayer.render(GuiGraphicsExtractor, DeltaTracker)` runs during extraction before `GuiRenderer` draws the HUD, custom 2D/3D HUD rendering should submit a `PictureInPictureRenderState` via `guiGraphics.submitPictureInPictureRenderState(...)` paired with a `PictureInPictureRenderer` registered via `RegisterPictureInPictureRenderersEvent`. `GuiRenderer` manages the offscreen color+depth textures, invokes `renderToTexture(...)`, and composites the result with premultiplied alpha at the exact layer position.
- [ ] **Offscreen `TextureTarget`, Projection & Fog**:
  - `TextureTarget(label, width, height, useDepth)` owns `GpuTexture` / `GpuTextureView` attachments (no raw OpenGL FBO IDs or `bindWrite`/`unbindWrite`/`colorTextureId`).
  - Redirect draws via `RenderSystem.outputColorTextureOverride` and `RenderSystem.outputDepthTextureOverride`; clear via `CommandEncoder.clearColorAndDepthTextures(...)`.
  - Manage projections with `Projection` + `ProjectionMatrixBuffer` (`RenderSystem.setProjectionMatrix(GpuBufferSlice, ProjectionType)`).
  - Manage fog via UBO slices (`RenderSystem.getShaderFog()` / `RenderSystem.setShaderFog(GpuBufferSlice)`).
- [ ] **Item Rendering**:
  - `ItemRenderer` is removed → resolve into an `ItemStackRenderState` via `mc.itemModelResolver.updateForTopItem(...)`, configure lighting via `mc.gameRenderer.lighting.setupFor(Lighting.Entry.ITEMS_FLAT | ITEMS_3D | LEVEL)`, submit to a `SubmitNodeStorage`, and flush via `FeatureRenderDispatcher.renderAllFeatures()` + `bufferSource.endBatch()`.
  - Use a dedicated `SubmitNodeStorage` + `FeatureRenderDispatcher` when drawing inside `RenderLevelStageEvent` so you do not prematurely flush `LevelRenderer`'s pending translucent particles.
- [ ] **Dynamic Textures**:
  - `DynamicTexture(Supplier<String>, NativeImage)` allocates/uploads GPU textures on construction and **must** be created, registered, and released (`mc.textureManager.release(id)`) on the render thread (`mc.execute { ... }`). Bind via `texture.textureView` and `texture.sampler`.

---

## Phase 8 — Data Generation & Assets

- [ ] **Events**: Split `GatherDataEvent` → `GatherDataEvent.Client` / `GatherDataEvent.Server`, registering providers with `event.createProvider(::MyProvider)`.
- [ ] **Models**: Replace removed `BlockStateProvider`, `ItemModelProvider`, and `ExistingFileHelper` with `net.minecraft.client.data.models.ModelProvider(output, modId)` overriding `registerModels(blockModels: BlockModelGenerators, itemModels: ItemModelGenerators)`.
  - `LanguageProvider` remains at `net.neoforged.neoforge.common.data.LanguageProvider`.
- [ ] **Regenerate Assets (`runData`)**: Always run `./gradlew runData` after porting — Minecraft 1.21.4+/26.1 requires client item definitions in `assets/<modid>/items/<name>.json` (generated automatically by `ModelProvider` for `BlockItem`s); old `models/item/<name>.json` files alone will render missing models.
