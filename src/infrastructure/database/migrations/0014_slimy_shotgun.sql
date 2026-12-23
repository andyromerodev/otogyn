CREATE TYPE "public"."presurgical_status" AS ENUM('pending_review', 'reviewed');--> statement-breakpoint
CREATE TABLE "presurgical_forms" (
	"id" uuid PRIMARY KEY DEFAULT gen_random_uuid() NOT NULL,
	"organization_id" uuid NOT NULL,
	"patient_id" uuid,
	"full_name" varchar(180) NOT NULL,
	"document_id" varchar(40) NOT NULL,
	"birth_date" timestamp,
	"phone" varchar(40) NOT NULL,
	"email" varchar(255),
	"emergency_contact" varchar(255),
	"emergency_relation" varchar(80),
	"proposed_procedure" varchar(255) NOT NULL,
	"scheduled_date_and_facility" varchar(255),
	"attending_doctor" varchar(180),
	"weight_kg" numeric(5, 1),
	"height_cm" numeric(4, 1),
	"occupation" varchar(180),
	"answers" jsonb NOT NULL,
	"declarant_name" varchar(180) NOT NULL,
	"declarant_document_id" varchar(40) NOT NULL,
	"consent_accepted_at" timestamp with time zone NOT NULL,
	"consent_text_version" varchar(40) NOT NULL,
	"status" "presurgical_status" DEFAULT 'pending_review' NOT NULL,
	"created_at" timestamp with time zone DEFAULT now() NOT NULL,
	"updated_at" timestamp with time zone DEFAULT now() NOT NULL
);
--> statement-breakpoint
ALTER TABLE "presurgical_forms" ADD CONSTRAINT "presurgical_forms_organization_id_organizations_id_fk" FOREIGN KEY ("organization_id") REFERENCES "public"."organizations"("id") ON DELETE cascade ON UPDATE no action;--> statement-breakpoint
ALTER TABLE "presurgical_forms" ADD CONSTRAINT "presurgical_forms_patient_id_patients_id_fk" FOREIGN KEY ("patient_id") REFERENCES "public"."patients"("id") ON DELETE set null ON UPDATE no action;--> statement-breakpoint
CREATE INDEX "presurgical_forms_org_created_idx" ON "presurgical_forms" USING btree ("organization_id","created_at");--> statement-breakpoint
CREATE INDEX "presurgical_forms_org_document_idx" ON "presurgical_forms" USING btree ("organization_id","document_id");