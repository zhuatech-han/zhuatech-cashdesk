// 知华科技 · https://www.zhuatech.cn/ · 商业授权微信 zhuatech / zhuatech2
package cn.zhuatech.cashdesk;

import static cn.zhuatech.cashdesk.Register.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class RegisterTest {
  @Test
  void halfUp() {
    assertEquals(1049, discounted(699, 3, 50));
  }

  @Test
  void wholeLine() {
    assertEquals(1, discounted(1, 2, 50));
  }

  @Test
  void exact() {
    for (int i = 1; i < 100; i++)
      for (int r = 50; r <= 100; r++) {
        long a = discounted(699, i, r), total = 0;
        for (int j = 0; j < i; j++) total += refund(a, i, j, 1);
        assertEquals(a, total);
      }
  }

  @Test
  void split() {
    assertEquals(350, refund(1049, 3, 2, 1));
  }

  @Test
  void over() {
    assertThrows(ResponseStatusException.class, () -> refund(100, 3, 2, Integer.MAX_VALUE));
  }

  @Test
  void invalidRate() {
    assertThrows(ResponseStatusException.class, () -> discounted(100, 1, 49));
  }

  @Test
  void invalidQty() {
    assertThrows(ResponseStatusException.class, () -> discounted(1, 100, 90));
  }

  @Test
  void max() {
    assertEquals(990000000, discounted(10000000, 99, 100));
  }
}
