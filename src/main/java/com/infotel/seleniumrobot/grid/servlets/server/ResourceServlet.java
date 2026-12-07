package com.infotel.seleniumrobot.grid.servlets.server;

import org.apache.commons.io.IOUtils;
import org.eclipse.jetty.http.HttpHeader;
import org.eclipse.jetty.http.HttpStatus;
import org.eclipse.jetty.server.Handler;
import org.eclipse.jetty.server.Request;
import org.eclipse.jetty.server.Response;
import org.eclipse.jetty.util.Callback;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;

public class ResourceServlet extends Handler.Abstract {

    private final String resourceFile;

    /**
     * The file to expose. This must be stored in resources
     * @param resourceFile
     */
    public ResourceServlet(String resourceFile) {
        this.resourceFile = resourceFile;
    }

    @Override
    public boolean handle(Request request, Response response, Callback callback) {
        if (!"GET".equals(request.getMethod())) {
            Response.writeError(request, response, callback, HttpStatus.METHOD_NOT_ALLOWED_405);
            return true;
        }
        try (InputStream resource = getClass().getResourceAsStream(this.resourceFile)) {
            if (resource == null) {
                Response.writeError(request, response, callback, HttpStatus.NOT_FOUND_404, this.resourceFile + " not found");
                return true;
            }
            if (this.resourceFile.endsWith(".css")) {
                response.getHeaders().put(HttpHeader.CONTENT_TYPE, "text/css");
            }
            if (this.resourceFile.endsWith(".js")) {
                response.getHeaders().put(HttpHeader.CONTENT_TYPE, "text/javascript");
            }
            response.write(true, ByteBuffer.wrap(IOUtils.toByteArray(resource)), callback);
        } catch (IOException e) {
            Response.writeError(request, response, callback, HttpStatus.BAD_REQUEST_400, "Error while handling request: " + e.getMessage());
        }
        return true;
    }

}
