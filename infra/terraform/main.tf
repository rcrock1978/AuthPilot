terraform {
  required_version = ">= 1.8.0"
  required_providers {
    azurerm = {
      source  = "hashicorp/azurerm"
      version = "~> 3.95"
    }
  }
}

provider "azurerm" {
  features {}
}

resource "azurerm_resource_group" "main" {
  name     = "authpilot-${var.environment}"
  location = var.location
}

resource "azurerm_kubernetes_cluster" "main" {
  name                = "authpilot-${var.environment}"
  location            = azurerm_resource_group.main.location
  resource_group_name = azurerm_resource_group.main.name
  dns_prefix          = "authpilot-${var.environment}"
  default_node_pool {
    name       = "system"
    node_count = 3
    vm_size    = "Standard_D4s_v5"
  }
  identity { type = "SystemAssigned" }
}

resource "azurerm_postgresql_flexible_server" "main" {
  name                   = "authpilot-${var.environment}"
  resource_group_name    = azurerm_resource_group.main.name
  location               = azurerm_resource_group.main.location
  version                = "16"
  administrator_login    = "authpilot"
  administrator_password = var.db_password
  sku_name               = "GP_Standard_D4s_v5"
  storage_mb             = 131072
}

resource "azurerm_redis_cache" "main" {
  name                = "authpilot-${var.environment}"
  location            = azurerm_resource_group.main.location
  resource_group_name = azurerm_resource_group.main.name
  capacity            = 1
  family              = "P"
  sku_name            = "Premium"
  enable_non_ssl_port = false
}

resource "azurerm_servicebus_namespace" "main" {
  name                = "authpilot-${var.environment}"
  location            = azurerm_resource_group.main.location
  resource_group_name = azurerm_resource_group.main.name
  sku                 = "Standard"
}

resource "azurerm_application_insights" "main" {
  name                = "authpilot-${var.environment}"
  location            = azurerm_resource_group.main.location
  resource_group_name = azurerm_resource_group.main.name
  application_type    = "web"
}

variable "environment" { type = string }
variable "location" { type = string, default = "eastus2" }
variable "db_password" { type = string, sensitive = true }

output "cluster_name" { value = azurerm_kubernetes_cluster.main.name }
output "db_fqdn" { value = azurerm_postgresql_flexible_server.main.fqdn }
