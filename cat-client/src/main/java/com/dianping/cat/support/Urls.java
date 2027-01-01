package com.dianping.cat.support;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLConnection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import com.dianping.cat.support.Files.AutoClose;

public class Urls {
	public static UrlIO forIO() {
		return new UrlIO();
	}

	public static class UrlIO {
		private int readTimeout;

		private int connectTimeout;

		private Map<String, String> headers = new HashMap<String, String>();

		private byte[] body;

		private boolean gzip;

		public UrlIO connectTimeout(int connectTimeout) {
			this.connectTimeout = connectTimeout;
			return this;
		}

		public void copy(String url, OutputStream out) throws IOException {
			Files.forIO().copy(openStream(url), out, AutoClose.INPUT);
		}

		public UrlIO header(String name, String value) {
			if (value != null) {
				headers.put(name, value);
			} else {
				headers.remove(name);
			}
			return this;
		}

		public UrlIO body(byte[] body) {
			this.body = body;
			return this;
		}

		public InputStream openStream(String url) throws IOException {
			return openStream(url, null);
		}

		public InputStream openStream(String url, Map<String, List<String>> responseHeaders) throws IOException {
			URLConnection conn = new URL(url).openConnection();

			if (connectTimeout > 0) {
				conn.setConnectTimeout(connectTimeout);
			}

			if (readTimeout > 0) {
				conn.setReadTimeout(readTimeout);
			}

			if (!this.headers.isEmpty()) {
				for (Map.Entry<String, String> e : this.headers.entrySet()) {
					String name = e.getKey();
					String value = e.getValue();

					if (name != null && value != null) {
						conn.setRequestProperty(name, value);
					}
				}
			}

			if (body != null) {
				conn.setDoOutput(true);
				conn.setRequestProperty("Content-Length", String.valueOf(body.length));

				conn.getOutputStream().write(body);
			}

			conn.connect();

			Map<String, List<String>> headers = conn.getHeaderFields();

			if (responseHeaders != null) {
				responseHeaders.putAll(headers);
			}

			if (gzip && headers != null && "[gzip]".equals(String.valueOf(headers.get("Content-Encoding")))) {
				return new GZIPInputStream(conn.getInputStream());
			} else {
				return conn.getInputStream();
			}
		}

		public UrlIO readTimeout(int readTimeout) {
			this.readTimeout = readTimeout;
			return this;
		}

		public UrlIO withGzip() {
			gzip = true;
			headers.put("Accept-Encoding", "gzip");
			return this;
		}
	}
}
