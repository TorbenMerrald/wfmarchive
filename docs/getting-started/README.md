# Getting Started

Welcome to WFM Archive! This guide will help you set up and run the application in your environment.

## Overview

WFM Archive is a document management system that provides:
- Document archiving and retrieval
- Workflow automation
- Integration with external systems
- Multi-tenant support

## Quick Links

1. **[Prerequisites](./prerequisites.md)** - What you need before installation
2. **[Installation](./installation.md)** - Step-by-step installation process
3. **[Configuration](./configuration.md)** - Configure for your environment
4. **[Quick Start](./quick-start.md)** - Your first document archive

## Typical Setup Flow

```mermaid
graph LR
    A[Check Prerequisites] --> B[Clone Repository]
    B --> C[Configure Database]
    C --> D[Set Environment Variables]
    D --> E[Build Application]
    E --> F[Deploy & Run]
    F --> G[Access Web Interface]
```

## Environment Options

WFM Archive can be deployed in multiple environments:

### Development
- Uses HSQLDB for quick setup
- Ideal for local development
- Minimal external dependencies

### Docker
- Containerized deployment
- Includes all dependencies
- Best for testing and staging

### Production
- Full SQL Server database
- All integrations enabled
- High availability configuration

## Next Steps

Start with checking the [Prerequisites](./prerequisites.md) to ensure your system meets all requirements.