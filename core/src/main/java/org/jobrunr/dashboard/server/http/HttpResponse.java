package org.jobrunr.dashboard.server.http;

import com.sun.net.httpserver.HttpExchange;
import org.jobrunr.utils.exceptions.Exceptions.ThrowingConsumer;
import org.jobrunr.utils.mapper.JsonMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class HttpResponse {

    private final HttpExchange httpExchange;
    private final JsonMapper jsonMapper;

    public HttpResponse(HttpExchange httpExchange, JsonMapper jsonMapper) {
        this.httpExchange = httpExchange;
        this.jsonMapper = jsonMapper;

    }

    public HttpResponse fromJsonString(String responseAsString) {
        return data(ContentType.APPLICATION_JSON, outputStream -> outputStream.write(responseAsString.getBytes(StandardCharsets.UTF_8)));
    }

    public HttpResponse asJson(Object object) {
        return data(ContentType.APPLICATION_JSON, outputStream -> jsonMapper.serialize(outputStream, object));
    }

    public HttpResponse serverError(Throwable ignored) {
        data(500, ContentType.TEXT_PLAIN, stream -> stream.write("An internal server error occurred. Please check the server logs for details.".getBytes(StandardCharsets.UTF_8)));
        return this;
    }

    private HttpResponse data(String contentType, ThrowingConsumer<OutputStream> streamConsumer) {
        return data(200, contentType, streamConsumer);
    }

    private HttpResponse data(int status, String contentType, ThrowingConsumer<OutputStream> streamConsumer) {
        httpExchange.getResponseHeaders().add(ContentType._HEADER_NAME, contentType);
        try (OutputStream outputStream = httpExchange.getResponseBody()) {
            sendResponseHeaders(status, 0);
            streamConsumer.accept(outputStream);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return this;
    }

    public void statusCode(int i) {
        httpExchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        try {
            sendResponseHeaders(i, -1);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private void sendResponseHeaders(int statusCode, long responseLength) throws IOException {
        httpExchange.getResponseHeaders().add("Cache-Control", "no-cache, no-store, private");
        httpExchange.getResponseHeaders().add("Expires", "0");
        httpExchange.sendResponseHeaders(statusCode, responseLength);
    }
}
