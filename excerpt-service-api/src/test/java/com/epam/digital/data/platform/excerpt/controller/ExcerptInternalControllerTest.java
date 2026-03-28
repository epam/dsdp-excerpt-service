package com.epam.digital.data.platform.excerpt.controller;

import com.epam.digital.data.platform.excerpt.core.repository.ExcerptTemplateRepository;
import com.epam.digital.data.platform.excerpt.dao.ExcerptTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ControllerTest(ExcerptInternalController.class)
class ExcerptInternalControllerTest {
  static final String BASE_URL = "/internal-api/excerpts";
  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private ExcerptTemplateRepository repository;

  @Autowired
  private ObjectMapper objectMapper;

  @Test
  void getExcerption_found() throws Exception {
    UUID id = UUID.randomUUID();
    ExcerptTemplate template = new ExcerptTemplate();
    template.setId(id);
    template.setTemplate("Test Template");

    when(repository.findById(id)).thenReturn(Optional.of(template));

    mockMvc.perform(get(BASE_URL + "/{id}", id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(id.toString()))
        .andExpect(jsonPath("$.template").value("Test Template"));
  }

  @Test
  void getExcerption_notFound() throws Exception {
    UUID id = UUID.randomUUID();
    when(repository.findById(id)).thenReturn(Optional.empty());

    mockMvc.perform(get(BASE_URL + "/{id}", id))
        .andExpect(status().isNotFound());
  }

  @Test
  void saveExcerption_created() throws Exception {
    ExcerptTemplate template = new ExcerptTemplate();
    template.setTemplate("New Template");

    ExcerptTemplate saved = new ExcerptTemplate();
    saved.setId(UUID.randomUUID());
    saved.setTemplate("New Template"); // <-- set on the returned object

    when(repository.save(any(ExcerptTemplate.class))).thenReturn(saved);

    mockMvc.perform(post(BASE_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(template)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(saved.getId().toString()))
        .andExpect(jsonPath("$.template").value("New Template"));

  }

  @Test
  void deleteExcerption_noContent() throws Exception {
    UUID id = UUID.randomUUID();
    when(repository.existsById(id)).thenReturn(true);

    mockMvc.perform(delete(BASE_URL + "/{id}", id))
        .andExpect(status().isNoContent());

    verify(repository).deleteById(id);
  }

  @Test
  void deleteExcerption_notFound() throws Exception {
    UUID id = UUID.randomUUID();
    when(repository.existsById(id)).thenReturn(false);

    mockMvc.perform(delete(BASE_URL + "/{id}", id))
        .andExpect(status().isNotFound());

    verify(repository, never()).deleteById(id);
  }
}

