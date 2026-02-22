package com.rocketseat.createUrlShortnear;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Main implements RequestHandler<Map<String,Object>, Map<String, String>> {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final S3Client s3Client = S3Client.builder().build();

    @Override
    public Map<String, String> handleRequest(Map<String, Object> input, Context context) {

        // 1. CORREÇÃO DO ERRO 502 (NullPointerException)
        // Pegamos o body de forma segura antes de tentar convertê-lo.
        Object bodyObject = input.get("body");

        if (bodyObject == null) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "O corpo da requisicao (body) esta vazio. Envie uma requisicao POST com JSON.");
            return errorResponse; // Evita que a Lambda quebre
        }

        String body = bodyObject.toString();

        Map<String, String> bodyMap;
        try {
            // Converte a string do JSON para um Map do Java
            bodyMap = objectMapper.readValue(body, Map.class);
        } catch (Exception exception) {
            throw new RuntimeException("Error processing Json body: " + exception.getMessage(), exception);
        }

        String originalUrl = bodyMap.get("originalUrl");
        String expirationTime = bodyMap.get("expirationTime");
        long expirationTimeInseconds = Long.parseLong(expirationTime);

        String shortUrlCode = UUID.randomUUID().toString().substring(0, 8);

        UrlData urlData = new UrlData(originalUrl, expirationTimeInseconds);

        try {
            String urlDataJson = objectMapper.writeValueAsString(urlData);

            PutObjectRequest request = PutObjectRequest.builder()

                    .bucket("url-shortener-arthur-1234")
                    .key(shortUrlCode + ".json")
                    .build();

            s3Client.putObject(request, RequestBody.fromString(urlDataJson));

        } catch (Exception exception) {
            throw new RuntimeException("Error saving data to S3: " + exception.getMessage(), exception);
        }

        Map<String, String> response = new HashMap<>();
        // Esse é o link encurtado que será retornado no Postman
        response.put("shortUrl", "http://short.url/" + shortUrlCode);

        return response;
    }
}