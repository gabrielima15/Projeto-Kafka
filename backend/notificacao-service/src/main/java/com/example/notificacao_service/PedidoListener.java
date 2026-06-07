package com.example.notificacao_service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class PedidoListener {

    @Autowired
    private TelegramService telegramService;

    // Instancia o conversor do Jackson para fazer o mapeamento manual do JSON
    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(topics = "pedidos-novos", groupId = "grupo-seminario")
    // COMENTÁRIO DO SEMINÁRIO: Recebemos como String pura para evitar o MessageConversionException
    public void ouvirPedidos(String pedidoString) {
        System.out.println("--------------------------------------------------");
        System.out.println("📥 [Kafka] Novo evento bruto capturado: " + pedidoString   );
        System.out.println("--------------------------------------------------");

        try {
            // CONVERSÃO MANUAL SEGURA: Transforma o texto JSON nas propriedades do seu Record
            PedidoRecord pedido = objectMapper.readValue(pedidoString, PedidoRecord.class);
            
            // monta a mensagem elegante usando a formatação Markdown do Telegram
            String mensagemTelegram = "🔔 *NOVA VENDA CAPTURADA!* \n\n" +
                    "📦 *Produto:* " + pedido.produto() + "\n" +
                    "💰 *Valor:* R$ " + pedido.valor() + "\n\n" +
                    "🚀 _Notificação distribuída via Apache Kafka em tempo real!_";

            // vai disparar a mensagem formatada para o Telegram
            telegramService.enviarMensagem(mensagemTelegram);

        } catch (Exception e) {
            System.err.println(" Erro ao converter o JSON para o objeto PedidoRecord: " + e.getMessage());
        }
    }
}