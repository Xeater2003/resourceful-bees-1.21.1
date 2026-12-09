package com.teamresourceful.resourcefulbees.common.setup.data.beedata;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.world.item.trading.ItemCost;
import java.util.Optional;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.teamresourceful.resourcefulbees.api.data.BeekeeperTradeData;
import com.teamresourceful.resourcefulbees.api.data.bee.base.BeeDataSerializer;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems;
import com.teamresourceful.resourcefulbees.common.util.ModResourceLocation;
import com.teamresourceful.resourcefullib.common.codecs.CodecExtras;
import com.teamresourceful.resourcefullib.common.codecs.bounds.UniformedNumberCodecs;
import com.teamresourceful.resourcefullib.common.codecs.recipes.ItemStackCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;

public record TradeData(
        UniformInt amount,
        ItemStack secondaryItem,
        UniformInt secondaryItemCost,
        float priceMultiplier,
        int maxTrades,
        int xp
) implements BeekeeperTradeData {

    public MerchantOffer getMerchantOffer(RandomSource random, ItemStack product, int flowerMin, int flowerMax) {
        product.setCount(amount().sample(random));
        ItemStack secondaryCost = secondaryItem();
        // 1.21 trades take ItemCost: the secondary item must match the configured item and its components
        Optional<ItemCost> secondary = secondaryCost.isEmpty() ? Optional.empty() : Optional.of(new ItemCost(
                secondaryCost.getItemHolder(),
                secondaryItemCost().sample(random),
                DataComponentPredicate.allOf(PatchedDataComponentMap.fromPatch(DataComponentMap.EMPTY, secondaryCost.getComponentsPatch()))
        ));
        return new MerchantOffer(
                new ItemCost(ModItems.GOLD_FLOWER_ITEM.get(), random.nextIntBetweenInclusive(flowerMin, flowerMax)),
                secondary,
                product,
                0, maxTrades, xp, priceMultiplier
        );
    }

    @Override
    public boolean isTradable() {
        return this != DEFAULT;
    }

    public static final Codec<BeekeeperTradeData> CODEC = RecordCodecBuilder.create(tradeDataInstance -> tradeDataInstance.group(
            UniformedNumberCodecs.rangedUniformIntCodec(1, 64).lenientOptionalFieldOf("amount", UniformInt.of(1,1)).forGetter(BeekeeperTradeData::amount),
            ItemStackCodec.CODEC.lenientOptionalFieldOf("secondaryItem", ItemStack.EMPTY).forGetter(BeekeeperTradeData::secondaryItem),
            UniformedNumberCodecs.rangedUniformIntCodec(1, 64).lenientOptionalFieldOf("secondaryItemCost", UniformInt.of(1, 4)).forGetter(BeekeeperTradeData::secondaryItemCost),
            CodecExtras.FLOAT_UNIT_INTERVAL.lenientOptionalFieldOf("priceMultiplier", 0.05f).forGetter(BeekeeperTradeData::priceMultiplier),
            Codec.intRange(1, 64).lenientOptionalFieldOf("maxTrades", 8).forGetter(BeekeeperTradeData::maxTrades),
            Codec.intRange(1, 64).lenientOptionalFieldOf("xp", 3).forGetter(BeekeeperTradeData::xp)
    ).apply(tradeDataInstance, TradeData::new));

    public static final BeekeeperTradeData DEFAULT = new TradeData(UniformInt.of(0,0), ItemStack.EMPTY, UniformInt.of(0,0), 0, 0, 0);

    public static final BeeDataSerializer<BeekeeperTradeData> SERIALIZER = BeeDataSerializer.of(ModResourceLocation.of("trade"), 1, id -> CODEC, DEFAULT);

    @Override
    public BeeDataSerializer<BeekeeperTradeData> serializer() {
        return SERIALIZER;
    }
}
