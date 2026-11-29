output "application_url" {
  description = "HTTP URL of the application load balancer."
  value       = "http://${aws_lb.main.dns_name}"
}

output "ecr_repository_url" {
  value = aws_ecr_repository.app.repository_url
}

output "ecr_repository_name" {
  value = aws_ecr_repository.app.name
}

output "ecs_cluster_name" {
  value = aws_ecs_cluster.main.name
}

output "ecs_service_name" {
  value = try(aws_ecs_service.app[0].name, "")
}

output "aws_region" {
  value = var.aws_region
}

output "github_actions_role_arn" {
  description = "Set this as the AWS_ROLE_ARN GitHub Actions repository variable."
  value       = try(aws_iam_role.github_actions[0].arn, "")
}

output "task_role_arn" {
  value = aws_iam_role.task.arn
}
