package com.infotel.seleniumrobot.grid.servlets.server;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.google.common.net.MediaType;
import org.eclipse.jetty.http.HttpHeader;
import org.eclipse.jetty.http.HttpStatus;
import org.eclipse.jetty.io.Content;
import org.eclipse.jetty.server.Handler;
import org.eclipse.jetty.server.Request;
import org.eclipse.jetty.server.Response;
import org.eclipse.jetty.util.Callback;
import org.eclipse.jetty.util.Fields;

/**
 * Base class of all grid web handlers (Jetty 12 core handlers, no servlet API involved)
 */
public abstract class GridServlet extends Handler.Abstract {

	@Override
	public boolean handle(Request request, Response response, Callback callback) {
		try {
			switch (request.getMethod()) {
				case "GET" -> doGet(request, response, callback);
				case "POST" -> doPost(request, response, callback);
				default -> Response.writeError(request, response, callback, HttpStatus.METHOD_NOT_ALLOWED_405);
			}
		} catch (Throwable e) {
			Response.writeError(request, response, callback, HttpStatus.INTERNAL_SERVER_ERROR_500, e.getMessage());
		}
		return true;
	}

	/**
	 * Handle a GET request. The callback MUST be completed
	 */
	protected void doGet(Request request, Response response, Callback callback) throws Exception {
		Response.writeError(request, response, callback, HttpStatus.METHOD_NOT_ALLOWED_405);
	}

	/**
	 * Handle a POST request. The callback MUST be completed
	 */
	protected void doPost(Request request, Response response, Callback callback) throws Exception {
		Response.writeError(request, response, callback, HttpStatus.METHOD_NOT_ALLOWED_405);
	}

	protected static Map<String, String[]> getParameterMap(Request request) {
		Map<String, String[]> parameters = new HashMap<>();
		for (Fields.Field field : Request.extractQueryParameters(request)) {
			parameters.put(field.getName(), field.getValues().toArray(new String[0]));
		}
		return parameters;
	}

	protected static String getParameter(Request request, String name) {
		return Request.extractQueryParameters(request).getValue(name);
	}

	protected static String getContentType(Request request) {
		return request.getHeaders().get(HttpHeader.CONTENT_TYPE);
	}

	public class ServletResponse {
		public int httpCode;
		public String message;
		public File file;
		public MediaType contentType;

		public ServletResponse(int httpCode, String message) {
			this(httpCode, message, MediaType.PLAIN_TEXT_UTF_8);
		}
		public ServletResponse(int httpCode, String message, MediaType contentType) {
			this.httpCode = httpCode;
			this.message = message;
			this.contentType = contentType;
			this.file = null;
		}
		public ServletResponse(int httpCode, File file, MediaType contentType) {
			this.httpCode = httpCode;
			this.message = null;
			this.file = file;
			this.contentType = contentType;
		}

		/**
		 * Write this response. The callback is always completed
		 */
		public void send(Response resp, Callback callback) {

			if (message == null && file == null) {
				message = "null";
			}

			resp.setStatus(httpCode);
			resp.getHeaders().put(HttpHeader.CONTENT_TYPE, contentType.toString());

			// send binary data
			if (file != null) {
				resp.getHeaders().put(HttpHeader.CONTENT_LENGTH, file.length());
				Content.copy(Content.Source.from(file.toPath()), resp, callback);

			// send text data
			} else {
				resp.write(true, ByteBuffer.wrap(message.getBytes(StandardCharsets.UTF_8)), callback);
			}
		}
	}
}
