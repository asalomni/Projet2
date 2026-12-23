package com.example.ebankbot.credit;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.net.http.HttpRequest;
import java.util.Map;

/** Calls credit-service directly. These tools take a chatId, so they are never given to the LLM. */
@Component
public class CreditMcpClient {
    private final RestClient http = RestClient.create();

    @Value("${BOT_CLIENT_SECRET:local-demo-secret}")
    private String clientSecret;

    public String call(String tool, Map<String, Object> args) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", "ebank-bot");
        form.add("client_secret", clientSecret);
        String access = http.post().uri("http://localhost:8180/realms/ebank/protocol/openid-connect/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
                .retrieve().body(JsonNode.class).path("access_token").asString();
        var transport = HttpClientStreamableHttpTransport.builder("http://localhost:8068").endpoint("/mcp")
                .requestBuilder(HttpRequest.newBuilder().header("Authorization", "Bearer " + access))
                .build();
        try (var client = McpClient.sync(transport).build()) {
            client.initialize();
            var result = client.callTool(new McpSchema.CallToolRequest(tool, args));
            if (Boolean.TRUE.equals(result.isError())) throw new IllegalStateException(result.toString());
            return ((McpSchema.TextContent) result.content().get(0)).text();
        }
    }
}
