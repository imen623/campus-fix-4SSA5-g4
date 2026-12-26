package tn.esprit.campusfix.greencampus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.MediaType;
import java.nio.charset.StandardCharsets;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import tn.esprit.campusfix.greencampus.client.EventClient;
import tn.esprit.campusfix.greencampus.client.RoomResourceClient;
import tn.esprit.campusfix.greencampus.repository.DailyReportRepository;
import tn.esprit.campusfix.greencampus.repository.EcologicalAlertRepository;
import tn.esprit.campusfix.greencampus.repository.EquipmentProfileRepository;
import tn.esprit.campusfix.greencampus.service.DailyCsvService;
import static org.assertj.core.api.Assertions.assertThat;
import org.springframework.boot.test.context.SpringBootTest;

@AutoConfigureMockMvc
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.mongodb.autoconfigure.MongoAutoConfiguration,"
                + "org.springframework.boot.data.mongodb.autoconfigure.DataMongoAutoConfiguration,"
                + "org.springframework.boot.data.mongodb.autoconfigure.DataMongoRepositoriesAutoConfiguration",
        "eureka.client.enabled=false", "spring.cloud.discovery.enabled=false",
        "clients.event.url=http://localhost:19991", "clients.room-resource.url=http://localhost:19992"
})
class GreenCampusApplicationTests {
    @Autowired private ApplicationContext context;
    @Autowired private MockMvc mvc;
    @MockitoBean private MongoDatabaseFactory databaseFactory;
    @MockitoBean private EquipmentProfileRepository profiles;
    @MockitoBean private DailyReportRepository reports;
    @MockitoBean private EcologicalAlertRepository alerts;
    @MockitoBean private JwtDecoder jwtDecoder;

    @Test
    void realControllerValidatesProfileBeforeAnyDatabaseWrite() throws Exception {
        mvc.perform(post("/api/profils-equipements")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categorie\":\"\",\"seuilNormalKwhParHeure\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.categorie").exists())
                .andExpect(jsonPath("$.fields.seuilNormalKwhParHeure").exists());
    }

    @Test
    void malformedCsvIsRejectedThroughTheRealMultipartController() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "invalide.csv", "text/csv",
                "colonneInconnue\n42".getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/bilans-journaliers/import").file(file)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void malformedDateUsesTheSameErrorContract() throws Exception {
        mvc.perform(get("/api/bilans-journaliers/not-a-date")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void openApiDocumentsRealControllersAndCsvWorkflow() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/bilans-journaliers/csv'].get").exists())
                .andExpect(jsonPath("$.paths['/api/bilans-journaliers/import'].post").exists())
                .andExpect(jsonPath("$.paths['/api/profils-equipements'].post").exists())
                .andExpect(jsonPath("$.paths['/api/alertes/{id}/traiter'].patch").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test
    void layersSecurityAndFeignAreWiredWithoutExternalServices() {
        assertThat(context.getBean(DailyCsvService.class)).isNotNull();
        assertThat(context.getBean(EventClient.class)).isNotNull();
        assertThat(context.getBean(RoomResourceClient.class)).isNotNull();
        assertThat(context.containsBean("securityFilterChain")).isTrue();
        assertThat(context.containsBean("transactionManager")).isTrue();
    }

}
