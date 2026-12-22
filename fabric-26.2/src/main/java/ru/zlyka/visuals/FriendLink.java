package ru.zlyka.visuals;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.*;

/** The integrated or dedicated server only sends a view after both players opt in. */
public final class FriendLink implements ModInitializer {
  record Request(UUID target, boolean share, boolean viewing)
      implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<Request> ID =
        new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<>(
            net.minecraft.resources.Identifier.fromNamespaceAndPath("zlvisuals", "friend_request"));
    static final net.minecraft.network.codec.StreamCodec<
            net.minecraft.network.RegistryFriendlyByteBuf, Request>
        CODEC =
            net.minecraft.network.codec.StreamCodec.ofMember(
                (p, b) -> {
                  b.writeUUID(p.target);
                  b.writeBoolean(p.share);
                  b.writeBoolean(p.viewing);
                },
                b -> new Request(b.readUUID(), b.readBoolean(), b.readBoolean()));

    public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<Request> type() {
      return ID;
    }
  }

  record Snapshot(UUID owner, List<net.minecraft.world.item.ItemStack> slots)
      implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<Snapshot>
        ID =
            new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<>(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(
                    "zlvisuals", "friend_snapshot"));
    static final net.minecraft.network.codec.StreamCodec<
            net.minecraft.network.RegistryFriendlyByteBuf, Snapshot>
        CODEC =
            net.minecraft.network.codec.StreamCodec.ofMember(
                (p, b) -> {
                  b.writeUUID(p.owner);
                  for (var stack : p.slots)
                    net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.encode(b, stack);
                },
                b -> {
                  var id = b.readUUID();
                  List<net.minecraft.world.item.ItemStack> items = new ArrayList<>(36);
                  for (int i = 0; i < 36; i++)
                    items.add(net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.decode(b));
                  return new Snapshot(id, items);
                });

    public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<Snapshot> type() {
      return ID;
    }
  }

  private static final FriendAccess grants = new FriendAccess();

  public void onInitialize() {
    PayloadTypeRegistry.serverboundPlay().register(Request.ID, Request.CODEC);
    PayloadTypeRegistry.clientboundPlay().register(Snapshot.ID, Snapshot.CODEC);
    ServerPlayConnectionEvents.DISCONNECT.register(
        (handler, server) -> grants.forget(handler.player.getUUID()));
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> grants.clear());
    ServerPlayNetworking.registerGlobalReceiver(
        Request.ID,
        (p, ctx) -> {
          var self = ctx.player();
          var id = self.getUUID();
          var other = ctx.server().getPlayerList().getPlayer(p.target);
          if (other == null || other == self) return;
          int tick = ctx.server().getTickCount();
          if (!p.share
              || self.isSpectator()
              || other.isSpectator()
              || !self.isAlive()
              || !other.isAlive()
              || self.level() != other.level()
              || self.distanceToSqr(other) > 256
              || !self.hasLineOfSight(other)
              || other.isInvisibleTo(self)
              || self.isInvisibleTo(other)) {
            grants.revoke(id, p.target);
            return;
          }
          if (!grants.update(id, p.target, tick, p.viewing)
              || !ServerPlayNetworking.canSend(self, Snapshot.ID)) return;
          List<net.minecraft.world.item.ItemStack> items = new ArrayList<>(36);
          for (int i = 0; i < 36; i++) {
            var item = other.getInventory().getItem(i);
            // Do not disclose private book text, storage contents or server metadata.
            items.add(
                item.isEmpty()
                    ? net.minecraft.world.item.ItemStack.EMPTY
                    : new net.minecraft.world.item.ItemStack(item.getItem(), item.getCount()));
          }
          ServerPlayNetworking.send(self, new Snapshot(p.target, items));
        });
  }
}
