package ru.zlyka.visuals;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class FriendAccessTest {
  final FriendAccess access = new FriendAccess();
  final UUID a = UUID.randomUUID(), b = UUID.randomUUID(), stranger = UUID.randomUUID();

  @Test
  void onlyMutualSharingWhileViewing() {
    assertFalse(access.update(a, b, 1, true));
    assertFalse(access.update(b, a, 2, false));
    assertTrue(access.update(a, b, 11, true));
    assertFalse(access.update(stranger, b, 12, true));
    assertFalse(access.update(a, a, 12, true));
  }

  @Test
  void expiresAndRateLimits() {
    access.update(b, a, 0, false);
    assertTrue(access.update(a, b, 10, true));
    assertFalse(access.update(a, b, 12, true));
    assertTrue(access.update(a, b, 20, true));
    assertFalse(access.update(a, b, 30, true));
  }

  @Test
  void revokeAndDisconnectInvalidateAccess() {
    access.update(a, b, 0, true);
    access.revoke(a, b);
    assertFalse(access.update(b, a, 1, true));
    assertTrue(access.update(a, b, 12, true));
    access.forget(b);
    assertFalse(access.update(a, b, 13, true));
    access.clear();
    assertFalse(access.update(b, a, 14, true));
  }
}
