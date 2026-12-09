package com.teamresourceful.resourcefulbees;

import com.mojang.logging.LogUtils;
import com.teamresourceful.resourcefulbees.api.ResourcefulBeesAPI;
import com.teamresourceful.resourcefulbees.common.config.GeneralConfig;
import com.teamresourceful.resourcefulbees.common.data.DataGen;
import com.teamresourceful.resourcefulbees.common.items.BeeSpawnEggItem;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.lib.defaults.DefaultApiaryTiers;
import com.teamresourceful.resourcefulbees.common.lib.defaults.DefaultBeehiveTiers;
import com.teamresourceful.resourcefulbees.common.lib.tools.ModValidation;
import com.teamresourceful.resourcefulbees.common.modcompat.base.ModCompatHelper;
import com.teamresourceful.resourcefulbees.common.networking.NetworkHandler;
import com.teamresourceful.resourcefulbees.common.registries.RegistryHandler;
import com.teamresourceful.resourcefulbees.common.registries.custom.*;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems;
import com.teamresourceful.resourcefulbees.common.setup.DataSetup;
import com.teamresourceful.resourcefulbees.common.setup.GameSetup;
import com.teamresourceful.resourcefulbees.common.setup.MissingRegistrySetup;
import com.teamresourceful.resourcefulbees.common.setup.data.BeeSetup;
import com.teamresourceful.resourcefulbees.common.setup.data.HoneySetup;
import com.teamresourceful.resourcefulbees.common.setup.data.HoneycombSetup;
import com.teamresourceful.resourcefulbees.common.setup.data.TraitSetup;
import com.teamresourceful.resourcefulbees.mixin.common.SpawnEggItemAccessor;
import com.teamresourceful.resourcefulbees.platform.common.events.RegisterIngredientsEvent;
import com.teamresourceful.resourcefulbees.platform.common.events.lifecycle.CommonSetupEvent;
import com.teamresourceful.resourcefulbees.platform.common.events.lifecycle.GameServerStartedEvent;
import com.teamresourceful.resourcefulbees.platform.common.events.lifecycle.LoadingCompletedEvent;
import com.teamresourceful.resourcefulbees.platform.common.util.ModUtils;
import com.teamresourceful.resourcefullib.common.recipe.ingredient.IngredientHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import com.teamresourceful.resourcefulbees.common.config.GeneralConfig;
import com.teamresourceful.resourcefulbees.common.forge.ForgeRegistrySubsystem;
import com.teamresourceful.resourcefulbees.common.transfer.TransferCapabilities;
import com.teamresourceful.resourcefulbees.forge.ConditionRegistryImpl;
import com.teamresourceful.resourcefulbees.forge.PotionRegistryImpl;
import com.teamresourceful.resourcefulbees.platform.common.events.*;
import com.teamresourceful.resourcefulbees.platform.common.events.lifecycle.*;
import com.teamresourceful.resourcefulbees.platform.common.events.registry.RegisterRepositorySourceEvent;
import com.teamresourceful.resourcefulbees.platform.client.events.lifecycle.ClientLoadingCompletedEvent;
import com.teamresourceful.resourcefulconfig.api.loader.Configurator;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.atomic.AtomicBoolean;

@Mod(ModConstants.MOD_ID)
public class ResourcefulBees {

    public static final String MODID = ModConstants.MOD_ID;
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final Configurator CONFIGURATOR = new Configurator(ModConstants.MOD_ID);

