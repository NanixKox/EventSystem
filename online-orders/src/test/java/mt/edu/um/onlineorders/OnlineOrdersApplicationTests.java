package mt.edu.um.onlineorders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Test calego przeplywu: produkt -> zamowienie -> wysylka -> anulowanie oraz odrzucenie. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OnlineOrdersApplicationTests {

    @Autowired
    MockMvc mvc;

    private static final String PRODUCT = """
            {"productCode":"T-1","name":"Test","description":"d","price":9.99,"defaultInventory":5}""";

    private static String order(int qty) {
        return """
                {"productCode":"T-1","quantity":%d,"customerEmail":"a@b.com","shippingAddress":"Valletta"}"""
                .formatted(qty);
    }

    @Test
    void fullWorkflow() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(PRODUCT))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/inventory")).andExpect(jsonPath("$[0].onHand").value(5));

        // zamowienie 2 szt. -> od razu SHIPPED, magazyn 3
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(order(2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SHIPPED"))
                .andExpect(jsonPath("$.inventoryStatus").value("RESERVED"))
                .andExpect(jsonPath("$.shippingStatus").value("CREATED"));
        mvc.perform(get("/api/inventory")).andExpect(jsonPath("$[0].onHand").value(3));

        // za duze zamowienie -> INVENTORY_REJECTED, magazyn bez zmian
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(order(99)))
                .andExpect(jsonPath("$.status").value("INVENTORY_REJECTED"));
        mvc.perform(get("/api/inventory")).andExpect(jsonPath("$[0].onHand").value(3));

        // anulowanie wysylki -> towar wraca, zamowienie CANCELLED
        mvc.perform(put("/api/shipments/1/cancel")).andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(get("/api/inventory")).andExpect(jsonPath("$[0].onHand").value(5));
        mvc.perform(get("/api/orders")).andExpect(jsonPath("$[0].status").value("CANCELLED"))
                .andExpect(jsonPath("$[0].inventoryStatus").value("RELEASED"));

        mvc.perform(put("/api/shipments/999/cancel")).andExpect(status().isNotFound());
        mvc.perform(get("/api/notifications")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7));
    }
}
