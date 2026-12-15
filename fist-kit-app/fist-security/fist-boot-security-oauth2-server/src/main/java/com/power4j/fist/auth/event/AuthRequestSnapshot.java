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

import com.power4j.fist.support.spring.web.servlet.util.HttpServletRequestUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * 认证请求的只读快照。
 * <p>
 * 快照仅提取请求的只读元数据，不读取请求体，不访问 {@link jakarta.servlet.http.HttpSession} 对象，不执行 DNS
 * 解析或任何阻塞操作。因此可以在请求线程创建后交由异步监听器安全读取，不再依赖可能已被容器回收的 {@link HttpServletRequest}。
 * <p>
 * {@link #from(HttpServletRequest)} 只能在请求线程中调用。
 *
 * @author CJ (power4j@outlook.com)
 * @since 3.16
 */
@Slf4j
@Getter
public final class AuthRequestSnapshot {

	@Nullable
	private final String method;

	@Nullable
	private final String requestUri;

	@Nullable
	private final String contextPath;

	@Nullable
	private final String servletPath;

	@Nullable
	private final String pathInfo;

	@Nullable
	private final String queryString;

	@Nullable
	private final String protocol;

	@Nullable
	private final String scheme;

	private final boolean secure;

	@Nullable
	private final String serverName;

	private final int serverPort;

	@Nullable
	private final String remoteAddr;

	@Nullable
	private final String remoteIp;

	private final int remotePort;

	@Nullable
	private final String localAddr;

	private final int localPort;

	private final Map<String, List<String>> headers;

	private final Map<String, List<String>> parameters;

	private final List<CookieSnapshot> cookies;

	@Nullable
	private final String contentType;

	@Nullable
	private final String characterEncoding;

	private final long contentLength;

	private final List<Locale> locales;

	@Nullable
	private final String requestedSessionId;

	@Nullable
	private final String authType;

	@Nullable
	private final String remoteUser;

	private AuthRequestSnapshot(@Nullable String method, @Nullable String requestUri, @Nullable String contextPath,
			@Nullable String servletPath, @Nullable String pathInfo, @Nullable String queryString,
			@Nullable String protocol, @Nullable String scheme, boolean secure, @Nullable String serverName,
			int serverPort, @Nullable String remoteAddr, @Nullable String remoteIp, int remotePort,
			@Nullable String localAddr, int localPort, Map<String, List<String>> headers,
			Map<String, List<String>> parameters, List<CookieSnapshot> cookies, @Nullable String contentType,
			@Nullable String characterEncoding, long contentLength, List<Locale> locales,
			@Nullable String requestedSessionId, @Nullable String authType, @Nullable String remoteUser) {
		this.method = method;
		this.requestUri = requestUri;
		this.contextPath = contextPath;
		this.servletPath = servletPath;
		this.pathInfo = pathInfo;
		this.queryString = queryString;
		this.protocol = protocol;
		this.scheme = scheme;
		this.secure = secure;
		this.serverName = serverName;
		this.serverPort = serverPort;
		this.remoteAddr = remoteAddr;
		this.remoteIp = remoteIp;
		this.remotePort = remotePort;
		this.localAddr = localAddr;
		this.localPort = localPort;
		this.headers = headers;
		this.parameters = parameters;
		this.cookies = cookies;
		this.contentType = contentType;
		this.characterEncoding = characterEncoding;
		this.contentLength = contentLength;
		this.locales = locales;
		this.requestedSessionId = requestedSessionId;
		this.authType = authType;
		this.remoteUser = remoteUser;
	}

	/**
	 * 在当前请求线程中创建请求快照。仅调用轻量的本地读取方法，不触发 DNS 解析、会话存储访问、阻塞 IO 或请求体读取。发生异常时返回
	 * {@link #empty()}，不向认证主流程抛出异常。
	 * @param request 当前请求
	 * @return 请求快照，失败或请求为 {@code null} 时返回空快照
	 */
	public static AuthRequestSnapshot from(HttpServletRequest request) {
		if (request == null) {
			return empty();
		}
		try {
			String remoteAddr = request.getRemoteAddr();
			String remoteIp = HttpServletRequestUtil.getRemoteIp(request).orElse(remoteAddr);

			Map<String, List<String>> headers = snapshotHeaders(request);
			Map<String, List<String>> parameters = snapshotParameters(request);
			List<CookieSnapshot> cookies = snapshotCookies(request);
			List<Locale> locales = snapshotLocales(request);

			return new AuthRequestSnapshot(request.getMethod(), request.getRequestURI(), request.getContextPath(),
					request.getServletPath(), request.getPathInfo(), request.getQueryString(), request.getProtocol(),
					request.getScheme(), request.isSecure(), request.getServerName(), request.getServerPort(),
					remoteAddr, remoteIp, request.getRemotePort(), request.getLocalAddr(), request.getLocalPort(),
					headers, parameters, cookies, request.getContentType(), request.getCharacterEncoding(),
					request.getContentLengthLong(), locales, request.getRequestedSessionId(), request.getAuthType(),
					request.getRemoteUser());
		}
		catch (RuntimeException ex) {
			log.warn("Failed to capture authentication request snapshot: {}", ex.getLocalizedMessage(), ex);
			return empty();
		}
	}

	/**
	 * 创建仅包含客户端地址信息的快照。
	 * @param remoteIp 解析后的客户端 IP
	 * @param remoteAddr 连接对端地址
	 * @return 请求快照
	 */
	public static AuthRequestSnapshot of(@Nullable String remoteIp, @Nullable String remoteAddr) {
		return new AuthRequestSnapshot(null, null, null, null, null, null, null, null, false, null, -1, remoteAddr,
				remoteIp, -1, null, -1, Collections.emptyMap(), Collections.emptyMap(), Collections.emptyList(), null,
				null, -1L, Collections.emptyList(), null, null, null);
	}

	/**
	 * 创建空快照。
	 * @return 空快照
	 */
	public static AuthRequestSnapshot empty() {
		return of(null, null);
	}

	/**
	 * 获取请求头首个值，名称大小写不敏感。
	 * @param name 请求头名称
	 * @return 首个值
	 */
	public Optional<String> getHeader(String name) {
		List<String> values = getHeaderValues(name);
		return values.isEmpty() ? Optional.empty() : Optional.ofNullable(values.get(0));
	}

	/**
	 * 获取请求头全部值，名称大小写不敏感。
	 * @param name 请求头名称
	 * @return 不可变的值列表，不存在时返回空列表
	 */
	public List<String> getHeaderValues(String name) {
		if (name == null) {
			return Collections.emptyList();
		}
		List<String> values = headers.get(name);
		return values == null ? Collections.emptyList() : values;
	}

	/**
	 * 获取请求参数首个值，名称大小写敏感。
	 * @param name 参数名称
	 * @return 首个值
	 */
	public Optional<String> getParameter(String name) {
		List<String> values = getParameterValues(name);
		return values.isEmpty() ? Optional.empty() : Optional.ofNullable(values.get(0));
	}

	/**
	 * 获取请求参数全部值，名称大小写敏感。
	 * @param name 参数名称
	 * @return 不可变的值列表，不存在时返回空列表
	 */
	public List<String> getParameterValues(String name) {
		if (name == null) {
			return Collections.emptyList();
		}
		List<String> values = parameters.get(name);
		return values == null ? Collections.emptyList() : values;
	}

	private static Map<String, List<String>> snapshotHeaders(HttpServletRequest request) {
		Map<String, List<String>> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
		Enumeration<String> names = request.getHeaderNames();
		if (names != null) {
			while (names.hasMoreElements()) {
				String name = names.nextElement();
				if (name == null) {
					continue;
				}
				List<String> values = headers.computeIfAbsent(name, key -> new ArrayList<>());
				Enumeration<String> headerValues = request.getHeaders(name);
				if (headerValues != null) {
					while (headerValues.hasMoreElements()) {
						values.add(headerValues.nextElement());
					}
				}
			}
		}
		Map<String, List<String>> result = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
		headers.forEach((name, values) -> result.put(name, immutableList(values)));
		return Collections.unmodifiableMap(result);
	}

	private static Map<String, List<String>> snapshotParameters(HttpServletRequest request) {
		Map<String, List<String>> parameters = new LinkedHashMap<>();
		Map<String, String[]> parameterMap = request.getParameterMap();
		if (parameterMap != null) {
			parameterMap.forEach((name, values) -> {
				if (name == null) {
					return;
				}
				if (values == null) {
					parameters.put(name, Collections.emptyList());
				}
				else {
					List<String> copied = new ArrayList<>(values.length);
					Collections.addAll(copied, values);
					parameters.put(name, immutableList(copied));
				}
			});
		}
		return Collections.unmodifiableMap(parameters);
	}

	private static List<CookieSnapshot> snapshotCookies(HttpServletRequest request) {
		Cookie[] rawCookies = request.getCookies();
		if (rawCookies == null || rawCookies.length == 0) {
			return Collections.emptyList();
		}
		List<CookieSnapshot> cookies = new ArrayList<>(rawCookies.length);
		for (Cookie cookie : rawCookies) {
			if (cookie != null) {
				cookies.add(CookieSnapshot.from(cookie));
			}
		}
		return immutableList(cookies);
	}

	private static List<Locale> snapshotLocales(HttpServletRequest request) {
		Enumeration<Locale> rawLocales = request.getLocales();
		if (rawLocales == null) {
			return Collections.emptyList();
		}
		List<Locale> locales = new ArrayList<>();
		while (rawLocales.hasMoreElements()) {
			Locale locale = rawLocales.nextElement();
			if (locale != null) {
				locales.add(locale);
			}
		}
		return immutableList(locales);
	}

	private static <T> List<T> immutableList(List<T> source) {
		if (source.isEmpty()) {
			return Collections.emptyList();
		}
		return Collections.unmodifiableList(new ArrayList<>(source));
	}

	/**
	 * Cookie 只读快照。
	 *
	 * @author CJ (power4j@outlook.com)
	 * @since 3.16
	 */
	@Getter
	public static final class CookieSnapshot {

		private final String name;

		@Nullable
		private final String value;

		@Nullable
		private final String domain;

		@Nullable
		private final String path;

		private final int maxAge;

		private final boolean secure;

		private final boolean httpOnly;

		private final int version;

		private CookieSnapshot(String name, @Nullable String value, @Nullable String domain, @Nullable String path,
				int maxAge, boolean secure, boolean httpOnly, int version) {
			this.name = name;
			this.value = value;
			this.domain = domain;
			this.path = path;
			this.maxAge = maxAge;
			this.secure = secure;
			this.httpOnly = httpOnly;
			this.version = version;
		}

		/**
		 * 从原始 Cookie 创建快照。
		 * @param cookie 原始 Cookie
		 * @return Cookie 快照
		 */
		public static CookieSnapshot from(Cookie cookie) {
			Objects.requireNonNull(cookie, "cookie");
			return new CookieSnapshot(cookie.getName(), cookie.getValue(), cookie.getDomain(), cookie.getPath(),
					cookie.getMaxAge(), cookie.getSecure(), cookie.isHttpOnly(), cookie.getVersion());
		}

	}

}
