terraform {
  backend "azurerm" {}

  required_providers {
    azurerm = {
      source  = "hashicorp/azurerm"
      version = "~> 5.16.0"
    }
    random = {
      source = "hashicorp/random"
    }
  }
}
