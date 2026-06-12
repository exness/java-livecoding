package com.exness.livecoding;

import org.junit.ClassRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.runner.RunWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit4.SpringRunner;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

@RunWith(SpringRunner.class)
@Testcontainers
@SpringBootTest
@TestPropertySource(properties = {
        // In case of using local db and comment db configs in kafkaProperties
//        "spring.datasource.url=jdbc:postgresql://localhost:5432/livecoding",
//        "spring.datasource.username=postgres",
//        "spring.datasource.password=mysecretpassword",

        "spring.kafka.consumer.auto-offset-reset=earliest",
})
class EnvironmentSetupTest {
    private static final Logger log = LoggerFactory.getLogger(EnvironmentSetupTest.class);

    private static final Network network = Network.newNetwork();

    @Container
    public static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.7.7"))
            .withNetwork(network)
            .withNetworkAliases("kafka");

    @Container
    public static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"))
            .withDatabaseName("livecoding")
            .withUsername("postgres")
            .withPassword("mysecretpassword")
            .withInitScript("init.sql");

    public static final ImageFromDockerfile PRODUCER_IMAGE = new ImageFromDockerfile()
            .withFileFromFile("Dockerfile", new File("Dockerfile"))
            .withFileFromPath("producer", new File("producer").toPath())
            .withFileFromFile("requirements.txt", new File("requirements.txt"));

    @ClassRule
    public static GenericContainer ticksProducer = new GenericContainer(PRODUCER_IMAGE)
            .withNetwork(network)
            .waitingFor(Wait.forLogMessage(".*Successfully connected to.*", 1));

    @ClassRule
    public static GenericContainer tradeProducer = new GenericContainer(PRODUCER_IMAGE)
            .withNetwork(network)
            .waitingFor(Wait.forLogMessage(".*Successfully connected to.*", 1));

    @Autowired
    private JdbcTemplate jdbc;

    protected static List<String> messages = new ArrayList<>();

    @BeforeAll
    public static void setup() {
        kafka.start();

        String bootstrapServers = "%s:%d".formatted("kafka", 9092);
        ticksProducer
                .withCommand("producer/ticks.py", bootstrapServers)
                .start();
        tradeProducer
                .withCommand("producer/trades.py", bootstrapServers)
                .start();
    }

    @Test
    void test() throws InterruptedException {
        Thread.sleep(5000);
        tradeProducer.stop();
        ticksProducer.stop();
        assertTrue(messages.size() > 1);
    }

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.consumer.group-id", () -> "live.coding.app");
        registry.add("spring.kafka.bootstrap-servers", () -> kafka.getBootstrapServers());

        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @TestConfiguration
    static class Configuration {
        @KafkaListener(topics = "ticks", groupId = "debug.consumer")
        public void ticksConsumer(@Payload String message) {
            log.info("Received tick: {}", message);
            messages.add(message);
        }

        @KafkaListener(topics = "trades", groupId = "debug.consumer")
        public void tradesConsumer(@Payload String message) {
            log.info("Received trade: {}", message);
            messages.add(message);
        }
    }
}