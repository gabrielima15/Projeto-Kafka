# 🚀 KFA Core — Ecossistema de Mensageria Distribuída com Apache Kafka

[![Java](https://img.shields.io/badge/Java-25-orange?logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.0-brightgreen?logo=springboot)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18-blue?logo=react)](https://react.dev/)
[![Apache Kafka](https://img.shields.io/badge/Apache_Kafka-KRaft-black?logo=apachekafka)](https://kafka.apache.org/)
[![Docker](https://img.shields.io/badge/Docker-Compose-blue?logo=docker)](https://www.docker.com/)

O **KFA Core** é um ecossistema completo de microsserviços baseado numa Arquitetura Orientada a Eventos (EDA - *Event-Driven Architecture*). O principal objetivo deste projeto é demonstrar a implementação prática de processamento assíncrono, desacoplamento de sistemas e resiliência de dados utilizando o **Apache Kafka** em modo **KRaft** (Kafka Raft Metadata Mode), eliminando a dependência do ZooKeeper.

---

## 🏗️ Arquitetura do Sistema

O ecossistema é distribuído de forma isolada e containerizada através do Docker Compose, sendo dividido em cinco componentes principais:

1. **Frontend App (React)**: Interface de utilizador moderna responsável pelo disparo síncrono das requisições de pedidos para o backend.
2. **Pedido Service (Produtor - Spring Boot / Java 25)**: API REST que expõe os endpoints para a criação de pedidos e atua como o produtor de eventos, publicando os dados de forma assíncrona no cluster do Kafka.
3. **Apache Kafka Broker (Modo KRaft)**: O motor de mensageria assíncrona, responsável pela persistência temporária, ordenação e distribuição dos eventos através do tópico `pedidos-novos`.
4. **Notificação Service (Consumidor - Spring Boot / Java 25)**: Um microsserviço *worker* isolado que escuta continuamente o cluster do Kafka, processando as cargas úteis (payloads) sob demanda e acionando integrações de alertas externos (ex: Telegram/E-mail) em tempo real.
5. **Kafka UI**: Painel web de monitorização técnica que permite gerir tópicos, acompanhar mensagens trafegadas e analisar os grupos de consumidores ativos.

---

## 📈 Fluxo de Dados End-to-End

```text
[🛒 Frontend: React] 
       │ (HTTP POST - Síncrono)
       ▼
[☕ pedido-service: Produtor Spring]
       │ (KafkaTemplate.send() - Assíncrono)
       ▼
[🍃 Apache Kafka Cluster: Tópico "pedidos-novos"]
       │ (Mapeamento via Consumer Group)
       ▼
[🔔 notificacao-service: Consumidor Spring]
       │ (Deserialização Jackson JSON -> Java Object)
       ▼
[📱 Disparo de Mensagem (Telegram)]

```


## 🛠️ Problema durante o desenvolvimento: Resolução do Consumidor "Cego" (Single-Node Cooldown)

Durante a fase de desenvolvimento local, o sistema enfrentou um cenário clássico de falha assíncrona: os eventos eram produzidos com sucesso e registados no Kafka UI, contudo, o serviço consumidor (`notificacao-service`) não recebia as mensagens, permanecendo ocioso.

### 🩺 Diagnóstico Técnico via Logs
Ao elevar o nível de rastreamento do cliente Kafka da aplicação para DEBUG no arquivo de propriedades:
Como o ecossistema subia sem apresentar falhas fatais (*crashes*), o Spring Boot ocultava os detalhes do tráfego interno. Para abrir a caixa preta do protocolo de comunicação do Kafka, ativamos o rastreamento cirúrgico adicionando a seguinte propriedade no `application.properties` do consumidor:

```properties
logging.level.org.apache.kafka=DEBUG
```

Ativar o modo `DEBUG` transforma o seu console em um verdadeiro raio-X. O Kafka é um sistema complexo que funciona à base de loops contínuos e conversas assíncronas entre a sua aplicação e o servidor, e esse nível de log captura absolutamente tudo, então se
qualquer outro problema acontecer daqui para a frente seja durante os seus testes você conseguirá identificar o culpado em segundos.

Como o seu notificacao-service está rodando isolado dentro de um container do Docker, os logs não aparecem sozinhos na sua tela. Você precisa dar um comando no terminal do WSL para "escutar" o que está acontecendo lá dentro. 

### **Passo 1: Reiniciar o serviço (Para ele ler o DEBUG)**

Na pasta raiz do projeto, rode: 

```
docker compose up -d notificacao-service
```
### **Passo 2: O comando para inspecionar os logs ao vivo**

**Agora, para ver o fluxo de dados em tempo real, execute o comando de logs com a flag -f (de *follow*, que mantém o terminal aberto seguindo o texto):**
```
docker compose logs -f notificacao-service
```

**Ao inspecionar os logs detalhados, isolamos o loop invisível que estava travando o consumo:**   
```
coordinators=[Coordinator (key='grupo-seminario', nodeId=-1, errorCode=15, errorMessage='')] 
org.apache.kafka.common.errors.CoordinatorNotAvailableException: The coordinator is not available.
```
### **🧠 A Causa Raiz**

Para coordenar os índices de leitura de um grupo de consumidores (Consumer Group), o Kafka necessita de provisionar um tópico interno oculto denominado __consumer_offsets.
Por padrão corporativo de fábrica, o Kafka exige que este tópico crítico possua um fator de replicação mínimo igual a 3 (exigindo três brokers físicos independentes na rede).

Como o ambiente local opera em arquitetura de Nó Único (Single Node), o broker não conseguia satisfazer esta restrição de resiliência, travando a eleição do coordenador do grupo por tempo indeterminado e deixando o consumidor incapaz de assumir a leitura da sua partição.

## **🛠️ Correção Arquitetural (Infraestrutura)**

A solução foi aplicada diretamente na orquestração de ambiente através do arquivo `docker-compose.yml`, sobrescrevendo os fatores de replicação de metadados padrão do cluster para se adequarem a um ambiente controlado de desenvolvimento isolado:

### **1. Ajuste do Arquivo docker-compose.yml**

Modificamos o bloco de variáveis de ambiente (environment:) do serviço do Kafka para sobrescrever as regras rígidas de replicação padrão:

```yml
environment:
  # ... configurações base do Kafka/KRaft
  KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
  KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR: 1
  KAFKA_TRANSACTION_STATE_LOG_MIN_ISR: 1
```

Essa alteração permitiu a inicialização e estabilização imediata do ciclo de consumo com latência zero.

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

Assim que o ambiente subiu com as novas variáveis, o Kafka criou o tópico `__consumer_offsets` instantaneamente com replicação 1. O microsserviço de notificação realizou a descoberta do coordenador com sucesso (errorCode 0), o grupo se estabilizou no Kafka UI e as mensagens enviadas pela interface React passaram a ser processadas e impressas no terminal em tempo real, com latência praticamente zero!

## **🚀 Como Executar o Ecossistema**
### **📋 Pré-requisitos**
1. Docker Desktop instalado e configurado.
2. Subsistema Windows para Linux (WSL2), caso esteja no Windows.

### **🕹️ Inicialização Passo a Passo**
1. Clonar este repositório para o seu ambiente local:
   ```bash
   git clone [https://github.com/janaylson-369/Kafka-Projects.git](https://github.com/janaylson-369/Kafka-Projects.git)
   cd Kafka-Projects
   ```
2. Subir toda a infraestrutura e os microsserviços em segundo plano utilizando o Docker Compose:
   ```
   docker compose up -d
    ```

## **🛠️ Tecnologias Utilizadas**
1. Java 25 com Spring Boot 4.x (Spring Web, Spring Kafka)
2. React (Vite)
3. Apache Kafka (Modo Distribuído Real em Imagem Alternativa Kraft)
4. Jackson Databind (Mapeamento e conversão bidirecional JSON/Java Objects)
5. Docker & Docker Compose (Containerização isolada de infraestrutura de microsserviços)
