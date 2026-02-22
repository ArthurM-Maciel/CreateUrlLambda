package com.rocketseat.createUrlShortnear;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * Classe de modelo que representa a estrutura do arquivo JSON
 * que será salvo no Amazon S3.
 * Exemplo de como ficará no S3: {"originalUrl": "http...", "expirationTime": 1700000000}
 */

// ==========================================
// ANOTAÇÕES DO LOMBOK (Magia de compilação)
// ==========================================

// @AllArgsConstructor: Gera automaticamente um construtor com todos os atributos da classe.
// É graças a ele (e àquele ajuste no pom.xml) que conseguimos fazer: new UrlData(url, time);
@AllArgsConstructor

// @Getter e @Setter: Geram automaticamente os métodos getOriginalUrl(), setOriginalUrl(), etc.
// IMPORTANTE: O Jackson (ObjectMapper) PRECISA dos Getters para conseguir transformar
// este objeto Java em uma String JSON antes de enviar para a AWS. Se tirar o @Getter, o JSON sai vazio!
@Getter
@Setter
public class UrlData {

// A URL longa que o usuário quer encurtar (ex: um