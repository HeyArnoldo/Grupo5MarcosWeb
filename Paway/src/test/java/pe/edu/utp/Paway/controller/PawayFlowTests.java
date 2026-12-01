package pe.edu.utp.Paway.controller;

import java.time.Year;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import pe.edu.utp.Paway.support.PostgresTestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import pe.edu.utp.Paway.support.TestUser;
import pe.edu.utp.Paway.support.TestUserConfiguration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import pe.edu.utp.Paway.dto.RegisterForm;
import pe.edu.utp.Paway.model.Shipment;
import pe.edu.utp.Paway.model.ShipmentStatus;
import pe.edu.utp.Paway.service.ShipmentService;
import pe.edu.utp.Paway.support.TestAccounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Import({PostgresTestConfiguration.class, TestUserConfiguration.class})
@AutoConfigureMockMvc
class PawayFlowTests {
    @Autowired private MockMvc mvc;
    @Autowired private ShipmentService shipments;
    @Autowired private JdbcTemplate jdbc;

    /** Signs in as the admin configured in src/test/resources/config/application.properties. */
    private TestUser admin() throws Exception {
        TestUser session = new TestUser();
        mvc.perform(post("/login").with(session).param("email", "admin@paway.test")
                .param("password", "admin-test-password")).andExpect(redirectedUrl("/admin"));
        return session;
    }

    /** Registers a brand-new customer account through /registro and returns its signed-in session. */
    private TestUser client(RegisterForm form) throws Exception {
        TestUser session = new TestUser();
        mvc.perform(AccountFlowTests.registration(session, form)).andExpect(redirectedUrl("/cliente"));
        return session;
    }

    private TestUser client() throws Exception {
        return client(TestAccounts.form());
    }

    private long customerId(RegisterForm form) {
        return jdbc.queryForObject("select customer_id from account where email = ?", Long.class, form.getEmail());
    }

    private MockHttpServletRequestBuilder shipmentPost(String path, TestUser session, String recipient) {
        return shipmentPost(path, session, recipient, "1");
    }

    static MockHttpServletRequestBuilder shipmentPost(String path, TestUser session, String recipient,
            String clientId) {
        return post(path).with(session).param("clientId", clientId)
                .param("recipient", recipient).param("document", "12345678")
                .param("origin", "Lima Centro").param("province", "lima")
                .param("district", "Miraflores").param("category", "tecnologia")
                .param("weight", "2.5").param("quantity", "3").param("observation", "Prueba del flujo integrado.");
    }

