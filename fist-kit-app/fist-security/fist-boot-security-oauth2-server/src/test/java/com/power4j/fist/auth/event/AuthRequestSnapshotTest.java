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

package com.power4j.fist.auth.event;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

/**
 * @author CJ (power4j@outlook.com)
 * @since 3.16
 */
class AuthRequestSnapshotTest {

	@Test
	void shouldCaptureFullRequestSnapshot() throws Exception {
		MockHttpServletRequest raw = new MockHttpServletRequest();
		raw.setMethod("POST");
		raw.setRequestURI("/api/oauth2/token");
		raw.setContextPath("/api");
		raw.setServletPath("/oauth2");
		raw.setPathInfo("/token");
		raw.setQueryString("grant_type=password&scope=read");
		raw.setProtocol("HTTP/1.1");
		raw.setScheme("https");
		raw.setSecure(true);
		raw.setServerName("auth.example.com");
		raw.setServerPort(8443);
		raw.setRemoteAddr("10.0.0.5");
		raw.setRemotePort(54321);
		raw.setLocalAddr("10.0.0.2");
		raw.setLocalPort(8443);
		raw.addHeader("X-Forwarded-For", "203.0.113.9, 10.0.0.1");
		raw.addHeader("X-Multi", "one");
		raw.addHeader("X-Multi", "two");
		raw.addParameter("username", "alice", "bob");
		raw.addParameter("grant_type", "password");
		Cookie cookie = new Cookie("SESSION", "abc");
		cookie.setDomain("example.com");
		cookie.setPath("/");
		cookie.setMaxAge(3600);
		cookie.setSecure(true);
		cookie.setHttpOnly(true);
		raw.setCookies(cookie);
		raw.setContentType("application/x-www-form-urlencoded");
		raw.setCharacterEncoding("UTF-8");
		raw.setContent("abcde".getBytes(StandardCharsets.UTF_8));
		raw.setPreferredLocales(List.of(Locale.US, Locale.SIMPLIFIED_CHINESE));
		raw.setRequestedSessionId("sess-123");
		raw.setAuthType("FORM");
		raw.setRemoteUser("alice");
		MockHttpServletRequest request = spy(raw);

		AuthRequestSnapshot snapshot = AuthRequestSnapshot.from(request);

		assertEquals("POST", snapshot.getMethod());
		assertEquals("/api/oauth2/token", snapshot.getRequestUri());
		assertEquals("/api", snapshot.getContextPath());
		assertEquals("/oauth2", snapshot.getServletPath());
		assertEquals("/token", snapshot.getPathInfo());
		assertEquals("grant_type=password&scope=read", snapshot.getQueryString());
		assertEquals("HTTP/1.1", snapshot.getProtocol());
		assertEquals("https", snapshot.getScheme());
		assertTrue(snapshot.isSecure());
		assertEquals("auth.example.com", snapshot.getServerName());
		assertEquals(8443, snapshot.getServerPort());
		assertEquals("10.0.0.5", snapshot.getRemoteAddr());
		assertEquals("203.0.113.9", snapshot.getRemoteIp());
		assertEquals(54321, snapshot.getRemotePort());
		assertEquals("10.0.0.2", snapshot.getLocalAddr());
		assertEquals(8443, snapshot.getLocalPort());
		assertEquals("one", snapshot.getHeader("x-multi").orElse(null));
		assertEquals(List.of("one", "two"), snapshot.getHeaderValues("X-MULTI"));
		assertEquals("alice", snapshot.getParameter("username").orElse(null));
		assertEquals(List.of("alice", "bob"), snapshot.getParameterValues("username"));
		assertEquals(1, snapshot.getCookies().size());
		AuthRequestSnapshot.CookieSnapshot cookieSnapshot = snapshot.getCookies().get(0);
		assertEquals("SESSION", cookieSnapshot.getName());
		assertEquals("abc", cookieSnapshot.getValue());
		assertEquals("example.com", cookieSnapshot.getDomain());
		assertEquals("/", cookieSnapshot.getPath());
		assertEquals(3600, cookieSnapshot.getMaxAge());
		assertTrue(cookieSnapshot.isSecure());
		assertTrue(cookieSnapshot.isHttpOnly());
		assertEquals(0, cookieSnapshot.getVersion());
		assertEquals("application/x-www-form-urlencoded", snapshot.getContentType());
		assertEquals("UTF-8", snapshot.getCharacterEncoding());
		assertEquals(5L, snapshot.getContentLength());
		assertEquals(List.of(Locale.US, Locale.SIMPLIFIED_CHINESE), snapshot.getLocales());
		assertEquals("sess-123", snapshot.getRequestedSessionId());
		assertEquals("FORM", snapshot.getAuthType());
		assertEquals("alice", snapshot.getRemoteUser());

		verify(request, never()).getRemoteHost();
		verify(request, never()).getLocalName();
		verify(request, never()).getSession();
		verify(request, never()).getSession(anyBoolean());
		verify(request, never()).getInputStream();
		verify(request, never()).getReader();
		verify(request, never()).getParts();
	}

