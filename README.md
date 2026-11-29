# Secure Secrets Dashboard — AWS edition

A Java 21 / Spring Boot dashboard that lists secret metadata from **AWS Secrets Manager**. Secret values are not rendered in the UI. The application uses the AWS SDK default credential provider chain: an ECS task role in AWS, and a local AWS profile for development.

## AWS architecture

- **Amazon ECS on AWS Fargate** runs the containerized Spring Boot application.
- **Application Load Balancer (ALB)** exposes the application over HTTP for this learning demo.
- **Amazon ECR** stores immutable, scanned container images.
- **AWS Secrets Manager** stores the secrets.
- **ECS task IAM role** grants the application read access to secret metadata and values for the configured name prefix.
- **CloudWatch Logs and an alarm** provide operational visibility.
- **Terraform** provisions the AWS infrastructure and a GitHub Actions OIDC role.
- **GitHub Actions** tests, builds, pushes and deploys a new image after a merge to `main`.

> Cost note: ECS Fargate, an Application Load Balancer, public IPv4 addresses, ECR storage and CloudWatch may incur charges. The ALB is generally the largest always-on cost in this small demo. Deploy in one region, monitor Billing, and run `terraform destroy` when finished. Check current AWS pricing for your region before applying.

## Prerequisites

- Java 21 and Maven 3.9+
- Docker Desktop
- Terraform 1.6+
- AWS CLI v2
- An AWS account and an IAM identity with permissions to create the resources in `terraform/`
- A GitHub repository

Do not use the AWS root user for CLI access. Prefer IAM Identity Center / an assigned IAM role. Configure an AWS CLI profile and verify it:

```bash
aws configure sso
aws sso login --profile your-profile
aws sts get-caller-identity --profile your-profile
```

If your organization uses a different approved credential flow, use that instead. Never commit access keys or credentials.

## Run locally

By default the AWS integration is disabled, so the dashboard can run without AWS credentials:

```bash
mvn clean verify
mvn spring-boot:run
```

Open `http://localhost:8080`.

To connect locally to AWS Secrets Manager, first authenticate with your AWS CLI profile, then run:

```bash
AWS_PROFILE=your-profile AWS_REGION=us-east-1 \
AWS_SECRETS_MANAGER_ENABLED=true SECRET_NAME_PREFIX=demo/ \
mvn spring-boot:run
```

The local identity needs `secretsmanager:ListSecrets`, `secretsmanager:DescribeSecret`, and `secretsmanager:GetSecretValue` permissions for the demo secrets. Never print retrieved values or put them in logs.

## Provision AWS infrastructure

Choose a unique repository name and set the GitHub repository in `terraform/terraform.tfvars`:

```hcl
aws_region        = "us-east-1"
project_name      = "secure-secrets-dashboard"
environment       = "dev"
secret_name_prefix = "demo/"
github_repository = "YOUR_GITHUB_OWNER/YOUR_REPOSITORY"
```

The container image is intentionally empty on the first apply. This lets Terraform create the ECR repository, networking, IAM roles, ECS cluster, load balancer, and GitHub OIDC role before an application image exists.

```bash
cd terraform
terraform init
terraform fmt -recursive
terraform validate
terraform plan
terraform apply
```

The first apply creates the ECR repository and supporting infrastructure but does not create the ECS task/service yet.

### Build and publish the first image

From the project root, use the ECR repository URL from Terraform:

```bash
cd ..
AWS_REGION=us-east-1
ECR_URL=$(terraform -chdir=terraform output -raw ecr_repository_url)
AWS_ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)

aws ecr get-login-password --region "$AWS_REGION" \
  | docker login --username AWS --password-stdin "$AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com"

docker build -t "$ECR_URL:initial" .
docker push "$ECR_URL:initial"
```

Now create the ECS service using that published image:

```bash
terraform -chdir=terraform apply -var="container_image=$ECR_URL:initial"
```

Get the application URL and verify the deployment:

```bash
terraform -chdir=terraform output -raw application_url
```

The first deployment can take several minutes while ECS starts the task and the load balancer health check becomes healthy.

### Create a demonstration secret

Create a dummy value only; do not use a real password, API key or production credential:

```bash
aws secretsmanager create-secret \
  --region "$AWS_REGION" \
  --name "demo/sample-api-key" \
  --description "Dummy secret for the Secure Secrets Dashboard assignment" \
  --secret-string "replace-this-with-a-dummy-value"
```

Refresh the dashboard. It should show the secret name and metadata, never its value.

The ECS task role policy restricts `DescribeSecret` and `GetSecretValue` to the configured prefix. `ListSecrets` requires `Resource: "*"`, so the application applies the name-prefix filter when listing metadata.

## GitHub Actions deployment

The Terraform apply creates an OIDC provider and a role restricted to the repository's `main` branch. It does not require long-lived AWS access keys in GitHub.

After the second Terraform apply, copy the outputs into **GitHub → Settings → Secrets and variables → Actions → Variables**:

| Variable | Value |
|---|---|
| `AWS_ROLE_ARN` | `terraform output -raw github_actions_role_arn` |
| `AWS_REGION` | Your Terraform AWS region |
| `ECR_REPOSITORY` | `terraform output -raw ecr_repository_name` |
| `ECS_CLUSTER` | `terraform output -raw ecs_cluster_name` |
| `ECS_SERVICE` | `terraform output -raw ecs_service_name` |

The workflow runs tests, builds a Docker image tagged with the commit SHA, pushes it to ECR, registers a new ECS task definition and waits for the ECS service to become stable.

Protect `main` with a required pull-request approval. Keep the required PR checklist in `.github/pull_request_template.md`. Complete the assignment's three reviewed PRs and secret-leak simulation on a throwaway branch; use only a fake value, and demonstrate rotation/revocation rather than committing a real credential.

## Secret rotation demonstration

For the assignment, create a dummy secret under `demo/`. Update its value using the AWS Secrets Manager console or `aws secretsmanager put-secret-value`. The dashboard lists metadata only; the application fetches the current value only when an internal integration explicitly requests it. Never expose a public endpoint that returns secret values.

For a realistic incident exercise, use a throwaway branch and a fake value. Demonstrate that deleting a leaked commit does not invalidate a credential: rotate the dummy secret, review access, and document the response.

## Monitoring

- Application logs: CloudWatch log group `/ecs/secure-secrets-dashboard-dev`
- Alarm: unhealthy ALB target count greater than zero over two evaluation periods
- Health endpoint: `/actuator/health`

## Important limitations for this learning demo

- The ALB listener is HTTP-only to avoid requiring a domain name and ACM certificate for the first deployment. Do not expose real credentials or sensitive business data through this demo. For a public production deployment, add HTTPS with an ACM certificate and redirect HTTP to HTTPS.
- The dashboard has no end-user authentication. Keep it as an assignment demo; add authentication and authorization before production use.
- Terraform currently uses local state. Do not run concurrent applies or lose the `terraform.tfstate` file. For team/CI Terraform operations, migrate state to a secured, versioned S3 backend with locking.
- The GitHub OIDC deployment role is scoped to this repository's `main` branch. Review and tighten its permissions further for production.

## Tear down

Delete the demonstration secret first if you want to retain no secret resources, then destroy the Terraform-managed infrastructure:

```bash
cd terraform
terraform destroy
```

The ECR repository is configured for Terraform-managed deletion so teardown can remove its images too. Confirm the plan before approving destruction.
