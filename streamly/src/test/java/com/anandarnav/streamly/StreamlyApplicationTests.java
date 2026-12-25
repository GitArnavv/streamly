package com.anandarnav.streamly;

import com.anandarnav.streamly.repository.PostSearchRepository;
import com.anandarnav.streamly.repository.UserSearchRepository;
import com.anandarnav.streamly.service.SearchSync;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:streamly;DB_CLOSE_DELAY=-1",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop"
})
class StreamlyApplicationTests {

	@MockitoBean
	private SearchSync searchSync;

	@MockitoBean
	private PostSearchRepository postSearchRepository;

	@MockitoBean
	private UserSearchRepository userSearchRepository;

	@Test
	void contextLoads() {
	}

}
