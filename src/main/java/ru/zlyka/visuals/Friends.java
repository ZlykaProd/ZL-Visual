package ru.zlyka.visuals;

import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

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
              && c.currentScreen instanceof InventoryScreen
              && f != null
              && v.owner().equals(f.getUuid())) {
            view = v;
            seen = System.nanoTime();
          }
        });
  }

  private static void message(String msg) {
    MinecraftClient.getInstance()
        .inGameHud
        .getChatHud()
        .addMessage(Text.literal("§dZL §8• §f" + msg));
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

  static boolean valid(MinecraftClient c, PlayerEntity p) {
    return c.player != null
        && p != c.player
        && p.isAlive()
        && !p.isSpectator()
        && names.contains(p.getGameProfile().name())
        && !p.isInvisibleTo(c.player)
        && c.player.squaredDistanceTo(p) <= 256
        && c.player.canSee(p);
  }

  static PlayerEntity nearest(MinecraftClient c) {
    if (c.world == null || c.player == null || names.isEmpty() || Feature.STREAM.on()) return null;
    PlayerEntity best = null;
    for (var p : c.world.getPlayers())
      if (valid(c, p)
          && (best == null || c.player.squaredDistanceTo(p) < c.player.squaredDistanceTo(best)))
        best = p;
    return best;
  }

  static void clearWorld() {
    sent.clear();
    view = null;
  }

  static void tick(MinecraftClient c) {
    if (c.player == null || c.world == null) return;
    boolean open = c.currentScreen instanceof InventoryScreen;
    if (!open) view = null;
    if ((!share && sent.isEmpty()) || !ClientPlayNetworking.canSend(FriendLink.Request.ID)) return;
    var ids = new HashSet<UUID>();
    var focused = open ? nearest(c) : null;
    if (share && !Feature.STREAM.on())
      for (var p : c.world.getPlayers())
        if (valid(c, p)) {
          var id = p.getUuid();
          ids.add(id);
          if (!sent.containsKey(id) || c.player.age - sent.get(id) >= 10) {
            ClientPlayNetworking.send(new FriendLink.Request(id, true, p == focused));
            sent.put(id, c.player.age);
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

  public static void render(DrawContext g) {
    var c = MinecraftClient.getInstance();
    if (!(c.currentScreen instanceof InventoryScreen)) return;
    var p = nearest(c);
    if (p == null) return;
    boolean full =
        share
            && view != null
            && view.owner().equals(p.getUuid())
            && System.nanoTime() - seen < 1500000000L;
    int w = g.getScaledWindowWidth(), h = g.getScaledWindowHeight();
    var m = g.getMatrices();
    m.pushMatrix();
    int room = w / 2 - 94;
    float z = Math.min(1, room / 174f);
    boolean book =
        c.currentScreen.children().stream()
            .anyMatch(
                e ->
                    e instanceof net.minecraft.client.gui.screen.recipebook.RecipeBookWidget<?> b
                        && b.isOpen());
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
                p.getMainHandStack(),
                p.getOffHandStack(),
                p.getEquippedStack(EquipmentSlot.HEAD),
                p.getEquippedStack(EquipmentSlot.CHEST),
                p.getEquippedStack(EquipmentSlot.LEGS),
                p.getEquippedStack(EquipmentSlot.FEET));
    for (int i = 0; i < items.size(); i++) {
      int j = full ? (i + 27) % 36 : i,
          x = full ? 5 + j % 9 * 18 : 7 + j * 26,
          y = 20 + j / 9 * 19 + (j >= 27 ? 3 : 0);
      Face.round(g, x - 1, y - 1, 17, 17, 3, 0xff242943);
      var st = items.get(i);
      if (!st.isEmpty()) {
        g.drawItem(st, x, y);
        g.drawStackOverlay(c.textRenderer, st, x, y);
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
