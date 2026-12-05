package com.papermarket.security;

import com.papermarket.common.ApiError;
import com.papermarket.common.ErrorCode;
import com.papermarket.common.RequestContextFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class SecurityErrorResponder {
    private final JsonMapper json;

    public SecurityErrorResponder(JsonMapper json) {
        this.json = json;
    }

    public void write(HttpServletRequest request, HttpServletResponse response, int status, ErrorCode code, String message)
            throws IOException {
        if (response.isCommitted()) {
            return;
        }
        Object requestId = request.getAttribute(RequestContextFilter.REQUEST_ID_ATTR);
        String id = requestId == null ? null : requestId.toString();
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(json.writeValueAsString(new ApiError(code.name(), message, id, null)));
    }
}
