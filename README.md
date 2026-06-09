# 🚀 KFA Core — Ecossistema de Mensageria Distribuída com Apache Kafka

Este projeto consiste em uma arquitetura completa de microsserviços orientada a eventos, desenvolvida para demonstrar o poder do processamento assíncrono utilizando o **Apache Kafka** em modo **KRaft** (sem a necessidade do ZooKeeper). 

O ecossistema é composto por um frontend moderno em React, um microsserviço produtor em Spring Boot (Java 25) responsável por enviar pedidos, o broker do Kafka gerenciando as filas e um microsserviço consumidor também em Spring Boot responsável por capturar os eventos e gerar as notificações em tempo real.

---

## 🔍 O Grande Desafio: O Caso do Consumidor "Cego"

Durante o desenvolvimento do fluxo, nos deparamos com um comportamento clássico que costuma assombrar arquiteturas distribuídas locais: o produtor enviava as mensagens com sucesso, o painel gráfico do **Kafka UI** mostrava as mensagens estacionadas dentro do tópico `pedidos-novos`, mas o microsserviço consumidor (`notificacao-service`) simplesmente permanecia em silêncio absoluto, sem puxar os dados.

### 🩺 O Diagnóstico (Investigação via Modo DEBUG)
Como o ecossistema subia sem apresentar falhas fatais (*crashes*), o Spring Boot ocultava os detalhes do tráfego interno. Para abrir a caixa preta do protocolo de comunicação do Kafka, ativamos o rastreamento cirúrgico adicionando a seguinte propriedade no `application.properties` do consumidor:

```properties
logging.level.org.apache.kafka=DEBUG
```

Ativar o modo DEBUG transforma o seu console em um verdadeiro raio-X. O Kafka é um sistema complexo que funciona à base de loops contínuos e conversas assíncronas entre a sua aplicação e o servidor, e esse nível de log captura absolutamente tudo, então se
qualquer outro problema acontecer daqui para a frente seja durante os seus testes você conseguirá identificar o culpado em segundos.

Como o seu notificacao-service está rodando isolado dentro de um container do Docker, os logs não aparecem sozinhos na sua tela. Você precisa dar um comando no terminal do WSL para "escutar" o que está acontecendo lá dentro. 

### **Passo 1: Reiniciar o serviço (Para ele ler o DEBUG)**

Na pasta raiz do projeto (\~/seminario-kafka), rode: 

```
docker compose up -d notificacao-service
```
### **Passo 2: O comando para inspecionar os logs ao vivo**

**Agora, para ver o fluxo de dados em tempo real, execute o comando de logs com a flag -f (de *follow*, que mantém o terminal aberto seguindo o texto):**
```
docker compose logs \-f notificacao-service
```

**Ao inspecionar os logs detalhados, isolamos o loop invisível que estava travando o consumo:**   
```
coordinators=\[Coordinator (key='grupo-seminario', nodeId=-1, errorCode=15, errorMessage='')\] 
org.apache.kafka.common.errors.CoordinatorNotAvailableException: The coordinator is not available.
```
### **🧠 A Causa Raiz**

O consumidor conseguia se conectar ao servidor e sabia da existência do tópico. No entanto, para que um grupo de consumidores (*Consumer Group*) coordene a leitura das partições, o Apache Kafka precisa eleger internamente um broker para atuar como o Coordenador do Grupo.

Para gerenciar isso, o Kafka tenta criar de forma automática um tópico interno e oculto do sistema chamado __consumer_offsets. O grande problema ("nó cego") é que, por padrão de fábrica, o Kafka vem configurado para ambientes corporativos e exige que esse tópico interno de controle seja replicado em no mínimo 3 servidores diferentes.

Como o projeto roda um ambiente local de desenvolvimento baseado em um nó único (Single Node / um único container), o Kafka tentava criar o gerenciador, percebia que não tinha outros 2 servidores para espelhar os dados, falhava silenciosamente e entrava em modo de espera infinito, impossibilitando que o consumidor recebesse suas partições de leitura.

## **🛠️ A Solução Passo a Passo**

A resolução não exigiu nenhuma alteração no código Java ou na lógica de negócios, mas sim um ajuste fino de infraestrutura na orquestração dos containers. Forçamos o Apache Kafka a entender que ele está operando de forma isolada (nó único) e que deve aceitar o fator de replicação igual a 1 para seus metadados.

### **1. Ajuste do Arquivo docker-compose.yml**

Modificamos o bloco de variáveis de ambiente (environment:) do serviço do Kafka para sobrescrever as regras rígidas de replicação padrão:

```
kafka:
    image: apache/kafka:latest
    container_name: kafka-kraft
    ports:
      - "9092:9092"
    environment:
      KAFKA_NODE_ID: 1
      KAFKA_PROCESS_ROLES: 'broker,controller'
      KAFKA_CONTROLLER_QUORUM_VOTERS: '1@kafka:29093'
      KAFKA_LISTENERS: 'PLAINTEXT://0.0.0.0:29092,CONTROLLER://0.0.0.0:29093,PLAINTEXT_HOST://0.0.0.0:9092'
      KAFKA_INTER_BROKER_LISTENER_NAME: 'PLAINTEXT'
      KAFKA_CONTROLLER_LISTENER_NAMES: 'CONTROLLER'
      KAFKA_LOG_DIRS: '/tmp/kraft-combined-logs'
      KAFKA_ADVERTISED_LISTENERS: 'PLAINTEXT://kafka:29092,PLAINTEXT_HOST://localhost:9092'
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: 'CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT,PLAINTEXT_HOST:PLAINTEXT'
      CLUSTER_ID: 'MkU3OEVBNTcwNTJENDM2Qk'
      
      # ========================================================================================
      # |COPIE E COLE| CORREÇÃO PARA NÓ ÚNICO (Evita CoordinatorNotAvailableException no Grupo) ===>
      # ========================================================================================

      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_MIN_ISR: 1
```

### **2. Limpeza de Cache e Reinicialização Limpa** 

Derruba os containers antigos e limpa os resíduos de rede
```
docker compose down
```
 Inicializa o ecossistema inteiro novamente em segundo plano
```
docker compose up -d
```
### **✨ O Resultado**

Assim que o ambiente subiu com as novas variáveis, o Kafka criou o tópico __consumer_offsets instantaneamente com replicação 1. O microsserviço de notificação realizou a descoberta do coordenador com sucesso (errorCode 0), o grupo se estabilizou no Kafka UI e as mensagens enviadas pela interface React passaram a ser processadas e impressas no terminal em tempo real, com latência praticamente zero\!