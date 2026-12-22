package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.cfg;

import java.util.*;

/** Reads only chunks already present on the client thread. No chunk requests or generation. */
final class Survey {
  private final Map<Long, List<Mark>> cache = new HashMap<>();
  private final ArrayDeque<Long> queue = new ArrayDeque<>();
  private final List<Mark> ordered = new ArrayList<>();
  private Job job;
  private int clock, total, cx, cz;
  private boolean dirty;

  List<Mark> results() {
    return ordered;
  }

  int done() {
    return Math.max(0, total - queue.size() - (job != null ? 1 : 0));
  }

  String status() {
    return cfg.scan ? done() + "/" + total : "Выкл";
  }

  void clear() {
    cache.clear();
    queue.clear();
    ordered.clear();
    job = null;
    clock = total = 0;
    dirty = false;
  }

  void unload(
      net.minecraft.client.multiplayer.ClientLevel world,
      net.minecraft.world.level.chunk.LevelChunk chunk) {
    if (world != net.minecraft.client.Minecraft.getInstance().level) return;
    long key = chunk.getPos().pack();
    if (cache.remove(key) != null) dirty = true;
    if (job != null && job.key == key) job = null;
  }

  private static net.minecraft.world.level.chunk.LevelChunk get(
      net.minecraft.client.multiplayer.ClientLevel w, long key) {
    return w.getChunkSource()
        .getChunk(
            net.minecraft.world.level.ChunkPos.getX(key),
            net.minecraft.world.level.ChunkPos.getZ(key),
            net.minecraft.world.level.chunk.status.ChunkStatus.FULL,
            false);
  }

  private void refresh(net.minecraft.client.Minecraft c) {
    var p = c.player.blockPosition();
    cx = p.getX() >> 4;
    cz = p.getZ() >> 4;
    queue.clear();
    job = null;
    int r = cfg.radius;
    Set<Long> live = new HashSet<>();
    for (int ring = 0; ring <= r; ring++)
      for (int x = -ring; x <= ring; x++)
        for (int z = -ring; z <= ring; z++) {
          if (Math.max(Math.abs(x), Math.abs(z)) != ring) continue;
          long key = net.minecraft.world.level.ChunkPos.pack(cx + x, cz + z);
          if (get(c.level, key) != null) {
            live.add(key);
            queue.add(key);
          }
        }
    cache.keySet().retainAll(live);
    total = queue.size();
    dirty = true;
    clock = 0;
  }

  void tick(net.minecraft.client.Minecraft c) {
    if (!cfg.scan) return;
    var pos = c.player.blockPosition();
    boolean moved = (pos.getX() >> 4) != cx || (pos.getZ() >> 4) != cz;
    if ((queue.isEmpty() && job == null && (clock == 0 || clock >= 260 || (moved && clock >= 25)))
        || Math.abs((pos.getX() >> 4) - cx) > cfg.radius
        || Math.abs((pos.getZ() >> 4) - cz) > cfg.radius) refresh(c);
    clock++;
    long until = System.nanoTime() + 950000L;
    for (int work = 0; work < 24; work++) {
      if (job == null) {
        if (queue.isEmpty()) break;
        long key = queue.remove();
        net.minecraft.world.level.chunk.LevelChunk chunk = get(c.level, key);
        if (chunk == null) {
          cache.remove(key);
          dirty = true;
          continue;
        }
        job = new Job(key, chunk);
      }
      if (job.step()) {
        List<Mark> hits = job.collect();
        if (!hits.isEmpty()) cache.put(job.key, hits);
        else cache.remove(job.key);
        job = null;
        dirty = true;
      }
      if (System.nanoTime() >= until) break;
    }
    if ((dirty && (clock % 5 == 0 || queue.isEmpty())) || clock % 20 == 0) {
      ordered.clear();
      cache.values().forEach(ordered::addAll);
      ordered.sort(
          Comparator.comparingDouble(m -> m.point().sq(pos.getX(), pos.getY(), pos.getZ())));
      dirty = false;
    }
  }

  private static final class Job {
    final long key;
    final net.minecraft.world.level.chunk.LevelChunk chunk;
    int section;
    final List<Logic.Point> spawners = new ArrayList<>();
    int moss, bricks, bars, books, frames, bells, beds, paths, obsidian, crying, rock, magma, gold;
    Logic.Point fort, village, portal;

    Job(long key, net.minecraft.world.level.chunk.LevelChunk chunk) {
      this.key = key;
      this.chunk = chunk;
    }

