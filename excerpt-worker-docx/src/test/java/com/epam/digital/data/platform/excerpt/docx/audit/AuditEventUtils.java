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

package com.epam.digital.data.platform.excerpt.docx.audit;

import com.epam.digital.data.platform.starter.audit.model.AuditSourceInfo;
import com.epam.digital.data.platform.starter.audit.model.AuditUserInfo;

public final class AuditEventUtils {

  public static final String SOURCE_SYSTEM = "system";
  public static final String SOURCE_APPLICATION = "source_app";
  public static final String BUSINESS_PROCESS = "bp";
  public static final String BUSINESS_ACTIVITY = "act";
  public static final String USER_DRFO = "1010101014";
  public static final String USER_KEYCLOAK_ID = "496fd2fd-3497-4391-9ead-41410522d06f";
  public static final String USER_NAME = "Сидоренко Василь Леонідович";
  public static final String PREFERRED_USERNAME = "automation_user";

  private AuditEventUtils() {}

  public static AuditSourceInfo createSourceInfo() {
    return AuditSourceInfo.AuditSourceInfoBuilder.anAuditSourceInfo()
            .system(SOURCE_SYSTEM)
            .application(SOURCE_APPLICATION)
            .businessProcess(BUSINESS_PROCESS)
            .businessActivity(BUSINESS_ACTIVITY)
            .build();
  }

  public static AuditUserInfo createUserInfo() {
    return AuditUserInfo.AuditUserInfoBuilder.anAuditUserInfo()
            .userKeycloakId(USER_KEYCLOAK_ID)
            .userName(PREFERRED_USERNAME)
            .build();
  }
}
