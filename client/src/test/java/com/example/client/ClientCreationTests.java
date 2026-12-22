package com.example.client;

import com.example.client.repositories.ClientRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClientCreationTests {
    @Autowired MockMvc mvc;
    @Autowired ClientRepository repository;

    @Test
    void databaseGeneratesIdentifier() throws Exception {
        long count = repository.count();
        mvc.perform(post("/api/client").contentType("application/json")
            .content("{\"id\":42,\"nom\":\"Test\",\"age\":25}"))
            .andExpect(status().isOk());
        assertEquals(count + 1, repository.count());
        assertFalse(repository.existsById(42L));
    }
}
