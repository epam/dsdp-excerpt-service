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
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.Function;

import static com.epam.digital.data.platform.excerpt.model.ExcerptProcessingStatus.FAILED;

@Component
public class LocalizedExcerptTemplateProvider {

  private final Logger log = LoggerFactory.getLogger(LocalizedExcerptTemplateProvider.class);

  private final ExcerptTemplateRepository excerptTemplateRepository;

  private final String localeLanguage;

  public LocalizedExcerptTemplateProvider(
      ExcerptTemplateRepository excerptTemplateRepository,
      @Value("${locale.language:uk}") String localeLanguage) {
    this.excerptTemplateRepository = excerptTemplateRepository;
    this.localeLanguage = localeLanguage;
  }

  public ExcerptTemplate getLocalizedTemplate(ExcerptEventDto excerptEventDto) {
    var excerptType = excerptEventDto.getExcerptType();
    var excerptLanguage = excerptEventDto.getExcerptLanguage();
    var templateForEventLang = getTemplateForLang(excerptType, excerptLanguage);
    if (templateForEventLang.isPresent()) {
      return templateForEventLang.get();
    }
    log.warn("Template not found for lang={}, falling back to default lang={}: excerptType={}", excerptLanguage, localeLanguage, excerptType);
    var templateForDefaultLang = getTemplateForLang(excerptType, localeLanguage);
    if (templateForDefaultLang.isPresent()) {
      return templateForDefaultLang.get();
    }
    log.warn("Template not found for default lang={}, falling back to bare template: excerptType={}", localeLanguage, excerptType);
    return excerptTemplateRepository
        .findFirstByTemplateName(excerptType)
        .orElseThrow(
            () ->
                new ExcerptProcessingException(
                    FAILED,
                    String.format(
                        "Template '%s' not found neither for specified lang, default lang or default template",
                        excerptType)));
  }

  private Optional<ExcerptTemplate> getTemplateForLang(String excerptType, String language) {
    return Optional.ofNullable(language)
        .filter(StringUtils::isNotBlank)
        .map(
            lang -> {
              var localizedExcerptType = String.format("%s-%s", excerptType, lang);
              log.debug("Searching for template {}", localizedExcerptType);
              return excerptTemplateRepository.findFirstByTemplateName(localizedExcerptType);
            })
        .flatMap(Function.identity());
  }
}
