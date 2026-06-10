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
            // RestTemplate tava fazendo a dupla codificação dos caracteres especiais
            String url = "https://api.telegram.org/bot{token}/sendMessage?chat_id={chatId}&text={text}&parse_mode=Markdown";

            restTemplate.getForObject(url, String.class, botToken, chatId, texto);
            
            System.out.println("Telegram aalerta de venda enviado com sucesso");
        } catch (Exception e) {
            System.err.println(" Falha em disparar mensagem para o Telegram: " + e.getMessage());
        }
    }
}