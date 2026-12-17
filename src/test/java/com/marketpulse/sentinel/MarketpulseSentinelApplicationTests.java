package com.marketpulse.sentinel;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
    properties = {
        "marketpulse.runtime.enabled=false"
    }
)
class MarketpulseSentinelApplicationTests {

    @Test
    void contextLoads() {
    }
}