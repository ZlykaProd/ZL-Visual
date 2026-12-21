package ru.zlyka.visuals;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** The integrated or dedicated server only sends a view after both players opt in. */
public final class FriendLink implements ModInitializer {
  record Request(UUID target, boolean share, boolean viewing) implements CustomPayload {
    static final Id<Request> ID = new Id<>(Identifier.of("zlvisuals", "friend_request"));
    static final PacketCodec<RegistryByteBuf, Request> CODEC =
        PacketCodec.of(
            (p, b) -> {
              b.writeUuid(p.target);
              b.writeBoolean(p.share);
              b.writeBoolean(p.viewing);
            },
            b -> new Request(b.readUuid(), b.readBoolean(), b.readBoolean()));

    public Id<Request> getId() {
      return ID;
    }
  }

  record Snapshot(UUID owner, List<ItemStack> slots) implements CustomPayload {
    static final Id<Snapshot> ID = new Id<>(Identifier.of("zlvisuals", "friend_snapshot"));
    static final PacketCodec<RegistryByteBuf, Snapshot> CODEC =
        PacketCodec.of(
            (p, b) -> {
              b.writeUuid(p.owner);
              for (var stack : p.slots) ItemStack.OPTIONAL_PACKET_CODEC.encode(b, stack);
            },
            b -> {
              var id = b.readUuid();
              List<ItemStack> items = new ArrayList<>(36);
              for (int i = 0; i < 36; i++) items.add(ItemStack.OPTIONAL_PACKET_CODEC.decode(b));
              return new Snapshot(id, items);
            });

    public Id<Snapshot> getId() {
      return ID;
    }
  }

  private static final FriendAccess grants = new FriendAccess();

  public void onInitialize() {
    PayloadTypeRegistry.playC2S().register(Request.ID, Request.CODEC);
    PayloadTypeRegistry.playS2C().register(Snapshot.ID, Snapshot.CODEC);
    ServerPlayConnectionEvents.DISCONNECT.register(
        (handler, server) -> grants.forget(handler.player.getUuid()));
    ServerLifecycleEvents.SERVER_STOPPED.register(server -> grants.clear());
    ServerPlayNetworking.registerGlobalReceiver(
        Request.ID,
        (p, ctx) -> {
          var self = ctx.player();
          var id = self.getUuid();
          var other = ctx.server().getPlayerManager().getPlayer(p.target);
          if (other == null || other == self) return;
          int tick = ctx.server().getTicks();
          if (!p.share
              || self.isSpectator()
              || other.isSpectator()
              || !self.isAlive()
              || !other.isAlive()
              || self.getEntityWorld() != other.getEntityWorld()
              || self.squaredDistanceTo(other) > 256
              || !self.canSee(other)
              || other.isInvisibleTo(self)
              || self.isInvisibleTo(other)) {
            grants.revoke(id, p.target);
            return;
          }
          if (!grants.update(id, p.target, tick, p.viewing)
              || !ServerPlayNetworking.canSend(self, Snapshot.ID)) return;
          List<ItemStack> items = new ArrayList<>(36);
          for (int i = 0; i < 36; i++) {
            var item = other.getInventory().getStack(i);
            // Do not disclose private book text, storage contents or server metadata.
            items.add(
                item.isEmpty() ? ItemStack.EMPTY : new ItemStack(item.getItem(), item.getCount()));
          }
          ServerPlayNetworking.send(self, new Snapshot(p.target, items));
        });
  }
}
