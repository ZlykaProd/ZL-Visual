package ru.zlyka.visuals;

import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.loader.api.FabricLoader;

public final class Friends {
  private static final Path FILE =
      FabricLoader.getInstance().getConfigDir().resolve("zlvisuals/friends.txt");
  private static final Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
  private static final Map<UUID, Integer> sent = new HashMap<>();
  private static final Pattern NAME = Pattern.compile("[a-zA-Z0-9_]{1,16}");
  private static final Pattern COMMAND =
      Pattern.compile(
          "(?i)\\.friend\\s+(add|del|share)\\s+(?:\"([a-z0-9_]{1,16})\"|([a-z0-9_]{1,16}))");
  private static boolean share;
  private static FriendLink.Snapshot view;
  private static long seen;

  static void init() {
    try {
      if (Files.isRegularFile(FILE))
        for (String s : Files.readAllLines(FILE)) if (NAME.matcher(s).matches()) names.add(s);
    } catch (Exception e) {
      ZL.LOG.warn("Friends", e);
    }
    ClientSendMessageEvents.ALLOW_CHAT.register(s -> !command(s));
    ClientPlayConnectionEvents.DISCONNECT.register(
        (h, c) -> {
          share = false;
          sent.clear();
          view = null;
        });
    ClientPlayNetworking.registerGlobalReceiver(
        FriendLink.Snapshot.ID,
        (v, ctx) -> {
          var c = ctx.client();
          var f = nearest(c);
          if (share
              && c.gui.screen()
                  instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen
              && f != null
              && v.owner().equals(f.getUUID())) {
            view = v;
            seen = System.nanoTime();
          }
        });
  }

  private static void message(String msg) {
    net.minecraft.client.Minecraft.getInstance()
        .gui
        .hud
        .getChat()
        .addClientSystemMessage(net.minecraft.network.chat.Component.literal("§dZL §8• §f" + msg));
  }

  static boolean command(String text) {
    String input = text.strip();
    if (!input.regionMatches(true, 0, ".friend", 0, 7)) return false;
    if (input.matches("(?i)\\.friend\\s+list")) {
      message(names.isEmpty() ? "Список друзей пуст" : String.join(", ", names));
      return true;
    }
    var m = COMMAND.matcher(input);
    if (!m.matches()) {
      message(
          ".friend add \"Ник\"  •  .friend del \"Ник\"  •  .friend list  •  .friend share on/off");
      return true;
    }
    String n = m.group(2) == null ? m.group(3) : m.group(2);
    if (m.group(1).equalsIgnoreCase("share")) {
      if (!n.matches("(?i)on|off")) {
        message(".friend share on/off");
        return true;
      }
      share = n.equalsIgnoreCase("on");
      view = null;
      message(share ? "Обмен включён до выхода. Отключить — .friend share off" : "Обмен выключен");
      return true;
    }
    boolean add = m.group(1).equalsIgnoreCase("add");
    if (!(add ? names.add(n) : names.remove(n))) {
      message(add ? "Уже в друзьях" : "Игрока нет в друзьях");
      return true;
    }
    view = null;
    try {
      Files.createDirectories(FILE.getParent());
      Files.write(FILE, names);
    } catch (Exception e) {
      message("Список изменён только в памяти");
      return true;
    }
    message(add ? n + " добавлен. Для обмена оба вводят .friend share on" : n + " удалён");
    return true;
  }

  static boolean valid(
      net.minecraft.client.Minecraft c, net.minecraft.world.entity.player.Player p) {
    return c.player != null
        && p != c.player
        && p.isAlive()
        && !p.isSpectator()
        && names.contains(p.getGameProfile().name())
        && !p.isInvisibleTo(c.player)
        && c.player.distanceToSqr(p) <= 256
        && c.player.hasLineOfSight(p);
  }

