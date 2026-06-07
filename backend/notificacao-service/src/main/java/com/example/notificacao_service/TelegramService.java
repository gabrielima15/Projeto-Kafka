package com.example.notificacao_service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class TelegramService {

    @Value("${telegram.bot.token}")
    private String botToken;

    @Value("${telegram.chat.id}")
    private String chatId;

    private final RestTemplate restTemplate = new RestTemplate();

    public void enviarMensagem(String texto) {
        try {
            // URL usando chaves {} como placeholders para as variáveis.
            // RestTemplate tava fazendo a dupla codificação dos caracteres especiais
            String url = "https://api.telegram.org/bot{token}/sendMessage?chat_id={chatId}&text={text}&parse_mode=Markdown";

            // Passamos a URL base e, em sequência, os valores puros. O Spring injeta e codifica na medida certa.
            restTemplate.getForObject(url, String.class, botToken, chatId, texto);
            
            System.out.println("📢 [Telegram] Alerta de venda enviado com sucesso!");
        } catch (Exception e) {
            System.err.println("❌ Falha ao disparar mensagem para o Telegram: " + e.getMessage());
        }
    }
}