package com.example.mcaar.mixin;

import com.example.mcaar.Reflect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * ปุ่ม "ride" (คำสั่ง ridehorse) ของ MCA ให้ชาวบ้านขึ้นพาหนะเดียวกับผู้เล่น แต่จำกัดที่นั่งไว้ 1 (ม้า) หรือ 2 (อูฐ/เรือ)
 * เมื่อผู้เล่นนั่งอยู่ในอากาศยานของ Immersive Aircraft (รวมมอดเสริมที่สืบจาก VehicleEntity)
 * ให้ใช้จำนวนที่นั่งจริงของเครื่องแทน และให้ชาวบ้านนั่งที่นั่งผู้โดยสาร
 * กรณีอื่นทั้งหมดใช้โค้ดเดิมของ MCA
 */
@Mixin(targets = "net.conczin.mca.entity.interaction.VillagerCommandHandler", remap = false)
public abstract class VillagerRideAircraftMixin {

    private static final String AIRCRAFT = "immersive_aircraft.entity.VehicleEntity";

    @Inject(method = "handle(Lnet/minecraft/server/level/ServerPlayer;Ljava/lang/String;)Z",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void mcaar$rideAircraft(ServerPlayer player, String command,
                                    CallbackInfoReturnable<Boolean> cir) {
        if (command == null || !"ridehorse".equals(command.split("\\.", 2)[0])) return;

        Entity vehicle = player.getVehicle();
        if (vehicle == null || !Reflect.isInstance(vehicle, AIRCRAFT)) return;

        Object holder = Reflect.field(this, "entity");
        if (!(holder instanceof Mob villager)) return;

        // ถ้าชาวบ้านนั่งพาหนะอยู่แล้ว ให้โค้ดเดิมของ MCA จัดการ (สลับลง)
        if (villager.isPassenger()) return;

        Object space = Reflect.call(vehicle, "getPassengerSpace");
        int seats = space instanceof Number n ? n.intValue() : 0;
        if (vehicle.getPassengers().size() >= seats) return; // เต็มแล้ว ปล่อยให้โค้ดเดิมทำงานต่อ

        if (villager.startRiding(vehicle, false)) {
            Reflect.call(villager, "sendChatMessage", player, "interaction.ridehorse.success", new Object[0]);
            cir.setReturnValue(true);
        }
    }
}
