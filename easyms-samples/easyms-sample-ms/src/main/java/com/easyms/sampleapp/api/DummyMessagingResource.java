package com.easyms.sampleapp.api;

import com.easyms.sampleapp.dto.DummyMessage;
import io.micrometer.core.annotation.Timed;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.function.Consumer;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

/**
 * Demonstrates easyms-messaging. Active under the "rabbit" profile only, so the sample answers and reports
 * a healthy state without a broker.
 */
@Slf4j
@RestController
@RequestMapping("/api")
@Profile("rabbit")
@Timed
public class DummyMessagingResource {

    private final StreamBridge streamBridge;

    public DummyMessagingResource(StreamBridge streamBridge) {
        this.streamBridge = streamBridge;
    }

    @Bean
    public Consumer<DummyMessage> onDummyReceive() {
        return dummy -> log.info("received message {} ", dummy);
    }

    @Operation(summary = "publishes a dummy message to the broker")
    @PostMapping(consumes = APPLICATION_JSON_VALUE, path = "/v1/dummies")
    public ResponseEntity<Void> publish(@RequestBody DummyMessage dummyMessage) {
        streamBridge.send("sendDummy-out-0", dummyMessage);
        return ResponseEntity.accepted().build();
    }
}
