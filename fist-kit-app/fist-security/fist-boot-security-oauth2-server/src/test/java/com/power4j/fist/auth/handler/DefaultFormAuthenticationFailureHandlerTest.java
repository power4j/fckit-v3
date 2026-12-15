/*
 * Copyright 2026. ChenJun (power4j@outlook.com & https://github.com/John-Chan)
 *
 * Licensed under the GNU LESSER GENERAL PUBLIC LICENSE 3.0;
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * http://www.gnu.org/licenses/lgpl.html
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.power4j.fist.auth.handler;

import com.power4j.fist.auth.event.AuthFailureEvent;
import com.power4j.fist.support.spring.util.ApplicationContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * @author CJ (power4j@outlook.com)
 * @since 3.16
 */
class DefaultFormAuthenticationFailureHandlerTest {

	private ApplicationContext applicationContext;

	private ApplicationContextHolder applicationContextHolder;

	@BeforeEach
	void setUp() {
		applicationContext = mock(ApplicationContext.class);
		applicationContextHolder = new ApplicationContextHolder();
		applicationContextHolder.setApplicationContext(applicationContext);
	}

	@AfterEach
	void tearDown() {
		applicationContextHolder.destroy();
	}

	@Test
	@SuppressWarnings("deprecation")
	void shouldPublishEventWithRequestSnapshot() throws Exception {
		DefaultFormAuthenticationFailureHandler handler = new DefaultFormAuthenticationFailureHandler();
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("username", "alice");
		request.addHeader("X-Forwarded-For", "203.0.113.7");
		request.setRemoteAddr("10.0.0.8");
		MockHttpServletResponse response = new MockHttpServletResponse();
		AuthenticationException exception = new BadCredentialsException("bad credentials");

		handler.onAuthenticationFailure(request, response, exception);

		ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
		verify(applicationContext).publishEvent(captor.capture());
		AuthFailureEvent event = assertInstanceOf(AuthFailureEvent.class, captor.getValue());
		assertNotNull(event.getRequestSnapshot());
		assertEquals("203.0.113.7", event.getRequestSnapshot().getRemoteIp());
		assertEquals("10.0.0.8", event.getRequestSnapshot().getRemoteAddr());
		assertSame(request, event.getRequest());
		assertEquals("alice", event.getUsername());
		assertSame(exception, event.getException());
	}

}
