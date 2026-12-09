package com.teamresourceful.resourcefulbees;

import com.teamresourceful.resourcefulbees.client.ClientHandler;
import com.teamresourceful.resourcefulbees.common.config.GeneralConfig;
import com.teamresourceful.resourcefulbees.common.fluids.FluidData;
import com.teamresourceful.resourcefulbees.common.fluids.FluidInfo;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModFluidProperties;
import com.teamresourceful.resourcefulbees.platform.client.events.*;
import com.teamresourceful.resourcefulbees.platform.common.events.UpdateEvent;
import com.teamresourceful.resourcefulconfig.api.client.ResourcefulConfigScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.NotNull;

/** Client entry point: the 1.20 ResourcefulBeesForgeClient on NeoForge 1.21 events. */
@Mod(value = ModConstants.MOD_ID, dist = Dist.CLIENT)
public final class ResourcefulBeesClient {

    public ResourcefulBeesClient(IEventBus eventBus, ModContainer container) {
        com.teamresourceful.resourcefulbees.client.ResourcefulBeesClient.init();

        container.registerExtensionPoint(IConfigScreenFactory.class,
                (modContainer, parent) -> ResourcefulConfigScreen.get(parent, ResourcefulBees.CONFIGURATOR, GeneralConfig.class));

        eventBus.addListener((ModelEvent.RegisterAdditional event) ->
            RegisterAdditionaModelsEvent.EVENT.fire(new RegisterAdditionaModelsEvent(id -> event.register(ModelResourceLocation.standalone(id))))
        );
        eventBus.addListener((ModelEvent.BakingCompleted event) ->
            ModelBakingCompletedEvent.EVENT.fire(new ModelBakingCompletedEvent(event.getModelBakery()))
        );
        eventBus.addListener((ModelEvent.ModifyBakingResult event) ->
            ModelModifyResultEvent.EVENT.fire(new ModelModifyResultEvent(event.getModels(), event.getModelBakery()))
        );
        eventBus.addListener((EntityRenderersEvent.AddLayers event) ->
            RegisterEntityLayersEvent.EVENT.fire(new RegisterEntityLayersEvent(name -> event.getSkin(net.minecraft.client.resources.PlayerSkin.Model.byName(name))))
        );
        eventBus.addListener((RegisterGuiLayersEvent event) ->
            RegisterOverlayEvent.EVENT.fire(new RegisterOverlayEvent(
                    (id, overlay) -> event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, id),
                            (graphics, deltaTracker) -> {
                                var minecraft = net.minecraft.client.Minecraft.getInstance();
                                overlay.render(minecraft, graphics, deltaTracker.getGameTimeDeltaPartialTick(false), graphics.guiWidth(), graphics.guiHeight());
                            })
            ))
        );
        eventBus.addListener((RegisterColorHandlersEvent.Item event) ->
            // 1.21 item tints are ARGB; the 1.20 handlers return RGB (alpha 0 = invisible), so force full alpha.
            RegisterColorHandlerEvent.EVENT.fire(new RegisterColorHandlerEvent(
                (color, items) -> event.register((stack, tint) -> color.getColor(stack, tint) | 0xFF000000, items), null))
        );
        eventBus.addListener((RegisterColorHandlersEvent.Block event) ->
            RegisterColorHandlerEvent.EVENT.fire(new RegisterColorHandlerEvent(null, event::register))
        );
        eventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
            RegisterRendererEvent.EVENT.fire(new RegisterRendererEvent(event::registerEntityRenderer, event::registerBlockEntityRenderer))
        );
        // Menu screens are registered with an event since 1.20.4 (MenuScreens.register is no longer public)
        eventBus.addListener((RegisterMenuScreensEvent event) ->
            RegisterScreensEvent.EVENT.fire(new RegisterScreensEvent(new RegisterScreensEvent.ScreenRegistrar() {
                @Override
                public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void register(MenuType<? extends M> type, RegisterScreensEvent.ScreenFactory<M, U> factory) {
                    registerScreen(event, type, factory);
                }
            }))
        );
        eventBus.addListener(ResourcefulBeesClient::registerFluidExtensions);
        eventBus.addListener(ResourcefulBeesClient::clientSetup);

        NeoForge.EVENT_BUS.addListener((ScreenEvent.Opening event) -> {
            ScreenOpenEvent screenOpenEvent = new ScreenOpenEvent(event.getScreen());
            ScreenOpenEvent.EVENT.fire(screenOpenEvent);
            if (event.getScreen() != screenOpenEvent.getScreen()) {
                event.setNewScreen(screenOpenEvent.getScreen());
            }
        });
        NeoForge.EVENT_BUS.addListener((RecipesUpdatedEvent event) ->
            UpdateEvent.EVENT.fire(new UpdateEvent(UpdateEvent.UpdateType.RECIPE))
        );
    }

    @SuppressWarnings("unchecked")
    private static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerScreen(RegisterMenuScreensEvent event, MenuType<? extends M> type, RegisterScreensEvent.ScreenFactory<M, U> factory) {
        event.register((MenuType<M>) type, factory::create);
    }

    /** Botarium set the honey fluids' textures and tint; NeoForge 1.21 needs client extensions for each fluid type. */
    private static void registerFluidExtensions(RegisterClientExtensionsEvent event) {
        for (FluidData data : ModFluidProperties.all()) {
            FluidInfo info = data.info();
            event.registerFluidType(new IClientFluidTypeExtensions() {
                @Override
                public @NotNull ResourceLocation getStillTexture() {
                    return info.still();
                }

                @Override
                public @NotNull ResourceLocation getFlowingTexture() {
                    return info.flowing();
                }

                @Override
                public ResourceLocation getOverlayTexture() {
                    return info.overlay();
                }

                @Override
                public ResourceLocation getRenderOverlayTexture(@NotNull net.minecraft.client.Minecraft minecraft) {
                    return info.screenOverlay();
                }

                @Override
                public int getTintColor() {
                    return info.tintColor();
                }
            }, data.type());
        }
    }

    private static void clientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            RegisterItemPropertiesEvent.EVENT.fire(new RegisterItemPropertiesEvent(ItemProperties::register));
            RegisterRenderLayersEvent.EVENT.fire(new RegisterRenderLayersEvent(
                    ItemBlockRenderTypes::setRenderLayer,
                    ItemBlockRenderTypes::setRenderLayer
            ));
        });
        ClientHandler.init();
    }
}
