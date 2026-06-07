package com.example.notificacao_service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PedidoListener {

    @Autowired
    private TelegramService telegramService;

    @KafkaListener(topics = "pedidos-novos", groupId = "grupo-seminario")
    // O Spring já recebe o JSON do Kafka e te entrega o objeto pronto/desestruturado
    public void ouvirPedidos(PedidoRecord pedido) {
        
        String mensagemTelegram = "🔔 *NOVA VENDA CAPTURADA!* \n\n" +
                "📦 *Produto:* " + pedido.produto() + "\n" +
                "💰 *Valor:* R$ " + pedido.valor() + "\n\n" +
                "🚀 _Notificação distribuída via Apache Kafka em tempo real!_";

        telegramService.enviarMensagem(mensagemTelegram);
    }
        
}
