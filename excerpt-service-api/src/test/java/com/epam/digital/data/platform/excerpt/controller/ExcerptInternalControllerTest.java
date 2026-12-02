package com.epam.digital.data.platform.excerpt.controller;

import com.epam.digital.data.platform.excerpt.core.repository.ExcerptTemplateRepository;
import com.epam.digital.data.platform.excerpt.dao.ExcerptTemplate;
import com.epam.digital.data.platform.excerpt.mapper.ExcerptTemplateMapperImpl;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.json.JsonMapper;
import java.time.LocalDateTime;
import java.util.Optional;
import org.mockito.ArgumentCaptor;
import static org.assertj.core.api.Assertions.assertThat;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ControllerTest(ExcerptInternalController.class)
@Import(ExcerptTemplateMapperImpl.class)
class ExcerptInternalControllerTest {
  static final String BASE_URL = "/internal-api/excerpts";
  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private ExcerptTemplateRepository repository;

  @Autowired
  private JsonMapper jsonMapper;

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
            .content(jsonMapper.writeValueAsString(template)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(saved.getId().toString()))
        .andExpect(jsonPath("$.template").value("New Template"));

  }

  @Test
  void saveExcerption_mapsEveryFieldThroughEntityAndBack() throws Exception {
    UUID id = UUID.randomUUID();
    String body = """
        {"id":"%s","templateName":"name","template":"body","createdAt":"2026-01-02T03:04:05",
         "updatedAt":"2026-02-03T04:05:06","checksum":"sum","templateType":"pdf"}
        """.formatted(id);
    ArgumentCaptor<ExcerptTemplate> captor = ArgumentCaptor.forClass(ExcerptTemplate.class);
    when(repository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

    mockMvc.perform(post(BASE_URL).contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(id.toString()))
        .andExpect(jsonPath("$.templateName").value("name"))
        .andExpect(jsonPath("$.template").value("body"))
        .andExpect(jsonPath("$.createdAt").value("2026-01-02T03:04:05"))
        .andExpect(jsonPath("$.updatedAt").value("2026-02-03T04:05:06"))
        .andExpect(jsonPath("$.checksum").value("sum"))
        .andExpect(jsonPath("$.templateType").value("pdf"));

    ExcerptTemplate entity = captor.getValue();
    assertThat(entity.getId()).isEqualTo(id);
    assertThat(entity.getTemplateName()).isEqualTo("name");
    assertThat(entity.getTemplate()).isEqualTo("body");
    assertThat(entity.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 1, 2, 3, 4, 5));
    assertThat(entity.getUpdatedAt()).isEqualTo(LocalDateTime.of(2026, 2, 3, 4, 5, 6));
    assertThat(entity.getChecksum()).isEqualTo("sum");
    assertThat(entity.getTemplateType()).isEqualTo("pdf");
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

