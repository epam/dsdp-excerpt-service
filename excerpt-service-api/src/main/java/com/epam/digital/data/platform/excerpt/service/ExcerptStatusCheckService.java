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

package com.epam.digital.data.platform.excerpt.service;

import com.epam.digital.data.platform.excerpt.core.repository.ExcerptRecordRepository;
import com.epam.digital.data.platform.excerpt.exception.ExcerptNotFoundException;
import com.epam.digital.data.platform.excerpt.exception.InvalidKeycloakIdException;
import com.epam.digital.data.platform.excerpt.model.StatusDto;
import com.epam.digital.data.platform.starter.security.jwt.JwtSecurityContextUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ExcerptStatusCheckService {

  private final ExcerptRecordRepository excerptRecordRepository;
  private final JwtSecurityContextUtils jwtSecurityContextUtils;
  @Value("${platform.security.bpms-system-user-client-id}")
  private String systemUserClientId;

  public ExcerptStatusCheckService(
      ExcerptRecordRepository excerptRecordRepository,
      JwtSecurityContextUtils jwtSecurityContextUtils) {
    this.excerptRecordRepository = excerptRecordRepository;
    this.jwtSecurityContextUtils = jwtSecurityContextUtils;
  }

  public StatusDto getStatus(UUID id) {
    var excerptRecord =
        excerptRecordRepository
            .findById(id)
            .orElseThrow(() -> new ExcerptNotFoundException("Record " + id + " not found"));

    validateAccess(excerptRecord.getKeycloakId());

    return new StatusDto(excerptRecord.getStatus(), excerptRecord.getStatusDetails());
  }

  private void validateAccess(String ownerKeycloakId) {
    var claims = jwtSecurityContextUtils.getJwtClaimsDto()
        .orElseThrow(() -> new InvalidKeycloakIdException("JWT claims are not present in security context"));

    if (systemUserClientId.equals(claims.getIssuedFor())) {
      return;
    }

    var requestKeycloakId = jwtSecurityContextUtils.getKeycloakUserId()
        .orElseThrow(() -> new InvalidKeycloakIdException("KeycloakId is not present in security context"));

    if (!ownerKeycloakId.equals(requestKeycloakId)) {
      throw new InvalidKeycloakIdException("KeycloakId does not match one stored in database");
    }
  }
}
