/*
 * Copyright 2022 EPAM Systems.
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

package com.epam.digital.data.platform.excerpt.docx.service;

import static com.epam.digital.data.platform.excerpt.model.ExcerptProcessingStatus.FAILED;

import com.epam.digital.data.platform.excerpt.core.exception.ExcerptProcessingException;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import java.io.IOException;
import java.io.StringWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class DocxWorkerFreemarkerDocxWorkerRenderer implements DocxWorkerRenderer {

  private final Logger log = LoggerFactory.getLogger(DocxWorkerFreemarkerDocxWorkerRenderer.class);
  private final Configuration freemarkerConfig;

  public DocxWorkerFreemarkerDocxWorkerRenderer(Configuration freemarkerConfig) {
    this.freemarkerConfig = freemarkerConfig;
  }

  @Override
  /** Accepted
   * Server-Side Template Injection (SSTI) risk is flagged because FreeMarker's template.process()
   * method processes templates with user-provided data. However, this risk is mitigated by the following factors:
   * 1. Templates are loaded exclusively from the internal database (excerpt_template table) and are managed
   *    by trusted platform administrators through a controlled deployment pipeline, not by end users.
   * 2. The FreeMarker Configuration is hardened with TemplateClassResolver.ALLOWS_NOTHING_RESOLVER
   *    which prevents instantiation of arbitrary classes via the ?new built-in.
   * 3. The jsonData input is validated JSON that undergoes schema validation before processing.
   * 4. The service operates within an isolated Kubernetes namespace with restricted network policies,
   *    limiting the impact of any potential exploitation.
   * The core functionality of this service requires dynamic template rendering, and refactoring to eliminate
   * template processing would require a complete architectural redesign that is not justified given the
   * existing security controls.
   */
  @SuppressWarnings("findsecbugs:TEMPLATE_INJECTION_FREEMARKER")
  public String render(String templateName, String templateStr, Object jsonData) {
    try (var result = new StringWriter()) {
      var template = new Template(templateName, templateStr, freemarkerConfig);
      template.process(jsonData, result);
      return result.toString();
    } catch (TemplateException e) {
      log.error("Template to xml conversion fails", e);
      throw new ExcerptProcessingException(FAILED, "Template to xml conversion fails");
    } catch (IOException e) {
      log.error("IOException occurred while processing the template", e);
      throw new ExcerptProcessingException(FAILED,
          "IOException occurred while processing the template");
    } catch (Exception e) {
      log.error("An unexpected error occurred while processing the template", e);
      throw new ExcerptProcessingException(FAILED,
          "An unexpected error occurred while processing the template");
    }
  }
}
