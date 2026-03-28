/*
 * Copyright 2021 EPAM Systems.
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

package com.epam.digital.data.platform.excerpt.pdf.listener;

import static org.mockito.Mockito.verify;

import com.epam.digital.data.platform.excerpt.core.model.ExcerptWorkerEventDto;
import com.epam.digital.data.platform.excerpt.model.Request;
import com.epam.digital.data.platform.excerpt.pdf.service.PdfWorkerExcerptService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PdfWorkerExcerptListenerTest {

  PdfWorkerExcerptListener instance;

  @Mock
  PdfWorkerExcerptService pdfWorkerExcerptService;

  @BeforeEach
  void setup() {
    instance = new PdfWorkerExcerptListener(pdfWorkerExcerptService);
  }

  @Test
  void callService() {
    var input = new Request<ExcerptWorkerEventDto>();

    instance.generate(input);

    verify(pdfWorkerExcerptService).generateExcerpt(input.getPayload());
  }
}