	@Test
	void shouldFallbackToRemoteAddrWhenForwardedHeaderMissing() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setRemoteAddr("10.0.0.5");

		AuthRequestSnapshot snapshot = AuthRequestSnapshot.from(request);

		assertEquals("10.0.0.5", snapshot.getRemoteAddr());
		assertEquals("10.0.0.5", snapshot.getRemoteIp());
	}

	@Test
	void shouldNotReflectChangesToOriginalRequest() {
		MockHttpServletRequest request = spy(new MockHttpServletRequest());
		request.setParameter("username", "alice");
		request.addHeader("X-Test", "one");

		AuthRequestSnapshot snapshot = AuthRequestSnapshot.from(request);
		request.setParameter("username", "mallory");
		request.addHeader("X-Test", "two");

		assertEquals("alice", snapshot.getParameter("username").orElse(null));
		assertEquals(List.of("one"), snapshot.getHeaderValues("X-Test"));
	}

	@Test
	void shouldExposeImmutableCollections() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("username", "alice");
		request.addHeader("X-Test", "one");
		request.setCookies(new Cookie("SESSION", "abc"));

		AuthRequestSnapshot snapshot = AuthRequestSnapshot.from(request);

		assertThrows(UnsupportedOperationException.class, () -> snapshot.getHeaders().put("X-New", List.of("v")));
		assertThrows(UnsupportedOperationException.class, () -> snapshot.getHeaders().get("X-Test").add("two"));
		assertThrows(UnsupportedOperationException.class, () -> snapshot.getHeaderValues("X-Test").add("two"));
		assertThrows(UnsupportedOperationException.class, () -> snapshot.getParameters().put("other", List.of("v")));
		assertThrows(UnsupportedOperationException.class, () -> snapshot.getParameters().get("username").add("bob"));
		assertThrows(UnsupportedOperationException.class, () -> snapshot.getParameterValues("username").add("bob"));
		assertThrows(UnsupportedOperationException.class, () -> snapshot.getCookies().add(null));
		assertThrows(UnsupportedOperationException.class, () -> snapshot.getLocales().add(Locale.FRANCE));
	}

	@Test
	void shouldNotHoldHttpServletRequestField() {
		for (Field field : AuthRequestSnapshot.class.getDeclaredFields()) {
			assertFalse(HttpServletRequest.class.isAssignableFrom(field.getType()),
					"Field must not hold HttpServletRequest: " + field.getName());
		}
	}

	@Test
	void shouldCreateEmptyAndAddressOnlySnapshots() {
		AuthRequestSnapshot empty = AuthRequestSnapshot.empty();
		assertTrue(empty.getHeaders().isEmpty());
		assertTrue(empty.getParameters().isEmpty());
		assertTrue(empty.getCookies().isEmpty());
		assertTrue(empty.getHeader("any").isEmpty());
		assertTrue(empty.getParameter("any").isEmpty());

		AuthRequestSnapshot addressOnly = AuthRequestSnapshot.of("203.0.113.1", "10.0.0.1");
		assertEquals("203.0.113.1", addressOnly.getRemoteIp());
		assertEquals("10.0.0.1", addressOnly.getRemoteAddr());
	}

}
