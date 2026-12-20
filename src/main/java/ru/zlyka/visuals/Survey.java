package ru.zlyka.visuals;

import static ru.zlyka.visuals.ZL.cfg;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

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

  void unload(ClientWorld world, WorldChunk chunk) {
    if (world != MinecraftClient.getInstance().world) return;
    long key = chunk.getPos().toLong();
    if (cache.remove(key) != null) dirty = true;
    if (job != null && job.key == key) job = null;
  }

  private static WorldChunk get(ClientWorld w, long key) {
    return w.getChunkManager()
        .getChunk(ChunkPos.getPackedX(key), ChunkPos.getPackedZ(key), ChunkStatus.FULL, false);
  }

  private void refresh(MinecraftClient c) {
    var p = c.player.getBlockPos();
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
          long key = ChunkPos.toLong(cx + x, cz + z);
          if (get(c.world, key) != null) {
            live.add(key);
            queue.add(key);
          }
        }
    cache.keySet().retainAll(live);
    total = queue.size();
    dirty = true;
    clock = 0;
  }

  void tick(MinecraftClient c) {
    if (!cfg.scan) return;
    var pos = c.player.getBlockPos();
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
        WorldChunk chunk = get(c.world, key);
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
    final WorldChunk chunk;
    int section;
    final List<Logic.Point> spawners = new ArrayList<>();
    int moss, bricks, bars, books, frames, bells, beds, paths, obsidian, crying, rock, magma, gold;
    Logic.Point fort, village, portal;

    Job(long key, WorldChunk chunk) {
      this.key = key;
      this.chunk = chunk;
    }

    static boolean interesting(BlockState s) {
      Block b = s.getBlock();
      return (cfg.dungeons && (b == Blocks.SPAWNER || b == Blocks.MOSSY_COBBLESTONE))
          || (cfg.forts
              && (b == Blocks.END_PORTAL_FRAME
                  || b == Blocks.STONE_BRICKS
                  || b == Blocks.CRACKED_STONE_BRICKS
                  || b == Blocks.MOSSY_STONE_BRICKS
                  || b == Blocks.IRON_BARS
                  || b == Blocks.BOOKSHELF))
          || (cfg.villages && (b == Blocks.BELL || b instanceof BedBlock || b == Blocks.DIRT_PATH))
          || (cfg.portals
              && (b == Blocks.OBSIDIAN
                  || b == Blocks.CRYING_OBSIDIAN
                  || b == Blocks.NETHERRACK
                  || b == Blocks.MAGMA_BLOCK
                  || b == Blocks.GOLD_BLOCK));
    }

    boolean step() {
      ChunkSection[] sections = chunk.getSectionArray();
      ChunkSection part = sections[section];
      int y0 = chunk.getBottomY() + section * 16;
      int x0 = ChunkPos.getPackedX(key) * 16, z0 = ChunkPos.getPackedZ(key) * 16;
      section++;
      if (!part.isEmpty() && part.hasAny(Job::interesting)) {
        for (int y = 0; y < 16; y++)
          for (int z = 0; z < 16; z++)
            for (int x = 0; x < 16; x++) {
              Block b = part.getBlockState(x, y, z).getBlock();
              if (b == Blocks.SPAWNER && spawners.size() < 32)
                spawners.add(new Logic.Point(x0 + x, y0 + y, z0 + z));
              else if (b == Blocks.MOSSY_COBBLESTONE) moss++;
              else if (b == Blocks.END_PORTAL_FRAME) {
                frames++;
                fort = new Logic.Point(x0 + x, y0 + y, z0 + z);
              } else if (b == Blocks.STONE_BRICKS
                  || b == Blocks.MOSSY_STONE_BRICKS
                  || b == Blocks.CRACKED_STONE_BRICKS) {
                if (++bricks == 12 && fort == null) fort = new Logic.Point(x0 + x, y0 + y, z0 + z);
              } else if (b == Blocks.IRON_BARS) bars++;
              else if (b == Blocks.BOOKSHELF) books++;
              else if (b == Blocks.BELL) {
                bells++;
                village = new Logic.Point(x0 + x, y0 + y, z0 + z);
              } else if (b instanceof BedBlock) {
                beds++;
                if (village == null) village = new Logic.Point(x0 + x, y0 + y, z0 + z);
              } else if (b == Blocks.DIRT_PATH) paths++;
              else if (b == Blocks.OBSIDIAN || b == Blocks.CRYING_OBSIDIAN) {
                if (b == Blocks.OBSIDIAN) obsidian++;
                else crying++;
                if (portal == null) portal = new Logic.Point(x0 + x, y0 + y, z0 + z);
              } else if (b == Blocks.NETHERRACK) rock++;
              else if (b == Blocks.MAGMA_BLOCK) magma++;
              else if (b == Blocks.GOLD_BLOCK) gold++;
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
