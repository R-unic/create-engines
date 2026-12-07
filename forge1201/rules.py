"""
The mechanical rewrites port.py applies, in order. Most of them only swap an import: the 1.21 types the mod uses that
1.20.1 lacks are written once, in src/main/java/com/createengines/forge/shim, under the same simple names.
"""

SHIM = 'com.createengines.forge.shim.'

# 1.21 types with a stand-in of the same name
SHIMMED = [
    r'net\.neoforged\.neoforge\.network\.registration\.(PayloadRegistrar)',
    r'net\.neoforged\.neoforge\.network\.event\.(RegisterPayloadHandlersEvent)',
    r'net\.neoforged\.neoforge\.network\.(PacketDistributor)\b',
    r'net\.neoforged\.neoforge\.event\.tick\.(ServerTickEvent|LevelTickEvent)',
    r'net\.neoforged\.neoforge\.client\.event\.(ClientTickEvent|RenderFrameEvent)',
    r'net\.neoforged\.neoforge\.registries\.datamaps\.(DataMapType|RegisterDataMapTypesEvent)',
    r'net\.minecraft\.network\.(RegistryFriendlyByteBuf)',
    r'net\.minecraft\.network\.codec\.(StreamCodec|ByteBufCodecs)',
    r'net\.minecraft\.network\.protocol\.common\.custom\.(CustomPacketPayload)',
    r'net\.minecraft\.world\.(ItemInteractionResult)',
]

DATA_MAPS = r'(?:CEDataMaps\.)?(?:FUEL|PART_STATS|PART_EFFECT|FLYWHEEL)'

RULES = [(pattern, SHIM + r'\1') for pattern in SHIMMED] + [
    # Java 21 on the main build, 17 here: the simulation keeps the JDK's own definition
    (r'(?<![\w.])Math\.clamp\(', 'com.createengines.engine.sim.SimMath.clamp('),

    # renamed classes
    (r'net\.neoforged\.neoforge\.registries\.DeferredHolder', 'net.minecraftforge.registries.RegistryObject'),
    (r'\bDeferredHolder<[\w.]+(?:<\?>)?,\s*', 'RegistryObject<'),
    (r'\bBaseFlowingFluid\b', 'ForgeFlowingFluid'),
    (r'\bAdvancementType\b', 'FrameType'),
    (r'net\.neoforged\.neoforge\.common\.ModConfigSpec', 'net.minecraftforge.common.ForgeConfigSpec'),
    (r'\bModConfigSpec\b', 'ForgeConfigSpec'),
    (r'net\.neoforged\.neoforge\.common\.NeoForge\b', 'net.minecraftforge.common.MinecraftForge'),
    (r'\bNeoForge\.EVENT_BUS', 'MinecraftForge.EVENT_BUS'),

    # Create 6.0.8 and 1.20.1 signatures
    (r'\bRegistryEntry<DisplaySource,\s*', 'RegistryEntry<'),
    (r'\bcontext\.get\(\)\.content\b', 'context.get().getFluid()'),
    (r'\bgetServerDirectory\(\)(?=\s*\.resolve\()', 'getServerDirectory().toPath()'),
    (r'\bmodContainer\.registerConfig\(', 'net.minecraftforge.fml.ModLoadingContext.get().registerConfig('),

    # packages that moved between NeoForge 21.1 and Forge 47
    (r'net\.neoforged\.neoforge\.', 'net.minecraftforge.'),
    (r'net\.neoforged\.bus\.api\.', 'net.minecraftforge.eventbus.api.'),
    (r'net\.neoforged\.fml\.', 'net.minecraftforge.fml.'),
    (r'net\.neoforged\.api\.distmarker\.', 'net.minecraftforge.api.distmarker.'),
    (r'(?<![\w.])@EventBusSubscriber', '@Mod.EventBusSubscriber'),

    # ids
    (r'ResourceLocation\.fromNamespaceAndPath\(', 'new ResourceLocation('),
    (r'ResourceLocation\.parse\(', 'new ResourceLocation('),
    (r'ResourceLocation\.withDefaultNamespace\(', 'new ResourceLocation("minecraft", '),

    # data maps: the holder is asked on NeoForge, the map on the port
    (r'(\b[A-Za-z_][\w.]*(?:\(\))?(?:\s*\.\s*\w+\(\))*)\s*\.getData\((' + DATA_MAPS + r')\)', r'\2.get(\1)'),

    # item data components: the stack is asked on NeoForge, the component on the port. A block entity's implicit
    # components (a receiver called "components") are ported with the block entities.
    (r'\b(?!components\b)(\w+)\.(get|has|remove)\(((?:com\.createengines\.registry\.)?CEComponents\.\w+\.get\(\))\)',
     r'\3.\2(\1)'),
    (r'\b(?!components\b)(\w+)\.set\(((?:com\.createengines\.registry\.)?CEComponents\.\w+\.get\(\)),\s*', r'\2.set(\1, '),

    # particles
    (r'new ParticleType<>\((\w+)\) \{.*?return ([\w.]+)\.CODEC;.*?return [\w.]+\.STREAM_CODEC;\s*\}\s*\}',
     r'new ' + SHIM + r'CodecParticleType<>(\1, \2.CODEC, \2.STREAM_CODEC)'),
    (r'\bimplements ParticleOptions\b', 'implements ' + SHIM + 'StreamedParticleOptions'),
]

