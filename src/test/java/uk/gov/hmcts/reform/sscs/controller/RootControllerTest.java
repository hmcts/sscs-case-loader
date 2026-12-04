package uk.gov.hmcts.reform.sscs.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class RootControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        final RootController controller = new RootController();
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void root() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());
    }
}
