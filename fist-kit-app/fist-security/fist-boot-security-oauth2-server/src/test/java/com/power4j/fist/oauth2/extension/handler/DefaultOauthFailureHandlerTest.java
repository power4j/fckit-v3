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

package com.power4j.fist.oauth2.extension.handler;

import com.power4j.fist.oauth2.extension.event.OauthFailureEvent;
import com.power4j.fist.support.spring.util.ApplicationContextHolder;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * @author Codex
 * @since 3.13
 */
class DefaultOauthFailureHandlerTest {

	@Test
	void shouldFallbackToExceptionMessageWhenOAuth2ErrorDescriptionIsBlank() throws Exception {
		DefaultOauthFailureHandler handler = new DefaultOauthFailureHandler();
		MockHttpServletRequest request = new MockHttpServletRequest();
		MockHttpServletResponse response = new MockHttpServletResponse();
		OAuth2AuthenticationException exception = new OAuth2AuthenticationException(new OAuth2Error("bad_credentials"),
				"认证模式已禁用");

		Assertions.assertDoesNotThrow(
				() -> ReflectionTestUtils.invokeMethod(handler, "writeErrorResponse", request, response, exception));
		Assertions.assertTrue(response.getContentAsString().contains("认证模式已禁用"));
	}

	@Test
	@SuppressWarnings("deprecation")
	void shouldPublishEventWithRequestSnapshot() throws Exception {
		ApplicationContext applicationContext = mock(ApplicationContext.class);
		ApplicationContextHolder holder = new ApplicationContextHolder();
		holder.setApplicationContext(applicationContext);
		try {
			DefaultOauthFailureHandler handler = new DefaultOauthFailureHandler();
			MockHttpServletRequest request = new MockHttpServletRequest();
			request.addParameter("grant_type", "password");
			request.addParameter("username", "alice");
			request.addHeader("X-Forwarded-For", "203.0.113.10");
			request.setRemoteAddr("10.0.0.10");
			MockHttpServletResponse response = new MockHttpServletResponse();
			OAuth2AuthenticationException exception = new OAuth2AuthenticationException(
					new OAuth2Error("invalid_grant"), "bad grant");

			handler.onAuthenticationFailure(request, response, exception);

			ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
			verify(applicationContext).publishEvent(captor.capture());
			OauthFailureEvent event = assertInstanceOf(OauthFailureEvent.class, captor.getValue());
			assertNotNull(event.getRequestSnapshot());
			assertEquals("203.0.113.10", event.getRequestSnapshot().getRemoteIp());
			assertEquals("10.0.0.10", event.getRequestSnapshot().getRemoteAddr());
			assertSame(request, event.getRequest());
			assertEquals("password", event.getGrantType());
			assertEquals("alice", event.getUsername());
			assertSame(exception, event.getException());
		}
		finally {
			holder.destroy();
		}
	}

}
