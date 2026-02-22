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

/**
 * Classe principal da nossa Função Lambda.
 * Implementa RequestHandler, indicando à AWS que o input da requisição
 * será tratado como um Map e a resposta também será um Map.
 */
public class Main implements RequestHandler<Map<String,Object>, Map<String, String>> {

    // Instancia o Jackson (ObjectMapper) para converter JSON <-> Objetos Java.
    // Boa Prática AWS: Instanciamos fora do método handleRequest para que a AWS
    // reaproveite essa mesma instância em futuras execuções (Warm Start), economizando memória e tempo.
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Cliente do S3 da AWS SDK v2. Também inicializado globalmente por motivos de performance.
    private final S3Client s3Client = S3Client.builder().build();

    @Override
    public Map<String, String> handleRequest(Map<String, Object> input, Context context) {

        // ==========================================
        // 1. EXTRAÇÃO SEGURA DO PAYLOAD (BODY)
        // ==========================================
        // Quando a requisição vem do API Gateway ou Function URL, o JSON enviado no Postman fica dentro da chave "body".
        Object bodyObject = input.get("body");

        // Prevenção do Erro 502: Se a requisição não tiver body (ex: um GET feito pelo navegador),
        // evitamos que o código lance um NullPointerException e derrube a Lambda.
        if (bodyObject == null) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "O corpo da requisicao (body) esta vazio. Envie uma requisicao POST com JSON.");
            return errorResponse;
        }

        // Se chegou até aqui, é seguro transformar o objeto em String
        String body = bodyObject.toString();

        Map<String, String> bodyMap;
        try {
            // ==========================================
            // 2. DESERIALIZAÇÃO DO JSON
            // ==========================================
            // Converte a String do body (ex: {"originalUrl": "..."}) em um Map Java
            bodyMap = objectMapper.readValue(body, Map.class);
        } catch (Exception exception) {
            // Se o JSON vier mal formatado, encerramos a execução lançando uma Exceção
            throw new RuntimeException("Error processing Json body: " + exception.getMessage(), exception);
        }

        // ==========================================
        // 3. REGRAS DE NEGÓCIO E GERAÇÃO DO CÓDIGO
        // ==========================================
        String originalUrl = bodyMap.get("originalUrl");
        String expirationTime = bodyMap.get("expirationTime");

        // Converte a string de tempo do JSON para o tipo primitivo 'long' (64 bits)
        long expirationTimeInseconds = Long.parseLong(expirationTime);

        // Gera um UUID (Identificador Único Universal) e pega apenas os 8 primeiros caracteres para ser o link curto
        String shortUrlCode = UUID.randomUUID().toString().substring(0, 8);

        // Instancia o DTO (Data Transfer Object) com as informações estruturadas
        UrlData urlData = new UrlData(originalUrl, expirationTimeInseconds);

        try {
            // ==========================================
            // 4. INTEGRAÇÃO COM O AMAZON S3
            // ==========================================
            // Transforma o objeto Java de volta em uma String JSON
            String urlDataJson = objectMapper.writeValueAsString(urlData);

            // Prepara as instruções de upload para o S3
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket("url-shortener-arthur-1234") // Nome globalmente único do nosso bucket
                    .key(shortUrlCode + ".json")         // O nome do arquivo salvo será o nosso código (ex: abc12345.json)
                    .build();

            // Executa o upload enviando a String JSON convertida em bytes (RequestBody)
            s3Client.putObject(request, RequestBody.fromString(urlDataJson));

        } catch (Exception exception) {
            // Se falhar por falta de permissão no IAM ou o bucket não existir, o erro é capturado aqui
            throw new RuntimeException("Error saving data to S3: " + exception.getMessage(), exception);
        }

        // ==========================================
        // 5. RESPOSTA DA FUNÇÃO (OUTPUT)
        // ==========================================
        Map<String, String> response = new HashMap<>();
        // Devolve o link curto final para o usuário que fez a requisição
        response.put("shortUrl", "http://short.url/" + shortUrlCode);

        return response;
    }
}