    static boolean interesting(net.minecraft.world.level.block.state.BlockState s) {
      net.minecraft.world.level.block.Block b = s.getBlock();
      return (cfg.dungeons
              && (b == net.minecraft.world.level.block.Blocks.SPAWNER
                  || b == net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE))
          || (cfg.forts
              && (b == net.minecraft.world.level.block.Blocks.END_PORTAL_FRAME
                  || b == net.minecraft.world.level.block.Blocks.STONE_BRICKS
                  || b == net.minecraft.world.level.block.Blocks.CRACKED_STONE_BRICKS
                  || b == net.minecraft.world.level.block.Blocks.MOSSY_STONE_BRICKS
                  || b == net.minecraft.world.level.block.Blocks.IRON_BARS
                  || b == net.minecraft.world.level.block.Blocks.BOOKSHELF))
          || (cfg.villages
              && (b == net.minecraft.world.level.block.Blocks.BELL
                  || b instanceof net.minecraft.world.level.block.BedBlock
                  || b == net.minecraft.world.level.block.Blocks.DIRT_PATH))
          || (cfg.portals
              && (b == net.minecraft.world.level.block.Blocks.OBSIDIAN
                  || b == net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN
                  || b == net.minecraft.world.level.block.Blocks.NETHERRACK
                  || b == net.minecraft.world.level.block.Blocks.MAGMA_BLOCK
                  || b == net.minecraft.world.level.block.Blocks.GOLD_BLOCK));
    }

    boolean step() {
      net.minecraft.world.level.chunk.LevelChunkSection[] sections = chunk.getSections();
      net.minecraft.world.level.chunk.LevelChunkSection part = sections[section];
      int y0 = chunk.getMinY() + section * 16;
      int x0 = net.minecraft.world.level.ChunkPos.getX(key) * 16,
          z0 = net.minecraft.world.level.ChunkPos.getZ(key) * 16;
      section++;
      if (!part.hasOnlyAir() && part.maybeHas(Job::interesting)) {
        for (int y = 0; y < 16; y++)
          for (int z = 0; z < 16; z++)
            for (int x = 0; x < 16; x++) {
              net.minecraft.world.level.block.Block b = part.getBlockState(x, y, z).getBlock();
              if (b == net.minecraft.world.level.block.Blocks.SPAWNER && spawners.size() < 32)
                spawners.add(new Logic.Point(x0 + x, y0 + y, z0 + z));
              else if (b == net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE) moss++;
              else if (b == net.minecraft.world.level.block.Blocks.END_PORTAL_FRAME) {
                frames++;
                fort = new Logic.Point(x0 + x, y0 + y, z0 + z);
              } else if (b == net.minecraft.world.level.block.Blocks.STONE_BRICKS
                  || b == net.minecraft.world.level.block.Blocks.MOSSY_STONE_BRICKS
                  || b == net.minecraft.world.level.block.Blocks.CRACKED_STONE_BRICKS) {
                if (++bricks == 12 && fort == null) fort = new Logic.Point(x0 + x, y0 + y, z0 + z);
              } else if (b == net.minecraft.world.level.block.Blocks.IRON_BARS) bars++;
              else if (b == net.minecraft.world.level.block.Blocks.BOOKSHELF) books++;
              else if (b == net.minecraft.world.level.block.Blocks.BELL) {
                bells++;
                village = new Logic.Point(x0 + x, y0 + y, z0 + z);
              } else if (b instanceof net.minecraft.world.level.block.BedBlock) {
                beds++;
                if (village == null) village = new Logic.Point(x0 + x, y0 + y, z0 + z);
              } else if (b == net.minecraft.world.level.block.Blocks.DIRT_PATH) paths++;
              else if (b == net.minecraft.world.level.block.Blocks.OBSIDIAN
                  || b == net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN) {
                if (b == net.minecraft.world.level.block.Blocks.OBSIDIAN) obsidian++;
                else crying++;
                if (portal == null) portal = new Logic.Point(x0 + x, y0 + y, z0 + z);
              } else if (b == net.minecraft.world.level.block.Blocks.NETHERRACK) rock++;
              else if (b == net.minecraft.world.level.block.Blocks.MAGMA_BLOCK) magma++;
              else if (b == net.minecraft.world.level.block.Blocks.GOLD_BLOCK) gold++;
            }
      }
      return section >= sections.length;
    }

    List<Mark> collect() {
      List<Mark> list = new ArrayList<>();
      String key = ZL.place;
      if (cfg.dungeons)
        for (var point : spawners)
          list.add(new Mark(key, moss >= 6 ? "Спавнер • данж?" : "Спавнер", point));
      if (cfg.forts
          && fort != null
          && Logic.signature(frames, bricks, bars, books, 0, 0, 0, 0, 0, 0, 0, 0) != null)
        list.add(new Mark(key, frames > 0 ? "Рамка Энда" : "Крепость?", fort));
      if (cfg.villages
          && village != null
          && Logic.signature(0, 0, 0, 0, bells, beds, paths, 0, 0, 0, 0, 0) != null)
        list.add(new Mark(key, "Деревня?", village));
      if (cfg.portals
          && portal != null
          && Logic.signature(0, 0, 0, 0, 0, 0, 0, obsidian, crying, rock, magma, gold) != null)
        list.add(new Mark(key, "Руины портала?", portal));
      return list;
    }
  }
}
