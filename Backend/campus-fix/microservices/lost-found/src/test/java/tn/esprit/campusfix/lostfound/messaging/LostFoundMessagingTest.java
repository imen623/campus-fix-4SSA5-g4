package tn.esprit.campusfix.lostfound.messaging;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import tn.esprit.campusfix.lostfound.JwtTestConfig;
import tn.esprit.campusfix.lostfound.dto.request.DeclarationRequestDTO;
import tn.esprit.campusfix.lostfound.dto.request.ReclamationRequestDTO;
import tn.esprit.campusfix.lostfound.dto.request.ReclamationStatutUpdateDTO;
import tn.esprit.campusfix.lostfound.entity.*;
import tn.esprit.campusfix.lostfound.service.DeclarationService;
import tn.esprit.campusfix.lostfound.service.ReclamationService;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {"lostfound.rabbitmq.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:lostfound_amqp;DB_CLOSE_DELAY=-1;MODE=MySQL"})
@Import(JwtTestConfig.class)
class LostFoundMessagingTest {

    private static final String EXCHANGE = "campusfix.events";

    @MockitoBean
    private RabbitTemplate rabbitTemplate;
    @Autowired
    private MessageConverter converter;
    @Autowired
    private DeclarationService declarationService;
    @Autowired
    private ReclamationService reclamationService;
    @Autowired
    private TransactionTemplate transaction;

    @BeforeEach
    void setUp() {
        reset(rabbitTemplate);
    }

    private Long declare(TypeDeclaration type) {
        return declarationService.createDeclaration(DeclarationRequestDTO.builder().titre("Clés")
                .categorie(CategorieObjet.CLE).typeDeclaration(type).userId(1L).build()).getId();
    }

    @Test
    @DisplayName("Déclaration, réclamation puis restitution → trois événements sérialisables en JSON")
    void publishesTheWholeWorkflow() {
        Long id = declare(TypeDeclaration.TROUVE);
        verify(rabbitTemplate).convertAndSend(eq(EXCHANGE), eq("lostfound.objet.retrouve"), any(LostFoundEvent.class));

        Long claim = reclamationService.createReclamation(
                ReclamationRequestDTO.builder().declarationId(id).userId(5L).build()).getId();
        verify(rabbitTemplate).convertAndSend(eq(EXCHANGE), eq("lostfound.reclamation.created"), any(LostFoundEvent.class));

        reclamationService.updateStatut(claim, new ReclamationStatutUpdateDTO(StatutReclamation.ACCEPTEE));
        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate).convertAndSend(eq(EXCHANGE), eq("lostfound.objet.restitue"), payload.capture());

        String json = new String(converter.toMessage(payload.getValue(), new MessageProperties()).getBody(),
                StandardCharsets.UTF_8);
        assertTrue(json.contains("\"eventType\":\"OBJET_RESTITUE\""), json);
        assertTrue(json.contains("\"reclamantId\":5"), json);
        assertTrue(json.contains("\"statutDeclaration\":\"RESOLU\""), json);
        assertTrue(json.matches(".*\"occurredAt\":\"\\d{4}-.*"), json);
    }

    @Test
    @DisplayName("Un objet perdu ou une transaction annulée ne publie rien")
    void publishesNothing() {
        declare(TypeDeclaration.PERDU);
        transaction.executeWithoutResult(status -> {
            declare(TypeDeclaration.TROUVE);
            status.setRollbackOnly();
        });
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    @DisplayName("RabbitMQ absent → l'opération réussit quand même")
    void brokerDownIsNotBlocking() {
        doThrow(new AmqpConnectException(new RuntimeException("Connection refused")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
        Long id = declare(TypeDeclaration.TROUVE);
        assertEquals("Clés", declarationService.getDeclarationById(id).getTitre());
    }
}
