package com.example.client;

import com.example.client.controllers.ClientController;
import com.example.client.entities.Client;
import com.example.client.services.ClientService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ClientController.class)
class ClientCreationTests {
    @Autowired MockMvc mvc;
    @MockBean ClientService service;

    @Test
    void databaseGeneratesIdentifier() throws Exception {
        mvc.perform(post("/api/client").contentType("application/json")
            .content("{\"id\":42,\"nom\":\"Test\",\"age\":25}"))
            .andExpect(status().isOk());
        var captor = ArgumentCaptor.forClass(Client.class);
        verify(service).addClient(captor.capture());
        assertNull(captor.getValue().getId());
        assertEquals("Test", captor.getValue().getNom());
        assertEquals(25f, captor.getValue().getAge());
    }
}
