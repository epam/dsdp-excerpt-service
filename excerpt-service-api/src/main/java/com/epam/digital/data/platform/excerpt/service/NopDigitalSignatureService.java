/*
 * Copyright 2026 EPAM Systems.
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

import com.epam.digital.data.platform.excerpt.model.ExcerptEventDto;
import com.epam.digital.data.platform.storage.form.dto.FormDataDto;

/**
 * No-operation implementation of {@link DigitalSignatureService}.
 * Used when {@code digital-signature.provider=nop} to skip actual signature verification.
 */
public class NopDigitalSignatureService implements DigitalSignatureService {

  @Override
  public void checkSignature(ExcerptEventDto data, String key, String processInstanceId, String accessToken) {
    // no-op: skip signature verification
  }

  @Override
  public FormDataDto saveSignature(String key, String processInstanceId, String accessToken) {
    // no-op: skip signature storage
    return FormDataDto.builder().build();
  }
}

