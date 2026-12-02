{{- define "excerpt-service-api.certificate.kafkaSecretName" -}}
{{- printf "%s-client-tls-kafka" (include "excerpt-service-api.name" .) | trunc 63 | trimSuffix "-" -}}
{{- end }}
{{- define "excerpt-service-api.certificate.postgresSecretName" -}}
{{- printf "%s-client-tls-postgres" (include "excerpt-service-api.name" .) | trunc 63 | trimSuffix "-" -}}
{{- end }}
stop{{- define "excerpt-service-api.name" }}
{{- default .Chart.Name .Values.nameOverride | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "excerpt-service-api.chart" }}
{{- printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "excerpt-service-api.labels" }}
helm.sh/chart: {{ include "excerpt-service-api.chart" . }}
{{ include "excerpt-service-api.selectorLabels" . }}
{{- if .Chart.AppVersion }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
{{- end }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
{{- end }}

{{- define "excerpt-service-api.selectorLabels" }}
app.kubernetes.io/name: {{ include "excerpt-service-api.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end }}

{{- define "excerpt-service-api.serviceAccountName" }}
{{- if .Values.serviceAccount.create }}
{{- default (include "excerpt-service-api.name" .) .Values.serviceAccount.name }}
{{- else }}
{{- default "default" .Values.serviceAccount.name }}
{{- end }}
{{- end }}

{{- define "keycloak.urlPrefix" }}
{{- printf "%s%s%s" .Values.keycloak.url "/realms/" .Release.Namespace }}
{{- end }}

{{- define "keycloak.externalTaskUserTargetRealm" -}}
{{- printf "%s-%s" .Release.Namespace .Values.keycloak.realms.admin }}
{{- end -}}

{{- define "issuer.mygov-biz" }}
{{- printf "%s-%s" (include "keycloak.urlPrefix" .) (index .Values.keycloak.realms "mygov-biz") }}
{{- end }}

{{- define "issuer.admin" }}
{{- printf "%s-%s" (include "keycloak.urlPrefix" .) .Values.keycloak.realms.admin }}
{{- end }}

{{- define "issuer.officer-portal" -}}
{{- printf "%s-%s" (include "keycloak.urlPrefix" .) .Values.keycloak.realms.officerPortal -}}
{{- end }}

{{- define "jwksUri.mygov-biz" }}
{{- printf "%s-%s%s" (include "keycloak.urlPrefix" .) (index .Values.keycloak.realms "mygov-biz") .Values.keycloak.certificatesEndpoint }}
{{- end }}

{{- define "jwksUri.admin" }}
{{- printf "%s-%s%s" (include "keycloak.urlPrefix" .) .Values.keycloak.realms.admin .Values.keycloak.certificatesEndpoint }}
{{- end }}

{{- define "jwksUri.officer-portal" -}}
{{- printf "%s-%s%s" (include "keycloak.urlPrefix" .) .Values.keycloak.realms.officerPortal .Values.keycloak.certificatesEndpoint -}}
{{- end }}

{{- define "excerpt-service-api.istioResources" }}
{{- if .Values.istio.sidecar.resources.limits.cpu }}
sidecar.istio.io/proxyCPULimit: {{ .Values.istio.sidecar.resources.limits.cpu | quote }}
{{- end }}
{{- if .Values.istio.sidecar.resources.limits.memory }}
sidecar.istio.io/proxyMemoryLimit: {{ .Values.istio.sidecar.resources.limits.memory | quote }}
{{- end }}
{{- if .Values.istio.sidecar.resources.requests.cpu }}
sidecar.istio.io/proxyCPU: {{ .Values.istio.sidecar.resources.requests.cpu | quote }}
{{- end }}
{{- if .Values.istio.sidecar.resources.requests.memory }}
sidecar.istio.io/proxyMemory: {{ .Values.istio.sidecar.resources.requests.memory | quote }}
{{- end }}
{{- end }}

{{- define "s3.bucketName" -}}
{{- $root := .root -}}
{{- $bucketName := .bucketName -}}
{{- $bucketNameOverride := .bucketNameOverride -}}
{{- if $bucketNameOverride }}
{{- $bucketNameOverride -}}
{{- else -}}
{{- printf "%s-%s-%s" $root.Values.clusterName $root.Release.Namespace $bucketName -}}
{{- end -}}
{{- end -}}

{{- define "database.name" }}
{{- if .Values.postgres.databaseOverride }}
{{- .Values.postgres.databaseOverride }}
{{- else }}
{{- $clusterName := .Values.clusterName | replace "-" "_" }}
{{- $releaseNameSpace := .Release.Namespace | replace "-" "_" }}
{{- printf "%s_%s_%s" $clusterName $releaseNameSpace .Values.postgres.database }}
{{- end }}
{{- end }}
{{- define "excerpt-service-api.certificate.rabbitmqSecretName" -}}
{{- printf "%s-client-tls-rabbitmq" (include "excerpt-service-api.name" .) | trunc 63 | trimSuffix "-" -}}
{{- end }}
