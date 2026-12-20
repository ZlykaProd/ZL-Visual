package ru.zlyka.visuals;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ZL implements ClientModInitializer {
  static final Logger LOG = LoggerFactory.getLogger("ZL Visuals");
  static final String MOD = "zlvisuals", PACK = "zlvisuals:forge";
  static Config cfg;
  static String place = "";
  static final Survey survey = new Survey();
  static final Navigation nav = new Navigation();
  static final Actions actions = new Actions();
  static final Performance perf = new Performance();
  static final Reconnect reconnect = new Reconnect();
  static final Overlay hud = new Overlay();
  static final Map<String, KeyBinding> keys = new LinkedHashMap<>();
  private static ClientWorld world;
  private static int ambientTick;
  private static KeyBinding.Category category;

  static Identifier id(String path) {
    return Identifier.of(MOD, path);
  }

  @Override
  public void onInitializeClient() {
    cfg = Config.read();
    category = KeyBinding.Category.create(id("main"));
    bind("menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
    bind("pin", GLFW.GLFW_KEY_B);
    bind("scan", GLFW.GLFW_KEY_O);
    bind("stop", GLFW.GLFW_KEY_END);
    for (String name : new String[] {"hud", "fish", "eat", "potion", "shift"})
      bind(name, GLFW.GLFW_KEY_UNKNOWN);
    ResourceManagerHelper.registerBuiltinResourcePack(
        id("forge"),
        FabricLoader.getInstance().getModContainer(MOD).orElseThrow(),
        Text.literal("ZL Visuals • Оружие"),
        ResourcePackActivationType.DEFAULT_ENABLED);

    ClientTickEvents.END_CLIENT_TICK.register(ZL::tick);
    ClientChunkEvents.CHUNK_UNLOAD.register(survey::unload);
    ClientReceiveMessageEvents.GAME.register(
        (message, overlay) -> nav.message(message.getString()));
    ClientEntityEvents.ENTITY_LOAD.register(
        (entity, w) -> {
          if (entity instanceof EnderPearlEntity pearl) hud.pearl(pearl);
        });
    HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("overlay"), hud::render);
    HudElementRegistry.replaceElement(
        VanillaHudElements.CROSSHAIR,
        vanilla ->
            (g, t) -> {
              var c = MinecraftClient.getInstance();
              if (cfg.cross == 0
                  || c.player == null
                  || c.player.isSpectator()
                  || !c.options.getPerspective().isFirstPerson()) {
                vanilla.render(g, t);
                return;
              }
              if (!c.options.hudHidden)
                Overlay.reticle(g, g.getScaledWindowWidth() / 2, g.getScaledWindowHeight() / 2, c);
            });
    reconnect.register();
    LOG.info("ZL Visuals 1.0.0 • Fabric 1.21.11");
  }

  private static void bind(String name, int code) {
    keys.put(
        name,
        KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.zlvisuals." + name, code, category)));
  }

  static void note(String message) {
    var c = MinecraftClient.getInstance();
    if (c.player != null)
      c.inGameHud.setOverlayMessage(
          Text.literal("ZL  •  " + message).withColor(cfg.accent() & 0xffffff), false);
  }

  static void stop(MinecraftClient c) {
    cfg.eat = cfg.fish = cfg.potion = cfg.shift = cfg.scan = false;
    actions.reset(c);
    survey.clear();
  }

  static void toggleScan() {
    cfg.scan = !cfg.scan;
    survey.clear();
  }

  private static String worldKey(MinecraftClient c) {
    String address = "";
    if (c.getServer() != null)
      address =
          "local/" + c.getServer().getSavePath(WorldSavePath.ROOT).toAbsolutePath().normalize();
    else if (c.getCurrentServerEntry() != null)
      address = "remote/" + c.getCurrentServerEntry().address;
    else address = "temp/" + System.identityHashCode(c.getNetworkHandler());
    return UUID.nameUUIDFromBytes(address.getBytes(StandardCharsets.UTF_8))
        + "/"
        + c.world.getRegistryKey().getValue();
  }

  private static void tick(MinecraftClient c) {
    reconnect.tick(c);
    if (c.world != world) {
      if (world != null) stop(c);
      world = c.world;
      place = world != null ? worldKey(c) : "";
      hud.reset();
      nav.reset();
      if (world != null) perf.start(c);
    }
    if (world == null || c.player == null) return;
    if (c.currentScreen == null) {
      for (var key : keys.entrySet())
        while (key.getValue().wasPressed()) {
          switch (key.getKey()) {
            case "menu" -> c.setScreen(new Panel());
            case "pin" -> nav.manual(c);
            case "scan" -> {
              toggleScan();
              note("Сканер " + on(cfg.scan));
            }
            case "hud" -> {
              cfg.hud = !cfg.hud;
              cfg.save();
              note("Цель " + on(cfg.hud));
            }
            case "fish" -> note("Рыбалка " + on(cfg.fish = !cfg.fish));
            case "eat" -> note("Еда " + on(cfg.eat = !cfg.eat));
            case "potion" -> note("Зелье " + on(cfg.potion = !cfg.potion));
            case "shift" -> note("Шифт " + on(cfg.shift = !cfg.shift));
            case "stop" -> {
              stop(c);
              note("Помощники и сканер выключены");
            }
          }
        }
    }
    actions.tick(c);
    if (c.isPaused()) return;
    survey.tick(c);
    nav.tick();
    hud.tick(c);
    perf.tick(c);
    if (cfg.ambient && c.currentScreen == null && ++ambientTick % 5 == 0) ambient(c);
  }

  private static String on(boolean value) {
    return value ? "• вкл" : "• выкл";
  }

  private static void ambient(MinecraftClient c) {
    var p = c.player;
    var random = world.getRandom();
    if (!world.isSkyVisible(p.getBlockPos()) || world.isRaining() || p.isSubmergedInWater()) return;
    boolean night = world.isNight();
    double x = p.getX() + random.nextDouble() * 14 - 7,
        y = p.getY() + .25 + random.nextDouble() * 3,
        z = p.getZ() + random.nextDouble() * 14 - 7;
    world.addParticleClient(
        night ? ParticleTypes.FIREFLY : ParticleTypes.CHERRY_LEAVES, x, y, z, 0, .01, 0);
    if (ambientTick % 420 == 0)
      p.playSound(
          night ? SoundEvents.BLOCK_FIREFLY_BUSH_IDLE : SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
          night ? .28f : .16f,
          .86f + random.nextFloat() * .26f);
  }

  public static boolean hideFire() {
    return cfg != null && cfg.noFire;
  }

  public static boolean clothes() {
    return cfg != null && cfg.skin;
  }

  public static boolean clearAir() {
    if (cfg == null || !cfg.noFog) return false;
    var c = MinecraftClient.getInstance();
    if (c.player == null
        || c.player.hasBlindnessEffect()
        || c.player.hasStatusEffect(StatusEffects.DARKNESS)) return false;
    var state = c.gameRenderer.getCamera().getSubmersionType();
    return state == CameraSubmersionType.NONE || state == CameraSubmersionType.ATMOSPHERIC;
  }

  public static boolean using(KeyBinding key) {
    if (cfg == null || (!cfg.potion && !cfg.eat)) return false;
    var c = MinecraftClient.getInstance();
    return c.options != null && c.options.useKey == key && actions.using(c);
  }

  public static boolean shiftNow() {
    if (cfg == null || !cfg.shift) return false;
    var c = MinecraftClient.getInstance();
    if (!Actions.shift(c)) return false;
    c.player.setSprinting(false);
    return true;
  }

  public static void cooldown(ItemCooldownManager manager, Identifier id, int ticks) {
    var c = MinecraftClient.getInstance();
    if (c != null
        && c.isOnThread()
        && c.player != null
        && c.player.getItemCooldownManager() == manager) hud.cooldown(id, ticks);
  }
}
