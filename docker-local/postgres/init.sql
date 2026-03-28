create extension if not exists "uuid-ossp";

create table excerpt_template (
	id uuid not null default uuid_generate_v4(),
	template_name text not null,
	"template" text not null,
	created_at timestamptz not null default now(),
	updated_at timestamptz not null default now(),
	checksum text not null,
	constraint excerpt_template__id__pk primary key (id),
	constraint excerpt_template__template_name__uk unique (template_name)
);

create table excerpt_record (
	id uuid not null default uuid_generate_v4(),
	status text null,
	status_details text null,
	keycloak_id text null,
	checksum text null,
	excerpt_key text null,
	created_at timestamptz not null default now(),
	updated_at timestamptz not null default now(),
	signature_required bool null,
	x_source_system text null,
	x_source_application text null,
	x_source_business_process text null,
	x_source_business_activity text null,
	constraint excerpt_record__id__pk primary key (id)
);

ALTER TABLE excerpt_record
ADD COLUMN x_digital_signature text null,
ADD COLUMN x_digital_signature_derived text null;

ALTER TABLE excerpt_template ADD COLUMN template_type text not null default 'pdf';
ALTER TABLE excerpt_template ALTER COLUMN template_type drop default;
ALTER TABLE excerpt_record ADD COLUMN excerpt_type text not null default 'pdf';
ALTER TABLE excerpt_record ALTER COLUMN excerpt_type drop default;

INSERT INTO public.excerpt_record
(id, status, status_details, keycloak_id, checksum, excerpt_key, created_at, updated_at, signature_required, x_source_system, x_source_application, x_source_business_process, x_source_business_activity, x_digital_signature, x_digital_signature_derived, excerpt_type)
VALUES('672677af-00d2-4a45-826a-41d992cca10b'::uuid, '1', 'Template to HTML conversion fails', 'ee7ba1b0-2fd1-48f1-a5b6-abe41b572c0c', NULL, 'ee7ba1b0-2fd1-48f1-a5b6-abe41b572c0c', '2023-05-26 13:38:16.104', '2023-05-26 13:38:17.784', true, 'hduwkazima', 'llbxxcmpns', 'yiqeozkgli', 'tdrchbrilo', 'Key-6.dat', '0d92d523-96b7-4d07-8718-1b37e9c1eae4', 'pdf');

INSERT INTO public.excerpt_template
(id, template_name, "template", created_at, updated_at, checksum, template_type)
VALUES('418512cf-e0785-4f8a-b241-a6b65dfca3d3'::uuid, 'templatepdf', '<html><head></head><body>Hello World PDF</body></html>', '2024-01-09 21:45:41.968', '2024-01-09 21:45:41.968', '123', 'pdf');

INSERT INTO public.excerpt_template
(id, template_name, "template", created_at, updated_at, checksum, template_type)
VALUES('418512cf-e785-4f8a-b241-a6b65dfca3d4'::uuid, 'template_csv', '<html><head></head><body>Hello World CSV</body></html>', '2024-01-09 21:45:41.968', '2024-01-09 21:45:41.968', '123', 'csv');

INSERT INTO public.excerpt_template
(id, template_name, "template", created_at, updated_at, checksum, template_type)
VALUES('418512cf-e785-4f8a-b241-a6b65dfca3d5'::uuid, 'template_docx', '<html><head></head><body>Hello World Docx</body></html>', '2024-01-09 21:45:41.968', '2024-01-09 21:45:41.968', '123', 'docx');