    /**
     * Merges the 1.20 common ResourcefulBees.init() with the Forge entry point (ResourcefulBeesForge),
     * plus what Forge or Botarium used to do automatically (capabilities, brewing, conditions).
     */
    public ResourcefulBees(IEventBus modEventBus, ModContainer modContainer) {
        CONFIGURATOR.register(GeneralConfig.class);
        ForgeRegistrySubsystem.setModBus(modEventBus);

        ModConstants.forceInit();
        RegistryHandler.init();
        GameSetup.initEvents();
        // Ingredient types are DeferredRegister entries, so they must be registered during construction.
        RegisterIngredientsEvent.EVENT.fire(new RegisterIngredientsEvent(IngredientHelper::registerIngredient));
        DefaultBeehiveTiers.loadDefaults();
        DefaultApiaryTiers.loadDefaults();
        DataSetup.setupInitializers(ResourcefulBeesAPI.getInitializers());
        DataSetup.setupInitializers(ResourcefulBeesAPI.getHoneyInitalizers());
        ResourcefulBeesAPI.getEvents().registerCondition(DataSetup::setupRegister);
        BeeDataRegistry.init();
        HoneyDataRegistry.init();
        LoadConditionRegistry.init();
        //GeckoLib.initialize();
        GameSetup.initPaths();
        ModCompatHelper.registerCompats();

        ResourcefulBeesAPI.getRegistry().setBeeRegistry(BeeRegistry.getRegistry());
        ResourcefulBeesAPI.getRegistry().setTraitRegistry(TraitRegistry.getRegistry());
        ResourcefulBeesAPI.getRegistry().setTraitAbilityRegistry(DefaultTraitAbilities.registerDefaultAbilities(TraitAbilityRegistry.getRegistry()));
        ResourcefulBeesAPI.getRegistry().setHoneycombRegistry(HoneycombRegistry.getRegistry());
        ResourcefulBeesAPI.getRegistry().setHoneyRegistry(HoneyRegistry.getRegistry());

        HoneycombSetup.setupHoneycombs();
        BeeSetup.setupBees();
        RegistryHandler.registerDynamicBees();
        HoneySetup.setupHoney();
        RegistryHandler.registerDynamicHoney();

        ModValidation.init();
        GameSetup.init();

        GameServerStartedEvent.EVENT.addListener(ResourcefulBees::onServerStarted);
        LoadingCompletedEvent.EVENT.addListener(ResourcefulBees::onLoadingCompleted);
        CommonSetupEvent.EVENT.addListener(ResourcefulBees::onCommonSetup);

        Object2IntMap<Item> burnables = new Object2IntOpenHashMap<>();

        // mod bus
        modEventBus.addListener(TransferCapabilities::register);
        modEventBus.addListener(ConditionRegistryImpl::onRegister);
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
            RegisterEntityAttributesEvent.EVENT.fire(new RegisterEntityAttributesEvent(event::put))
        );
        modEventBus.addListener((FMLCommonSetupEvent event) -> {
            event.enqueueWork(CommonSetupEvent::fire);
            ConditionRegistryImpl.freeze();
            RegisterBurnablesEvent.EVENT.fire(new RegisterBurnablesEvent((item, value) -> burnables.put(item.asItem(), value)));
        });
        modEventBus.addListener((FMLLoadCompleteEvent event) -> {
            if (FMLLoader.getDist().isClient()) {
                ClientLoadingCompletedEvent.fire();
            }
            LoadingCompletedEvent.fire();
        });
        modEventBus.addListener((AddPackFindersEvent event) ->
            RegisterRepositorySourceEvent.EVENT.fire(new RegisterRepositorySourceEvent(event.getPackType(), event::addRepositorySource))
        );
        modEventBus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent event) ->
            com.teamresourceful.resourcefulbees.platform.common.events.RegisterSpawnPlacementsEvent.EVENT.fire(new com.teamresourceful.resourcefulbees.platform.common.events.RegisterSpawnPlacementsEvent(new com.teamresourceful.resourcefulbees.platform.common.events.RegisterSpawnPlacementsEvent.Registry() {
                @Override
                public <T extends Mob> void register(EntityType<T> entityType, @NotNull SpawnPlacementType placementType, @NotNull Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<T> predicate) {
                    event.register(entityType, placementType, heightmap, predicate, net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE);
                }
            }))
        );
        // The One Probe compat: only touched when TOP is installed, so TOP stays optional.
        modEventBus.addListener((net.neoforged.fml.event.lifecycle.InterModEnqueueEvent event) -> {
            if (net.neoforged.fml.ModList.get().isLoaded("theoneprobe")) {
                net.neoforged.fml.InterModComms.sendTo("theoneprobe", "getTheOneProbe", com.teamresourceful.resourcefulbees.common.top.TopCompat::new);
            }
        });

        // game bus
        com.teamresourceful.resourcefulbees.common.multiblock.MultiblockManager.init();
        NeoForge.EVENT_BUS.addListener(PotionRegistryImpl::onRegisterBrewingRecipes);
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) ->
            GameServerStartedEvent.EVENT.fire(new GameServerStartedEvent(event.getServer()))
        );
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) ->
            ServerGoingToStartEvent.EVENT.fire(new ServerGoingToStartEvent(event.getServer(), event.getServer().registryAccess()))
        );
        NeoForge.EVENT_BUS.addListener((VillagerTradesEvent event) ->
            RegisterVillagerTradesEvent.EVENT.fire(new RegisterVillagerTradesEvent((listing, i) -> event.getTrades().get(i).add(listing), event.getType()))
        );
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            if (event.getPlayer() == null) {
                for (ServerPlayer player : event.getPlayerList().getPlayers()) {
                    SyncedDatapackEvent.EVENT.fire(new SyncedDatapackEvent(player));
                }
            } else {
                SyncedDatapackEvent.EVENT.fire(new SyncedDatapackEvent(event.getPlayer()));
            }
        });
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
            CommandRegisterEvent.EVENT.fire(new CommandRegisterEvent(event.getDispatcher(), event.getCommandSelection(), event.getBuildContext()))
        );
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) ->
            RegisterReloadListenerEvent.EVENT.fire(new RegisterReloadListenerEvent(event::addListener, event.getServerResources()))
        );
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) ->
            UpdateEvent.EVENT.fire(new UpdateEvent(UpdateEvent.UpdateType.TAG))
        );
        NeoForge.EVENT_BUS.addListener((FurnaceFuelBurnTimeEvent event) -> {
            if (burnables.containsKey(event.getItemStack().getItem())) {
                event.setBurnTime(burnables.getInt(event.getItemStack().getItem()));
            }
        });
        NeoForge.EVENT_BUS.addListener((BonemealEvent event) -> {
            BlockBonemealedEvent newEvent = new BlockBonemealedEvent(event.getPlayer(), event.getLevel(), event.getPos(), event.getState(), event.getStack(), new AtomicBoolean(event.isCanceled()));
            BlockBonemealedEvent.EVENT.fire(newEvent);
            if (newEvent.isCanceled()) {
                event.setCanceled(true);
            }
        });
    }

    public static void onServerStarted(GameServerStartedEvent event) {
        if (event.server().isDedicatedServer()){
            BeeRegistry.getRegistry().regenerateCustomBeeData(event.server().registryAccess());
        }
    }

    public static void onLoadingCompleted(LoadingCompletedEvent event) {
        TraitAbilityRegistry.getRegistry().close();
        TraitSetup.buildCustomTraits();
        TraitRegistry.getRegistry().close();
        DataGen.generateCommonData();
        HoneycombRegistry.getRegistry().regenerateVariationData();
        MissingRegistrySetup.checkMissingRegistries();
        if (ModUtils.isProduction()) {
            GeneralConfig.generateDefaults = false;
            CONFIGURATOR.saveConfig(GeneralConfig.class);
        }
    }

    public static void onCommonSetup(CommonSetupEvent event) {
        NetworkHandler.init();
        RegistryHandler.registerDispenserBehaviors();
        GameSetup.initPotionRecipes();
        GameSetup.initArguments();

        ModItems.SPAWN_EGG_ITEMS.boundStream()
                .filter(item -> item instanceof BeeSpawnEggItem)
                .map(item -> (BeeSpawnEggItem) item)
                .forEach(egg -> {
                    egg.registerDispenserBehavior();
                    SpawnEggItemAccessor.getById().put(egg.getDefaultType(), egg);
                });

        SpawnEggItemAccessor.getById().remove(null);    }
}