    @Test
    void helpExplainsDurableDemoStorage() throws Exception {
        mvc.perform(get("/ayuda")).andExpect(status().isOk())
                .andExpect(content().string(containsString("PostgreSQL")))
                .andExpect(content().string(containsString("se conservan al reiniciar")))
                .andExpect(content().string(containsString("demostración")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("se guardan en memoria"))));
    }

    @Test
    void databaseConstraintFailureRendersConflictWithoutChangingStoredRows() throws Exception {
        TestUser admin = admin();
        String before = storedRows();
        // A database-only constraint simulates a real integrity rejection after form validation.
        jdbc.execute("alter table shipment add constraint ck_shipment_advice_probe "
                + "check (recipient <> 'Conflict regression')");
        try {
            mvc.perform(shipmentPost("/admin/envios", admin, "Conflict regression"))
                    .andExpect(status().isConflict())
                    .andExpect(view().name("error/4xx"))
                    .andExpect(model().attribute("status", 409))
                    .andExpect(content().string(containsString("Código: 409")))
                    .andExpect(content().string(org.hamcrest.Matchers.not(containsString("ck_shipment_advice_probe"))));
            assertThat(storedRows()).isEqualTo(before);
        } finally {
            jdbc.execute("alter table shipment drop constraint ck_shipment_advice_probe");
        }
    }

    private String storedRows() {
        StringBuilder result = new StringBuilder();
        for (String table : new String[]{"customer", "agency", "shipment", "shipment_event", "complaint"}) {
            result.append(jdbc.queryForObject("select coalesce(jsonb_agg(to_jsonb(t) order by id)::text, '[]') "
                    + "from " + table + " t", String.class));
        }
        return result.toString();
    }

    @Test
    void rendersEveryModuleWithSharedLayoutAndStaticAssets() throws Exception {
        for (String route : new String[]{"/", "/cotizar", "/rastrear", "/login"}) {
            mvc.perform(get(route)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("/css/paway.css")));
        }
        TestUser admin = admin();
        for (String route : new String[]{"/admin", "/admin/envios/nuevo", "/admin/envios/1", "/admin/envios/1/editar"}) {
            mvc.perform(get(route).with(admin)).andExpect(status().isOk());
        }
        TestUser client = client();
        mvc.perform(get("/cliente").with(client)).andExpect(status().isOk());
        mvc.perform(get("/cliente/envios/nuevo").with(client)).andExpect(status().isOk());
        mvc.perform(get("/css/paway.css")).andExpect(status().isOk());
        mvc.perform(get("/js/paway.js")).andExpect(status().isOk());
    }

    @Test
    void createsEditsTracksAndCancelsTheSameShipment() throws Exception {
        TestUser admin = admin();
        RegisterForm owner = TestAccounts.form();
        TestUser ownerSession = client(owner);
        String ownerId = String.valueOf(customerId(owner));
        mvc.perform(shipmentPost("/admin/envios", admin, "Flujo integrado", ownerId))
                .andExpect(redirectedUrl("/admin"));
        Shipment shipment = shipments.search("Flujo integrado", null, "").getFirst();
        assertThat(shipment.total()).isEqualByComparingTo("49.50");
        assertThat(shipment.guide()).startsWith("PW-" + Year.now().getValue() + "-");

        mvc.perform(shipmentPost("/admin/envios/" + shipment.id(), admin, "Destinatario actualizado", ownerId))
                .andExpect(redirectedUrl("/admin"));
        assertThat(shipments.get(shipment.id()).guide()).isEqualTo(shipment.guide());
        assertThat(shipments.get(shipment.id()).recipient()).isEqualTo("Destinatario actualizado");

        mvc.perform(post("/admin/envios/" + shipment.id() + "/estado").with(admin)
                .param("status", "TRANSIT").param("observation", "Salida a destino."))
                .andExpect(redirectedUrl("/admin/envios/" + shipment.id()));
        mvc.perform(get("/rastrear").param("guide", " " + shipment.guide().toLowerCase() + " "))
                .andExpect(status().isOk()).andExpect(content().string(containsString("En tránsito")))
                .andExpect(content().string(containsString("Salida a destino.")));
        mvc.perform(get("/cliente").with(ownerSession))
                .andExpect(content().string(containsString(shipment.guide())))
                .andExpect(content().string(containsString(owner.getFullName())));
        mvc.perform(get("/cliente").with(client()))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString(shipment.guide()))));

        mvc.perform(post("/admin/envios/" + shipment.id() + "/anular").with(admin))
                .andExpect(redirectedUrl("/admin"));
        assertThat(shipments.get(shipment.id()).status()).isEqualTo(ShipmentStatus.CANCELLED);
        assertThat(shipments.get(shipment.id()).events()).hasSize(3);
        mvc.perform(get("/rastrear").param("guide", shipment.guide()))
                .andExpect(content().string(containsString("Anulado")));
        mvc.perform(get("/admin/envios/" + shipment.id() + "/editar").with(admin))
                .andExpect(status().isConflict());
        mvc.perform(post("/admin/envios/" + shipment.id() + "/estado").with(admin).param("status", "REGISTERED"))
                .andExpect(flash().attributeExists("error"));
        assertThat(shipments.get(shipment.id()).status()).isEqualTo(ShipmentStatus.CANCELLED);
    }

    @Test
    void rejectsAnEditFormOpenedBeforeAnotherChange() throws Exception {
        TestUser admin = admin();
        mvc.perform(shipmentPost("/admin/envios", admin, "Edición concurrente")).andExpect(redirectedUrl("/admin"));
        Shipment shipment = shipments.search("Edición concurrente", null, "").getFirst();
        mvc.perform(get("/admin/envios/" + shipment.id() + "/editar").with(admin))
                .andExpect(content().string(containsString("name=\"version\" value=\"" + shipment.version() + "\"")));

        mvc.perform(post("/admin/envios/" + shipment.id() + "/estado").with(admin)
                .param("status", "WAREHOUSE").param("observation", "Otro operador."));
        mvc.perform(shipmentPost("/admin/envios/" + shipment.id(), admin, "Datos viejos")
                .param("version", String.valueOf(shipment.version())))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasErrors("shipmentForm"))
                .andExpect(content().string(containsString("Otro usuario modificó este envío")));
        assertThat(shipments.get(shipment.id()).recipient()).isEqualTo("Edición concurrente");
        assertThat(shipments.get(shipment.id()).status()).isEqualTo(ShipmentStatus.WAREHOUSE);
    }

    @Test
    void retainsQuoteAcrossSignUpAndUsesTheSessionClient() throws Exception {
        TestUser session = new TestUser();
        RegisterForm form = TestAccounts.form();
        mvc.perform(post("/cotizar").with(session).param("province", "canete").param("district", "Asia")
                .param("category", "joyeria").param("weight", "1").param("quantity", "2")
                .param("requestShipment", "true")).andExpect(redirectedUrl("/login"));
        mvc.perform(AccountFlowTests.registration(session, form))
                .andExpect(redirectedUrl("/cliente/envios/nuevo"));
        mvc.perform(get("/cliente/envios/nuevo").with(session))
                .andExpect(status().isOk()).andExpect(content().string(containsString("value=\"Asia\" selected=\"selected\"")));
        mvc.perform(shipmentPost("/cliente/envios", session, "Cliente de la sesión"))
                .andExpect(redirectedUrl("/cliente"));
        Shipment created = shipments.search("Cliente de la sesión", null, "").getFirst();
        assertThat(created.clientId()).isEqualTo(customerId(form));
        assertThat(session.getAttribute("pendingQuote")).isNull();
        mvc.perform(get("/cliente").with(client()))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString(created.guide()))));
    }

    @Test
    void validatesOnServerAndDoesNotCreateInvalidShipments() throws Exception {
        TestUser admin = admin();
        int before = shipments.search("", null, "").size();
        mvc.perform(shipmentPost("/admin/envios", admin, "Invalid weight").with(request -> {
            request.setParameter("weight", "-1");
            return request;
        }))
                .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("shipmentForm", "weight"));
        mvc.perform(shipmentPost("/admin/envios", admin, "Invalid destination").with(request -> {
            request.setParameter("district", "Asia");
            return request;
        }))
                .andExpect(status().isOk()).andExpect(model().attributeHasErrors("shipmentForm"));
        mvc.perform(post("/cotizar").with(csrf()).param("province", "lima").param("district", "Miraflores")
                .param("category", "textil").param("weight", "abc").param("quantity", "1"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Ingresa un peso numérico válido.")));
        assertThat(shipments.search("", null, "")).hasSize(before);
    }

    @Test
    void restrictsPanelsToTheirAccountRoleAndLogsOut() throws Exception {
        mvc.perform(get("/admin")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/cliente")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/cliente/envios/nuevo")).andExpect(redirectedUrl("/login"));
        TestUser client = client();
        mvc.perform(get("/admin").with(client)).andExpect(redirectedUrl("/login"));
        mvc.perform(shipmentPost("/admin/envios", client, "Not allowed"))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(get("/cliente").with(admin())).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/cliente/envios/nuevo").with(admin())).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/logout").with(client)).andExpect(redirectedUrl("/"));
        assertThat(client.token()).isNull();
        mvc.perform(get("/cliente").with(client)).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/login").with(csrf()).param("profile", "admin")).andExpect(status().isOk())
                .andExpect(model().attribute("loginError", "Correo o contraseña incorrectos."));
    }

    @Test
    void distinguishesMissingGuidesAndProvidesDestinationApi() throws Exception {
        mvc.perform(get("/rastrear").param("guide", "FAKE-12345"))
                .andExpect(content().string(containsString("No encontramos un envío con esa guía.")))
                .andExpect(model().attributeDoesNotExist("shipment"));
        mvc.perform(get("/api/v1/destinos/huaral/distritos"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[1]").value("Chancay"));
        mvc.perform(get("/api/v1/destinos/unknown/distritos")).andExpect(status().isNotFound());
        mvc.perform(get("/admin/envios/999999").with(admin())).andExpect(status().isNotFound());
    }

    @Test
    void rendersReferenceMapOnlyForKnownActiveShipments() throws Exception {
        Shipment inTransit = shipments.get(1);
        mvc.perform(get("/rastrear").param("guide", inTransit.guide()))
                .andExpect(model().attributeExists("trackingLocation"))
                .andExpect(content().string(containsString("data-tracking-map")))
                .andExpect(content().string(containsString("no es seguimiento GPS en tiempo real")));
        mvc.perform(get("/rastrear").param("guide", shipments.get(2).guide()))
                .andExpect(content().string(containsString("Destino: Asia")));
        mvc.perform(get("/rastrear").param("guide", "UNKNOWN"))
                .andExpect(model().attributeDoesNotExist("trackingLocation"))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("data-tracking-map"))));
    }

    @Test
    void filtersAndPaginatesAdministrativeResults() throws Exception {
        TestUser admin = admin();
        for (int i = 0; i < 6; i++) {
            mvc.perform(shipmentPost("/admin/envios", admin, "Paginación " + i)).andExpect(redirectedUrl("/admin"));
        }
        mvc.perform(get("/admin").with(admin).param("q", "Paginación").param("page", "2"))
                .andExpect(status().isOk()).andExpect(model().attribute("resultCount", 6))
                .andExpect(model().attribute("pages", 2)).andExpect(model().attribute("page", 2));
        mvc.perform(get("/admin").with(admin).param("q", "Paginación").param("status", "DELIVERED"))
                .andExpect(status().isOk()).andExpect(model().attribute("resultCount", 0));
    }
}
