# excerpt-service-api

![Version: 1.0.0](https://img.shields.io/badge/Version-1.0.0-informational?style=flat-square) ![Type: application](https://img.shields.io/badge/Type-application-informational?style=flat-square) ![AppVersion: 1.0.1](https://img.shields.io/badge/AppVersion-1.0.1-informational?style=flat-square)

Helm chart for Java application/service deploying

**Homepage:** <https://www.epam.com>

## Maintainers

| Name | Email | Url |
| ---- | ------ | --- |
| OSD-DDM |  |  |

## Source Code

* <https://github.com>

## Values

| Key | Type | Default | Description |
|-----|------|---------|-------------|
| auditchecker.enabled | bool | `true` |  |
| auditchecker.image.pullPolicy | string | `"IfNotPresent"` |  |
| auditchecker.image.repository | string | `"busybox"` |  |
| auditchecker.image.tag | float | `1.32` |  |
| auditchecker.securityContext.allowPrivilegeEscalation | bool | `false` |  |
| auditchecker.securityContext.runAsGroup | int | `1000` |  |
| auditchecker.securityContext.runAsNonRoot | bool | `true` |  |
| auditchecker.securityContext.runAsUser | int | `1000` |  |
| clusterName | string | `""` |  |
| config.audit.kafka.schemaRegistryUrl | string | `""` |  |
| config.camunda.asyncResponseTimeout | int | `10000` |  |
| config.camunda.dateFormat | string | `"yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"` |  |
| config.camunda.disableAutoFetching | bool | `false` |  |
| config.camunda.disableBackoffStrategy | bool | `true` |  |
| config.camunda.lockDuration | int | `300000` |  |
| config.camunda.maxTasks | int | `10` |  |
| config.camunda.url | string | `"http://bpms:8080/api"` |  |
| config.camunda.workerId | string | `"excerpt-worker-${random.uuid}"` |  |
| config.datasource.connectionTimeout | int | `30000` |  |
| config.datasource.maxPoolSize | int | `10` |  |
| config.digitalDocumentService.url | string | `"http://digital-document-service:8080"` |  |
| config.dso.url | string | `"http://digital-signature-ops:8080"` |  |
| config.logging.aspect.enabled | bool | `false` |  |
| config.server.max-http-request-header-size | string | `"32KB"` |  |
| config.storage.applicationContext.type | string | `"external"` |  |
| config.storage.externalContext.service.baseUrl | string | `"http://application-external-context:8080/v1alpha/applications"` |  |
| config.tracing.samplingProbability | float | `0.1` |  |
| container.extraEnvVars | string | `""` |  |
| container.extraVolumeMounts | string | `""` |  |
| container.extraVolumes | string | `""` |  |
| container.livenessProbe | string | `"httpGet:\n  path: /actuator/health/liveness\n  port: {{ .Values.container.port }}\n  httpHeaders:\n    - name: X-B3-Sampled\n      value: \"0\"\nfailureThreshold: 1\ninitialDelaySeconds: 180\nperiodSeconds: 20\nsuccessThreshold: 1\ntimeoutSeconds: 5\n"` |  |
| container.port | int | `8080` |  |
| container.readinessProbe | string | `"httpGet:\n  path: /actuator/health/readiness\n  port: {{ .Values.container.port }}\n  httpHeaders:\n    - name: X-B3-Sampled\n      value: \"0\"\nfailureThreshold: 30\ninitialDelaySeconds: 30\nperiodSeconds: 10\nsuccessThreshold: 1\ntimeoutSeconds: 1\n"` |  |
| container.resources.limits | object | `{}` |  |
| container.resources.requests | object | `{}` |  |
| container.securityContext | object | `{}` |  |
| dbchecker.enabled | bool | `true` |  |
| dbchecker.image.pullPolicy | string | `"IfNotPresent"` |  |
| dbchecker.image.repository | string | `"busybox"` |  |
| dbchecker.image.tag | float | `1.32` |  |
| dbchecker.securityContext.allowPrivilegeEscalation | bool | `false` |  |
| dbchecker.securityContext.runAsGroup | int | `1000` |  |
| dbchecker.securityContext.runAsNonRoot | bool | `true` |  |
| dbchecker.securityContext.runAsUser | int | `1000` |  |
| dnsPolicy | string | `""` |  |
| extraInitContainers | string | `""` |  |
| extraTrafficExcludeOutboundPorts | string | `"6379,9093,26379,26380,6380,5432,9092,9000"` |  |
| global.deploymentMode | string | `nil` |  |
| global.deploymentStrategy | string | `"Recreate"` |  |
| global.imagePullSecrets | list | `[]` |  |
| global.imageRegistry | string | `nil` |  |
| hpa.enabled | bool | `false` |  |
| hpa.maxReplicas | int | `3` |  |
| hpa.minReplicas | int | `1` |  |
| image.pullPolicy | string | `"Always"` |  |
| image.pullSecrets[0] | string | `"regcred"` |  |
| image.repository | string | `"excerpt-service-api"` |  |
| image.tag | string | `"latest"` |  |
| istio.sidecar.enabled | bool | `true` |  |
| istio.sidecar.requestsLimitsEnabled | bool | `true` |  |
| istio.sidecar.resources.limits | object | `{}` |  |
| istio.sidecar.resources.requests | object | `{}` |  |
| kafka.bootstrapServers | string | `""` |  |
| kafka.clusterName | string | `"kafka-cluster"` |  |
| kafka.numPartitions | int | `15` |  |
| kafka.replicationFactor | int | `1` |  |
| kafka.schemaRegistrySecretName | string | `""` |  |
| kafka.secretName | string | `""` |  |
| kafka.ssl.certType | string | `"PEM"` |  |
| kafka.ssl.enabled | bool | `true` |  |
| kafka.sslCertType | string | `"PEM"` |  |
| kafkachecker.enabled | bool | `true` |  |
| kafkachecker.image.pullPolicy | string | `"IfNotPresent"` |  |
| kafkachecker.image.repository | string | `"busybox"` |  |
| kafkachecker.image.tag | float | `1.32` |  |
| kafkachecker.securityContext.allowPrivilegeEscalation | bool | `false` |  |
| kafkachecker.securityContext.runAsGroup | int | `1000` |  |
| kafkachecker.securityContext.runAsNonRoot | bool | `true` |  |
| kafkachecker.securityContext.runAsUser | int | `1000` |  |
| keycloak.certificatesEndpoint | string | `"/protocol/openid-connect/certs"` |  |
| keycloak.externalTaskUser.clientId | string | `"external-task-user"` |  |
| keycloak.externalTaskUser.secretName | string | `"keycloak-client-external-task-user-realm-admin-secret"` |  |
| keycloak.realms.admin | string | `"admin"` |  |
| keycloak.realms.mygov-biz | string | `"mygov-biz-portal"` |  |
| keycloak.url | string | `""` |  |
| nodeSelector | object | `{}` |  |
| otelExporter.endpoint | string | `"http://jaeger-collector.opentelemetry-operator:4318/v1/traces"` |  |
| podSecurityContext | object | `{}` |  |
| postgres.appSecretName | string | `"postgresql-app-secrets"` |  |
| postgres.database | string | `"excerpt"` |  |
| postgres.databaseOverride | string | `""` |  |
| postgres.host | string | `""` |  |
| postgres.integrationSecretName | string | `"postgresql-connection-details"` |  |
| postgres.port | string | `""` |  |
| replicas | string | `""` |  |
| s3.buckets.excerptTemplatesBucket.name | string | `"excerpt-templates"` |  |
| s3.buckets.excerptTemplatesBucket.nameOverride | string | `""` |  |
| s3.buckets.fileExcerptBucket.name | string | `"file-excerpt-bucket"` |  |
| s3.buckets.fileExcerptBucket.nameOverride | string | `""` |  |
| s3.certSecretKey | string | `""` |  |
| s3.certSecretName | string | `""` |  |
| s3.host | string | `""` |  |
| s3.transportProtocol | string | `"http"` |  |
| schedulerName | string | `""` |  |
| service.port | int | `8080` |  |
| serviceAccount.create | bool | `true` |  |
| serviceMonitor.enabled | bool | `false` |  |
| serviceMonitor.interval | string | `"15s"` |  |
| serviceMonitor.scrapePath | string | `"/actuator/prometheus"` |  |
| terminationGracePeriodSeconds | int | `30` |  |