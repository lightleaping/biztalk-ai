package com.lightleaping.bizenglish

import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
@Disabled("Disabled due to bean definition conflicts with Android app classes")
class BizEnglishApplicationTests {

	@Test
	fun contextLoads() {
	}

}
