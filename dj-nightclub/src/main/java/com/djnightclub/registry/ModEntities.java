package com.djnightclub.registry;

import com.djnightclub.entity.SeatEntity;
import com.djnightclub.platform.Platform;
import com.djnightclub.platform.Services;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;

public final class ModEntities {
   public static final Platform.Registrar<EntityType<?>> ENTITIES = Services.platform().registrar(Registries.ENTITY_TYPE);
   public static final Supplier<EntityType<SeatEntity>> SEAT = ENTITIES.register("seat", () -> {
      return Builder.of(SeatEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).noSummon().clientTrackingRange(10).updateInterval(20).build("seat");
   });

   private ModEntities() {
   }
}
