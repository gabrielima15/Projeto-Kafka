package com.example.notificacao_service;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PedidoListener {
    @KafkaListener(topics = "pedidos-novos", groupId = "grupo-seminario")
    public void ouvirPedidos(String pedido) {
        System.out.println(" Mensagem pura recebida: " + pedido);
        System.out.println(" Notificação enviada para o pedido: " + pedido);

        // 1. Monta uma mensagem elegante usando formatação Markdown
        String mensagemTelegram = "🔔 *NOVA VENDA CAPTURADA!* \n\n" +
                "📦 *Produto:* " + pedido.produto() + "\n" +
                "💰 *Valor:* R$ " + pedido.valor() + "\n\n" +
                "🚀 _Notificação distribuída via Apache Kafka em tempo real!_";

        // 2. Dispara o gatilho para o Telegram
        telegramService.enviarMensagem(mensagemTelegram);
    }
        
}
