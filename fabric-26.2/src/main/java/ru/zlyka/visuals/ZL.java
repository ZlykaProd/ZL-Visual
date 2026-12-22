package ru.zlyka.visuals;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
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
  static final Map<String, net.minecraft.client.KeyMapping> keys = new LinkedHashMap<>();
  private static net.minecraft.client.multiplayer.ClientLevel world;
  private static int ambientTick;
  private static net.minecraft.client.KeyMapping.Category category;

  static net.minecraft.resources.Identifier id(String path) {
    return net.minecraft.resources.Identifier.fromNamespaceAndPath(MOD, path);
  }

  @Override
  public void onInitializeClient() {
    cfg = Config.read();
    cfg.validate();
    Aura.register();
    Helpers.register();
    net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register(
        (p, w, hand, entity, hit) -> {
          if (w.isClientSide()
              && p == net.minecraft.client.Minecraft.getInstance().player
              && !p.isSpectator()
              && entity instanceof net.minecraft.world.entity.LivingEntity e) Feedback.watch(e);
          return net.minecraft.world.InteractionResult.PASS;
        });
    ChatLayout.register();
    category = net.minecraft.client.KeyMapping.Category.register(id("main"));
    bind("menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
    bind("pin", GLFW.GLFW_KEY_B);
    bind("scan", GLFW.GLFW_KEY_O);
    bind("stop", GLFW.GLFW_KEY_END);
    for (String name :
        new String[] {
          "hud",
          "fish",
          "eat",
          "potion",
          "shift",
          "sprint",
          "trail",
          "halo",
          "rings",
          "ambient",
          "noFog",
          "noFire",
          "wave",
          "styled",
          "markers",
          "food",
          "events",
          "timers",
          "meter",
          "skin",
          "reconnect",
          "editor",
          "swing",
          "sky",
          "fps",
          "cross",
          "light"
        }) bind(name, GLFW.GLFW_KEY_UNKNOWN);
    for (var f : Feature.values()) bind(f.key(), GLFW.GLFW_KEY_UNKNOWN);
    for (var part : LayoutScreen.Part.values()) bind("tile" + part.name(), GLFW.GLFW_KEY_UNKNOWN);
    for (String id :
        new String[] {
          "gauges",
          "charge",
          "sounds",
          "theme",
          "snap",
          "animations",
          "weapon",
          "dungeons",
          "forts",
          "villages",
          "portals"
        }) bind(id, GLFW.GLFW_KEY_UNKNOWN);
    Friends.init();
    ResourceManagerHelper.registerBuiltinResourcePack(
        id("lite"),
        FabricLoader.getInstance().getModContainer(MOD).orElseThrow(),
        net.minecraft.network.chat.Component.literal("ZL Lite • 8x"),
        ResourcePackActivationType.NORMAL);
    ResourceManagerHelper.registerBuiltinResourcePack(
        id("forge"),
        FabricLoader.getInstance().getModContainer(MOD).orElseThrow(),
        net.minecraft.network.chat.Component.literal("ZL Visuals • Оружие"),
        ResourcePackActivationType.DEFAULT_ENABLED);

    ClientTickEvents.END_CLIENT_TICK.register(ZL::tick);
    ClientChunkEvents.CHUNK_UNLOAD.register(survey::unload);
    ClientReceiveMessageEvents.GAME.register(
        (message, overlay) -> nav.message(message.getString()));
    ClientEntityEvents.ENTITY_LOAD.register(
        (entity, w) -> {
          if (entity
              instanceof
              net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl pearl)
            hud.pearl(pearl);
        });
    HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("overlay"), hud::render);
    HudElementRegistry.replaceElement(
        VanillaHudElements.CROSSHAIR,
        vanilla ->
            (g, t) -> {
              var c = net.minecraft.client.Minecraft.getInstance();
              if (cfg.cross == 0
                  || c.player == null
                  || c.player.isSpectator()
                  || !c.options.getCameraType().isFirstPerson()) {
                vanilla.extractRenderState(g, t);
                return;
              }
              if (!c.gui.hud.isHidden()) Overlay.reticle(g, g.guiWidth() / 2, g.guiHeight() / 2, c);
            });
    reconnect.register();
    LOG.info("ZL Visuals 1.8.0 • Fabric 26.2");
  }

  private static void bind(String name, int code) {
    keys.put(
        name,
        KeyMappingHelper.registerKeyMapping(
            new net.minecraft.client.KeyMapping(
                "key.zlvisuals." + name.toLowerCase(java.util.Locale.ROOT), code, category)));
  }

  static void note(String message) {
    var c = net.minecraft.client.Minecraft.getInstance();
    if (c.player != null) hud.notice(message);
  }

  static void stop(net.minecraft.client.Minecraft c) {
    Helpers.timer = Helpers.crouch = 0;
    cfg.modules.remove("RECALL");
    Recall.reset();
    cfg.modules.remove("FREE");
    Views.restore();
    cfg.modules.remove("CLICK");
    cfg.modules.remove("EXP");
    cfg.modules.remove("SAFE");
    cfg.modules.remove("AUTO_TOOL");
    cfg.modules.remove("REFILL");
    cfg.sprint = cfg.eat = cfg.fish = cfg.potion = cfg.shift = cfg.scan = false;
    actions.reset(c);
    survey.clear();
  }

  static void toggleScan() {
    cfg.scan = !cfg.scan;
    survey.clear();
  }

  private static String worldKey(net.minecraft.client.Minecraft c) {
    String address = "";
    if (c.getSingleplayerServer() != null)
      address =
          "local/"
              + c.getSingleplayerServer()
                  .getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
                  .toAbsolutePath()
                  .normalize();
    else if (c.getCurrentServer() != null) address = "remote/" + c.getCurrentServer().ip;
    else address = "temp/" + System.identityHashCode(c.getConnection());
    return UUID.nameUUIDFromBytes(address.getBytes(StandardCharsets.UTF_8))
        + "/"
        + c.level.dimension().identifier();
  }

  private static void tick(net.minecraft.client.Minecraft c) {
    reconnect.tick(c);
    if (c.level != world) {
      Friends.clearWorld();
      if (world != null) {
        boolean run = cfg.sprint;
        stop(c);
        cfg.sprint = run;
      }
      world = c.level;
      place = world != null ? worldKey(c) : "";
      Helpers.reset();
      Aura.reset();
      hud.reset();
      nav.reset();
      if (world != null) perf.start(c);
    }
    if (world == null || c.player == null) return;
    Friends.tick(c);
    if (c.gui.screen() == null) {
      for (var key : keys.entrySet())
        while (key.getValue().consumeClick()) {
          var feature = Feature.BY_KEY.get(key.getKey());
          if (feature != null) {
            feature.toggle();
            if (feature.action()) continue;
            cfg.save();
            note(feature.title + " " + on(feature.on()));
            continue;
          }
          if (key.getKey().startsWith("tile")) {
            var part = LayoutScreen.Part.valueOf(key.getKey().substring(4));
            part.toggle();
            cfg.save();
            note(part.title + on(part.enabled()));
            continue;
          }
          switch (key.getKey()) {
            case "weapon" -> {
              var manager = c.getResourcePackRepository();
              if (manager.getSelectedIds().contains(PACK)
                  ? manager.removePack(PACK)
                  : manager.addPack(PACK)) c.options.updateResourcePacks(manager);
            }
            case "theme" -> {
              cfg.wave = true;
              cfg.theme = (cfg.theme + 1) % Config.THEMES.length;
              cfg.save();
              note(Config.THEMES[cfg.theme]);
            }
            case "gauges" -> {
              cfg.gauges = !cfg.gauges;
              cfg.save();
              note("Шкалы" + on(cfg.gauges));
            }
            case "charge" -> {
              cfg.charge = !cfg.charge;
              cfg.save();
              note("Заряд" + on(cfg.charge));
            }
            case "sounds" -> {
              cfg.sounds = !cfg.sounds;
              cfg.save();
              note("Звуки" + on(cfg.sounds));
            }
            case "snap" -> {
              cfg.snap = !cfg.snap;
              cfg.save();
              note("Стыковка" + on(cfg.snap));
            }
            case "animations" -> {
              cfg.animations = !cfg.animations;
              cfg.save();
              note("Анимации" + on(cfg.animations));
            }
            case "dungeons" -> {
              cfg.dungeons = !cfg.dungeons;
              cfg.save();
              survey.clear();
              note("Данжи" + on(cfg.dungeons));
            }
            case "forts" -> {
              cfg.forts = !cfg.forts;
              cfg.save();
              survey.clear();
              note("Крепости" + on(cfg.forts));
            }
            case "villages" -> {
              cfg.villages = !cfg.villages;
              cfg.save();
              survey.clear();
              note("Деревни" + on(cfg.villages));
            }
            case "portals" -> {
              cfg.portals = !cfg.portals;
              cfg.save();
              survey.clear();
              note("Порталы" + on(cfg.portals));
            }

            case "menu" -> c.gui.setScreen(new Panel());
            case "pin" -> nav.manual(c);
            case "scan" -> {
              toggleScan();
              note("Сканер " + on(cfg.scan));
            }
            case "hud" -> {
              LayoutScreen.Part.TARGET.toggle();
              cfg.save();
              note("Цель " + on(cfg.hud));
            }
            case "fish" -> note("Рыбалка " + on(cfg.fish = !cfg.fish));
            case "eat" -> note("Еда " + on(cfg.eat = !cfg.eat));
            case "potion" -> note("Зелье " + on(cfg.potion = !cfg.potion));
            case "shift" -> note("Шифт " + on(cfg.shift = !cfg.shift));
            case "editor" -> c.gui.setScreen(new LayoutScreen(null));
            case "fps" -> {
              perf.toggle(c);
              note("FPS · " + perf.status());
            }
            case "sky" -> {
              cfg.customSky = false;
              cfg.sky = (cfg.sky + 1) % 5;
              cfg.save();
              note("Небо · " + Visuals.SKIES[cfg.sky]);
            }
            case "light" -> {
              cfg.light = (cfg.light + 1) % 5;
              cfg.save();
              note("Мир · " + Visuals.LIGHTS[cfg.light]);
            }
            case "swing" -> {
              cfg.swing = (cfg.swing + 1) % HandPose.STYLES.length;
              cfg.save();
              note(Visuals.SWINGS[cfg.swing]);
            }
            case "cross" -> {
              cfg.cross = (cfg.cross + 1) % 5;
              cfg.save();
              note("Прицел · " + Panel.SHAPES[cfg.cross]);
            }
            case "sprint" -> {
              cfg.sprint = !cfg.sprint;
              cfg.save();
              note("Автоспринт " + on(cfg.sprint));
            }
            case "trail" -> {
              cfg.trail = !cfg.trail;
              cfg.save();
              note("Световой след " + on(cfg.trail));
            }
            case "halo" -> {
              cfg.halo = !cfg.halo;
              cfg.save();
              note("Нимб " + on(cfg.halo));
            }
            case "rings" -> {
              cfg.rings = !cfg.rings;
              cfg.save();
              note("Круг прыжка " + on(cfg.rings));
            }
            case "ambient" -> {
              cfg.ambient = !cfg.ambient;
              cfg.save();
              note("Атмосфера " + on(cfg.ambient));
            }
            case "noFog" -> {
              cfg.noFog = !cfg.noFog;
              cfg.save();
              note("Убрать туман " + on(cfg.noFog));
            }
            case "noFire" -> {
              cfg.noFire = !cfg.noFire;
              cfg.save();
              note("Скрыть огонь " + on(cfg.noFire));
            }
            case "wave" -> {
              cfg.wave = !cfg.wave;
              cfg.save();
              note("Переливание HUD " + on(cfg.wave));
            }
            case "styled" -> {
              cfg.styled = !cfg.styled;
              cfg.save();
              note("Стиль хотбара " + on(cfg.styled));
            }
            case "markers" -> {
              cfg.markers = !cfg.markers;
              cfg.save();
              note("Навигация " + on(cfg.markers));
            }
            case "food" -> {
              LayoutScreen.Part.MEAL.toggle();
              cfg.save();
              note("Подсказки еды " + on(cfg.food));
            }
            case "events" -> {
              cfg.events = !cfg.events;
              cfg.save();
              note("Ивенты " + on(cfg.events));
            }
            case "timers" -> {
              cfg.timers = !cfg.timers;
              cfg.save();
              note("Таймеры " + on(cfg.timers));
            }
            case "meter" -> {
              cfg.meter = !cfg.meter;
              cfg.save();
              note("Счётчик FPS " + on(cfg.meter));
            }
            case "skin" -> {
              cfg.skin = !cfg.skin;
              cfg.save();
              note("Слои скина " + on(cfg.skin));
            }
            case "reconnect" -> {
              cfg.reconnect = !cfg.reconnect;
              cfg.save();
              note("Переподключение " + on(cfg.reconnect));
            }
            case "stop" -> {
              stop(c);
              cfg.save();
              note("Помощники и сканер выключены");
            }
          }
        }
    }
    actions.tick(c);
    if (c.isPaused()) return;
    Recall.tick(c);
    Views.cameraTick(c);
    Helpers.tick(c);
    Feedback.tick(c);
    Effects.tick(c);
    Aura.tick(c);
    survey.tick(c);
    nav.tick();
    hud.tick(c);
    perf.tick(c);
    if ((cfg.ambient || Feature.SEASON.on())
        && c.gui.screen() == null
        && ++ambientTick % (7 - cfg.density) == 0) ambient(c);
  }

  private static String on(boolean value) {
    return value ? "• вкл" : "• выкл";
  }

  private static void ambient(net.minecraft.client.Minecraft c) {
    var p = c.player;
    var random = world.getRandom();
    if (!world.canSeeSky(p.blockPosition()) || world.isRaining() || p.isUnderWater()) return;
    boolean night = world.isDarkOutside();
    double x = p.getX() + random.nextDouble() * 14 - 7,
        y = p.getY() + .25 + random.nextDouble() * 3,
        z = p.getZ() + random.nextDouble() * 14 - 7;
    world.addParticle(
        Feature.SEASON.on()
            ? switch (cfg.season) {
              case 1 -> net.minecraft.core.particles.ParticleTypes.FIREFLY;
              case 2 -> net.minecraft.core.particles.ParticleTypes.PALE_OAK_LEAVES;
              case 3 -> net.minecraft.core.particles.ParticleTypes.SNOWFLAKE;
              default -> net.minecraft.core.particles.ParticleTypes.CHERRY_LEAVES;
            }
            : night
                ? net.minecraft.core.particles.ParticleTypes.FIREFLY
                : net.minecraft.core.particles.ParticleTypes.CHERRY_LEAVES,
        x,
        y,
        z,
        0,
        .01,
        0);
    if (cfg.sounds && ambientTick % 420 == 0)
      p.playSound(
          night
              ? net.minecraft.sounds.SoundEvents.FIREFLY_BUSH_IDLE
              : net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
          night ? .28f : .16f,
          .86f + random.nextFloat() * .26f);
  }

  public static boolean hideFire() {
    return cfg != null && cfg.noFire;
  }

  public static float skinDepth() {
    return cfg.skinDepth * .1f;
  }

  public static boolean clothes() {
    return cfg != null && cfg.skin;
  }

  public static boolean clearAir() {
    if (cfg == null) return false;
    if (Feature.LAVA.on()
        && net.minecraft.client.Minecraft.getInstance().gameRenderer.mainCamera().getFluidInCamera()
            == net.minecraft.world.level.material.FogType.LAVA) return true;
    if (!cfg.noFog) return false;
    var c = net.minecraft.client.Minecraft.getInstance();
    if (cfg.onlyOverworld
        && (c.level == null || c.level.dimension() != net.minecraft.world.level.Level.OVERWORLD))
      return false;
    if (c.player == null
        || c.player.isMobilityRestricted()
        || c.player.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS)) return false;
    var state = c.gameRenderer.mainCamera().getFluidInCamera();
    return state == net.minecraft.world.level.material.FogType.NONE
        || state == net.minecraft.world.level.material.FogType.ATMOSPHERIC;
  }

  public static boolean using(net.minecraft.client.KeyMapping key) {
    if (cfg == null || (!cfg.potion && !cfg.eat)) return false;
    var c = net.minecraft.client.Minecraft.getInstance();
    return c.options != null && c.options.keyUse == key && actions.using(c);
  }

  public static boolean sprintNow() {
    if (cfg == null || !cfg.sprint) return false;
    var c = net.minecraft.client.Minecraft.getInstance();
    return c.player != null
        && c.player.isAlive()
        && c.gui.screen() == null
        && c.isWindowActive()
        && !c.player.isPassenger()
        && !c.player.isUsingItem()
        && (c.player.getAbilities().instabuild
            || c.player.getFoodData().getFoodLevel() >= cfg.sprintFood)
        && !c.player.isSpectator();
  }

  public static boolean shiftNow() {
    if (cfg == null || !cfg.shift) return false;
    var c = net.minecraft.client.Minecraft.getInstance();
    boolean afterHit =
        cfg.pose != 0
            && Helpers.crouch > 0
            && c.player != null
            && c.gui.screen() == null
            && c.isWindowActive()
            && !c.player.isSpectator()
            && !c.player.isPassenger();
    if (!afterHit && (cfg.pose == 1 || !Actions.shift(c))) return false;
    c.player.setSprinting(false);
    return true;
  }

  public static void cooldown(
      net.minecraft.world.item.ItemCooldowns manager,
      net.minecraft.resources.Identifier id,
      int ticks) {
    var c = net.minecraft.client.Minecraft.getInstance();
    if (c != null && c.isSameThread() && c.player != null && c.player.getCooldowns() == manager)
      hud.cooldown(id, ticks);
  }
}