# (file, pattern, replacement) for the few places that are one of a kind
FILE_RULES = [
    ('com/createengines/CreateEngines.java',
     r'public CreateEngines\(IEventBus modEventBus, ModContainer modContainer\) \{',
     'public CreateEngines() {\n'
     '\t\tIEventBus modEventBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();\n'
     '\t\t' + SHIM + 'ShimEvents.install(modEventBus);\n'
     '\t\tif (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT)\n'
     '\t\t\tCreateEnginesClient.init(modEventBus);'),
    ('com/createengines/CreateEngines.java', r'import net\.minecraftforge\.fml\.ModContainer;\n', ''),
    # Forge 47 has one @Mod class: the client half is called from it
    ('com/createengines/CreateEnginesClient.java', r'@Mod\([^)]*\)\n', ''),
    ('com/createengines/CreateEnginesClient.java',
     r'public CreateEnginesClient\(IEventBus modEventBus, ModContainer modContainer\) \{',
     'static void init(IEventBus modEventBus) {'),
    ('com/createengines/CreateEnginesClient.java', r'import net\.minecraftforge\.fml\.ModContainer;\n', ''),
    ('com/createengines/registry/CEBlockEntities.java',
     r'[ \t]*// Only named when ComputerCraft is loaded[^\n]*\n[^;]*ComputerCraftCompat\.register\(event\);\n', ''),
    # Forge 47's LiquidBlock takes the fluid later, as Registrate hands it over
    ('com/createengines/content/fuel/FuelLiquidBlock.java', r'\(FlowingFluid fluid, Properties properties\)',
     '(java.util.function.Supplier<? extends FlowingFluid> fluid, Properties properties)'),
    ('com/createengines/config/CEBalanceConfig.java',
     r'ForgeConfigSpec\.Range<Double> range = spec\.getRange\(\);\s*return new double\[\] \{range\.getMin\(\), range\.getMax\(\)\};',
     'return ' + SHIM + 'ConfigRanges.of(spec.getRange());'),
    # the shim's sender already leaves out a player who never agreed to the channel
    ('com/createengines/config/WearModeSync.java',
     r'[ \t]*// A connection that never agreed[^\n]*\n\s*if \(player\.connection\.hasChannel\(Payload\.TYPE\)\)\n', ''),
    # Forge 47's correct() returns how many entries it changed
    ('com/createengines/mixin/ModConfigSpecMixin.java', r'CommentedConfig;\)V', 'CommentedConfig;)I'),
    ('com/createengines/mixin/ModConfigSpecMixin.java', r'CallbackInfo ci\)',
     'org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Integer> ci)'),
    # optional-mod client code is left out with the rest of the compatibility
    ('com/createengines/CreateEnginesClient.java',
     r'[ \t]*if \(com\.createengines\.compat\.curios\.CuriosCompat\.installed\(\)\)\n\s*event\.enqueueWork\(com\.createengines\.client\.compat\.CuriosClient::register\);\n', ''),
]

# Parts the port leaves out: a registration that names one of these is dropped, and so is its import
LEFT_OUT_NAMES = ['CastFlywheelBlock', 'CastFlywheelBlockEntity', 'CastFlywheelVisual', 'DataFlywheelVisual',
                  'DualMassFlywheelBlock', 'DualMassFlywheelVisual']
