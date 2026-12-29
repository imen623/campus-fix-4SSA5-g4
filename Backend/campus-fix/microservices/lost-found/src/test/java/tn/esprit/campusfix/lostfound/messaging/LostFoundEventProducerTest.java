package tn.esprit.campusfix.lostfound.messaging;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.util.ReflectionTestUtils;
import tn.esprit.campusfix.lostfound.entity.Declaration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LostFoundEventProducerTest {

    @Mock
    private ObjectProvider<RabbitTemplate> provider;

    private LostFoundEventProducer producer(boolean enabled) {
        LostFoundEventProducer producer = new LostFoundEventProducer(provider);
        ReflectionTestUtils.setField(producer, "rabbitEnabled", enabled);
        return producer;
    }

    @Test
    @DisplayName("Flag désactivé → RabbitTemplate jamais demandé")
    void disabled() {
        producer(false).publishObjetRetrouve(new Declaration());
        verifyNoInteractions(provider);
    }

    @Test
    @DisplayName("RabbitTemplate absent → message ignoré sans erreur")
    void missingTemplate() {
        when(provider.getIfAvailable()).thenReturn(null);
        assertDoesNotThrow(() -> producer(true).publishObjetRetrouve(new Declaration()));
    }
}
