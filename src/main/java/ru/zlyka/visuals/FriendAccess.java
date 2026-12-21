package ru.zlyka.visuals;

import java.util.*;

/** Server-thread state. No grants are persisted or inferred from the viewer's friend list. */
final class FriendAccess {
  private final Map<UUID, Map<UUID, Integer>> grants = new HashMap<>();

  void clear() {
    grants.clear();
  }

  void forget(UUID id) {
    grants.remove(id);
    for (var m : grants.values()) m.remove(id);
  }

  void revoke(UUID self, UUID other) {
    var m = grants.get(self);
    if (m != null) m.remove(other);
  }

  boolean update(UUID self, UUID other, int tick, boolean viewing) {
    if (self.equals(other)) return false;
    var own = grants.computeIfAbsent(self, k -> new HashMap<>());
    var prior = own.get(other);
    if (prior != null && tick - prior < 8) return false;
    own.put(other, tick);
    Integer expiry = grants.getOrDefault(other, Map.of()).get(self);
    return viewing && expiry != null && tick - expiry <= 25;
  }
}
