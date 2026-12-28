package com.cartmind;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@Disabled("Needs a database; enable when Testcontainers is added")
class BackendApplicationTests {

	@Test
	void contextLoads() {
	}
}
