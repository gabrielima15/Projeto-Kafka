package com.example.notificacao_service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class PedidoListener {

    @Autowired
    private TelegramService telegramService;

    // vai instanciar o conversor do Jackson para fazer o mapeamento manual do JSON
    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(topics = "pedidos-novos", groupId = "grupo-seminario")
    public void ouvirPedidos(String pedidoString) {
    

        try {
            // ransformar o texto JSON nas propriedades do PedidoRecord usando o ObjectMapper do Jackson
            PedidoRecord pedido = objectMapper.readValue(pedidoString, PedidoRecord.class);
            
            String mensagemTelegram = "🔔 *NOVA VENDA CAPTURADA!* \n\n" +
                    "📦 *Produto:* " + pedido.produto() + "\n" +
                    "💰 *Valor:* R$ " + pedido.valor() + "\n\n" +
                    "🚀 _Notificação distribuída via Apache Kafka em tempo real!_";

            // vai dispara a mensagem para o Telegram
            telegramService.enviarMensagem(mensagemTelegram);

        } catch (Exception e) {
            System.err.println(" erro ao converter o JSON para o PedidoRecord: " + e.getMessage());
        }
    }
}