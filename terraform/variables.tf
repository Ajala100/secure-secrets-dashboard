variable "aws_region" {
  description = "AWS region for all resources."
  type        = string
  default     = "us-east-1"
}

variable "project_name" {
  type    = string
  default = "secure-secrets-dashboard"
}

variable "environment" {
  type    = string
  default = "dev"
}

variable "container_image" {
  description = "Container image deployed to ECS. The initial placeholder is replaced by the CI workflow."
  type        = string
  default     = ""
}

variable "secret_name_prefix" {
  description = "Only secret names beginning with this prefix are listed by the application. Empty means all secrets."
  type        = string
  default     = "demo/"
}

variable "github_repository" {
  description = "GitHub repository in owner/name format, used to restrict GitHub Actions OIDC."
  type        = string
  default     = ""
}