  static net.minecraft.world.entity.player.Player nearest(net.minecraft.client.Minecraft c) {
    if (c.level == null || c.player == null || names.isEmpty() || Feature.STREAM.on()) return null;
    net.minecraft.world.entity.player.Player best = null;
    for (var p : c.level.players())
      if (valid(c, p) && (best == null || c.player.distanceToSqr(p) < c.player.distanceToSqr(best)))
        best = p;
    return best;
  }

  static void clearWorld() {
    sent.clear();
    view = null;
  }

  static void tick(net.minecraft.client.Minecraft c) {
    if (c.player == null || c.level == null) return;
    boolean open =
        c.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen;
    if (!open) view = null;
    if ((!share && sent.isEmpty()) || !ClientPlayNetworking.canSend(FriendLink.Request.ID)) return;
    var ids = new HashSet<UUID>();
    var focused = open ? nearest(c) : null;
    if (share && !Feature.STREAM.on())
      for (var p : c.level.players())
        if (valid(c, p)) {
          var id = p.getUUID();
          ids.add(id);
          if (!sent.containsKey(id) || c.player.tickCount - sent.get(id) >= 10) {
            ClientPlayNetworking.send(new FriendLink.Request(id, true, p == focused));
            sent.put(id, c.player.tickCount);
          }
        }
    sent.keySet()
        .removeIf(
            id -> {
              if (ids.contains(id)) return false;
              ClientPlayNetworking.send(new FriendLink.Request(id, false, false));
              return true;
            });
  }

  public static void render(net.minecraft.client.gui.GuiGraphicsExtractor g) {
    var c = net.minecraft.client.Minecraft.getInstance();
    if (!(c.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen))
      return;
    var p = nearest(c);
    if (p == null) return;
    boolean full =
        share
            && view != null
            && view.owner().equals(p.getUUID())
            && System.nanoTime() - seen < 1500000000L;
    int w = g.guiWidth(), h = g.guiHeight();
    var m = g.pose();
    m.pushMatrix();
    int room = w / 2 - 94;
    float z = Math.min(1, room / 174f);
    boolean book =
        c.gui.screen().children().stream()
            .anyMatch(
                e ->
                    e
                            instanceof
                            net.minecraft.client.gui.screens.recipebook.RecipeBookComponent<?> b
                        && b.isVisible());
    if (room < 94 || book) {
      z = Math.min(1f, (h / 2 - 86) / (full ? 102f : 60f));
      m.translate((w - 170 * z) / 2, 1);
    } else m.translate(3, (h - (full ? 102 : 60) * z) / 2f);
    m.scale(z, z);
    Face.round(g, 0, 0, 170, full ? 102 : 60, 8, 0xf20d1224);
    Face.print(g, Face.clip(p.getGameProfile().name(), 96, 10, true), 7, 5, 10, true, 0xff85efff);
    Face.print(g, full ? "Инвентарь" : "Экипировка", 108, 6, 8, true, 0xffbbc8e2);
    var items =
        full
            ? view.slots()
            : List.of(
                p.getMainHandItem(),
                p.getOffhandItem(),
                p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD),
                p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST),
                p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS),
                p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET));
    for (int i = 0; i < items.size(); i++) {
      int j = full ? (i + 27) % 36 : i,
          x = full ? 5 + j % 9 * 18 : 7 + j * 26,
          y = 20 + j / 9 * 19 + (j >= 27 ? 3 : 0);
      Face.round(g, x - 1, y - 1, 17, 17, 3, 0xff242943);
      var st = items.get(i);
      if (!st.isEmpty()) {
        g.item(st, x, y);
        g.itemDecorations(c.font, st, x, y);
      }
    }
    if (!full)
      Face.print(
          g,
          !ClientPlayNetworking.canSend(FriendLink.Request.ID)
              ? "Сервер без обмена"
              : share ? "Ожидание согласия друга" : ".friend share on",
          7,
          43,
          9,
          false,
          0xffc1c6dc);
    m.popMatrix();
  }
}
