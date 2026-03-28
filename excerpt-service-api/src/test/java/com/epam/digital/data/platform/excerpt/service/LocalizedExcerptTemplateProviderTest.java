/*
 * Copyright 2024 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.epam.digital.data.platform.excerpt.service;

import com.epam.digital.data.platform.excerpt.core.exception.ExcerptProcessingException;
import com.epam.digital.data.platform.excerpt.core.repository.ExcerptTemplateRepository;
import com.epam.digital.data.platform.excerpt.dao.ExcerptTemplate;
import com.epam.digital.data.platform.excerpt.model.ExcerptEventDto;
import com.epam.digital.data.platform.excerpt.model.ExcerptProcessingStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LocalizedExcerptTemplateProviderTest {

  private static final String LOCALE_LANGUAGE = "en";

  private LocalizedExcerptTemplateProvider instance;

  @Mock
  public ExcerptTemplateRepository excerptTemplateRepository;

  @BeforeEach
  void beforeEach() {
    instance = new LocalizedExcerptTemplateProvider(excerptTemplateRepository, LOCALE_LANGUAGE);
  }

  @Test
  void expectTemplateReturnedByPassedLanguage() {
    var templateFromDb = new ExcerptTemplate();
    templateFromDb.setTemplateType("pdf");
    templateFromDb.setTemplateName("test_type-fr");
    when(excerptTemplateRepository.findFirstByTemplateName("test_type-fr"))
            .thenReturn(Optional.of(templateFromDb));
    var excerptEvent = new ExcerptEventDto("test_type", new HashMap<>(), false, "fr");

    var actual = instance.getLocalizedTemplate(excerptEvent);

    assertThat(actual).isEqualTo(templateFromDb);
  }

  @Test
  void expectTemplateReturnedByDefaultLanguageIfNotPassed() {
    var templateFromDb = new ExcerptTemplate();
    templateFromDb.setTemplateType("pdf");
    templateFromDb.setTemplateName("test_type-en");
    when(excerptTemplateRepository.findFirstByTemplateName("test_type-en"))
            .thenReturn(Optional.of(templateFromDb));
    var excerptEvent = new ExcerptEventDto("test_type", new HashMap<>(), false, null);

    var actual = instance.getLocalizedTemplate(excerptEvent);

    assertThat(actual).isEqualTo(templateFromDb);
  }

  @Test
  void expectTemplateReturnedByDefaultLanguageIfPassedNotFound() {
    when(excerptTemplateRepository.findFirstByTemplateName("test_type-fr"))
            .thenReturn(Optional.empty());
    var templateFromDb = new ExcerptTemplate();
    templateFromDb.setTemplateType("pdf");
    templateFromDb.setTemplateName("test_type-en");
    when(excerptTemplateRepository.findFirstByTemplateName("test_type-en"))
            .thenReturn(Optional.of(templateFromDb));
    var excerptEvent = new ExcerptEventDto("test_type", new HashMap<>(), false, "fr");

    var actual = instance.getLocalizedTemplate(excerptEvent);

    assertThat(actual).isEqualTo(templateFromDb);
  }

  @Test
  void expectTemplateReturnedWithoutLanguageIfNotFoundLocalized() {
    var templateFromDb = new ExcerptTemplate();
    templateFromDb.setTemplateType("pdf");
    templateFromDb.setTemplateName("test_type");
    when(excerptTemplateRepository.findFirstByTemplateName("test_type-fr"))
        .thenReturn(Optional.empty());
    when(excerptTemplateRepository.findFirstByTemplateName("test_type-en"))
            .thenReturn(Optional.empty());
    when(excerptTemplateRepository.findFirstByTemplateName("test_type"))
        .thenReturn(Optional.of(templateFromDb));
    var excerptEvent = new ExcerptEventDto("test_type", new HashMap<>(), false, "fr");

    var actual = instance.getLocalizedTemplate(excerptEvent);

    assertThat(actual).isEqualTo(templateFromDb);
  }

  @Test
  void expectExceptionIfNotFoundAnyExcerpt() {
    var templateFromDb = new ExcerptTemplate();
    templateFromDb.setTemplateType("pdf");
    templateFromDb.setTemplateName("test_type");
    when(excerptTemplateRepository.findFirstByTemplateName("test_type-fr"))
            .thenReturn(Optional.empty());
    when(excerptTemplateRepository.findFirstByTemplateName("test_type-en"))
            .thenReturn(Optional.empty());
    when(excerptTemplateRepository.findFirstByTemplateName("test_type"))
            .thenReturn(Optional.empty());
    var excerptEvent = new ExcerptEventDto("test_type", new HashMap<>(), false, "fr");

    var actualException =
        assertThrows(
            ExcerptProcessingException.class, () -> instance.getLocalizedTemplate(excerptEvent));
    assertThat(actualException.getMessage())
        .isEqualTo(
            "Template 'test_type' not found neither for specified lang, default lang or default template");
    assertThat(actualException.getStatus()).isEqualTo(ExcerptProcessingStatus.FAILED);
  }
}
