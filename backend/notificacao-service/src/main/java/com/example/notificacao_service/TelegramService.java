package com.example.notificacao_service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
public class TelegramService {

    @Value("${telegram.bot.token}")
    private String botToken;

    @Value("${telegram.chat.id}")
    private String chatId;

    private final RestTemplate restTemplate = new RestTemplate();

    public void enviarMensagem(String texto) {
        try {
            // Codifica o texto para o formato URL seguro
            String textoCodificado = URLEncoder.encode(texto, StandardCharsets.UTF_8);
            
            // Monta a URL oficial da API do Telegram
            String url = "https://api.telegram.org/bot" + botToken + 
                        "/sendMessage?chat_id=" + chatId + 
                        "&text=" + textoCodificado + 
                        "&parse_mode=Markdown";

            // Executa a chamada HTTP GET de forma assíncrona
            restTemplate.getForObject(url, String.class);
            System.out.println("📢 [Telegram] Alerta de venda enviado com sucesso!");
        } catch (Exception e) {
            System.err.println("❌ Falha ao disparar mensagem para o Telegram: " + e.getMessage());
        }
    }
}