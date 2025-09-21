# REST API Endpoints

Complete reference for WFM Archive REST API endpoints.

## Base URL
```
{base_url}/api
```

## Authentication
All endpoints require authentication unless specified otherwise. Include the JWT token in the Authorization header:
```
Authorization: Bearer {token}
```

Or as a query parameter for file downloads:
```
?access_token={token}
```

---

## Document Management Endpoints

### Archive Document

**POST** `/documents/{tenant}/{archive}`

Archives a new document with metadata and file content.

#### Parameters

| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| tenant | string | path | Yes | Tenant identifier (e.g., "default") |
| archive | string | path | Yes | Archive identifier (e.g., "A10") |
| documenttype | string | query | Yes | Document type code |
| mapping | string | query | No | Mapping configuration name |
| metadata | JSON | form | Yes | Document metadata as JSON string |
| file | file | form | Yes | File to archive |

#### Request Example
```bash
curl -X POST "{base_url}/api/documents/default/A10" \
  -H "Authorization: Bearer {token}" \
  -F "documenttype=INVOICE" \
  -F 'metadata={"invoiceNumber":"INV-2025-001","customerName":"Acme Corp","amount":1500.00}' \
  -F "file=@/path/to/invoice.pdf"
```

#### Response
```json
{
  "documentId": "62a83a7a65cb030b2903e75d",
  "status": "archived",
  "timestamp": "2025-09-21T10:30:00Z",
  "metadata": {
    "invoiceNumber": "INV-2025-001",
    "customerName": "Acme Corp",
    "amount": 1500.00
  }
}
```

#### Error Codes
- `400` - Invalid metadata or file
- `403` - File upload not permitted
- `500` - Server error during archiving

---

### Retrieve Document

**GET** `/documents/{tenant}/{archive}/{documentid}`

Retrieves a specific document file.

#### Parameters

| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| tenant | string | path | Yes | Tenant identifier |
| archive | string | path | Yes | Archive identifier |
| documentid | string | path | Yes | Document ID |
| access_token | string | query | No | Alternative to header auth |

#### Request Example
```bash
curl -X GET "{base_url}/api/documents/default/A10/62a83a7a65cb030b2903e75d" \
  -H "Authorization: Bearer {token}" \
  -o document.pdf
```

#### Response
- **Content-Type**: Detected MIME type (e.g., `application/pdf`)
- **Body**: Binary file content

---

### Delete Document

**DELETE** `/documents/{tenant}/{archive}/{documentid}`

Deletes a specific document.

#### Parameters

| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| tenant | string | path | Yes | Tenant identifier |
| archive | string | path | Yes | Archive identifier |
| documentid | string | path | Yes | Document ID |
| access_token | string | query | No | Alternative to header auth |

#### Request Example
```bash
curl -X DELETE "{base_url}/api/documents/default/A10/62a83a7a65cb030b2903e75d" \
  -H "Authorization: Bearer {token}"
```

#### Response
```json
{
  "status": "deleted",
  "documentId": "62a83a7a65cb030b2903e75d",
  "timestamp": "2025-09-21T11:00:00Z"
}
```

---

### List Documents

**GET** `/documents/{tenant}/{archive}`

Retrieves a list of documents with metadata.

#### Parameters

| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| tenant | string | path | Yes | Tenant identifier |
| archive | string | path | Yes | Archive identifier |
| maps_name | string | query | Yes | Folder name filter |
| maps_org | string | query | Yes | Organization filter (use "null" if not needed) |
| maps_key | string | query | Yes | Maps key filter |
| andFilter | array | query | No | AND filters (e.g., `metadata.field=value`) |
| orFilter | array | query | No | OR filters |
| inFilter | array | query | No | IN filters |
| fromSortDate | string | query | No | Start date (yyyyMMdd) |
| toSortDate | string | query | No | End date (yyyyMMdd) |
| orderBy | string | query | No | Sort field |
| sortOrder | string | query | No | Sort direction (ASC/DESC) |
| limit | integer | query | No | Max results (default: 100) |
| offset | integer | query | No | Skip results |

#### Request Example
```bash
curl -X GET "{base_url}/api/documents/default/A10" \
  -H "Authorization: Bearer {token}" \
  -G \
  --data-urlencode "maps_name=VENDOR" \
  --data-urlencode "maps_org=null" \
  --data-urlencode "maps_key=4711" \
  --data-urlencode "andFilter=metadata.status=PENDING" \
  --data-urlencode "fromSortDate=20250101" \
  --data-urlencode "toSortDate=20251231" \
  --data-urlencode "limit=50"
```

#### Response
```json
{
  "documents": [
    {
      "documentId": "62a83a7a65cb030b2903e75d",
      "documentType": "INVOICE",
      "metadata": {
        "invoiceNumber": "INV-2025-001",
        "customerName": "Acme Corp",
        "amount": 1500.00,
        "status": "PENDING"
      },
      "created": "2025-09-21T10:30:00Z",
      "modified": "2025-09-21T10:30:00Z"
    }
  ],
  "totalCount": 150,
  "limit": 50,
  "offset": 0
}
```

---

## Search Endpoints

### Search Documents

**POST** `/documents/search`

Advanced document search with complex criteria.

#### Request Body
```json
{
  "tenant": "default",
  "archives": ["A10", "A11"],
  "documentTypes": ["INVOICE", "ORDER"],
  "criteria": {
    "and": [
      {"field": "status", "operator": "eq", "value": "PENDING"},
      {"field": "amount", "operator": "gt", "value": 1000}
    ],
    "or": [
      {"field": "customerName", "operator": "contains", "value": "Acme"}
    ]
  },
  "dateRange": {
    "field": "created",
    "from": "2025-01-01",
    "to": "2025-12-31"
  },
  "sort": {
    "field": "created",
    "order": "DESC"
  },
  "pagination": {
    "page": 1,
    "pageSize": 20
  }
}
```

#### Response
```json
{
  "results": [
    {
      "documentId": "62a83a7a65cb030b2903e75d",
      "documentType": "INVOICE",
      "archive": "A10",
      "score": 0.95,
      "metadata": {...},
      "highlights": {
        "customerName": ["<em>Acme</em> Corp"]
      }
    }
  ],
  "facets": {
    "documentType": {
      "INVOICE": 45,
      "ORDER": 23
    },
    "status": {
      "PENDING": 30,
      "APPROVED": 38
    }
  },
  "totalResults": 68,
  "page": 1,
  "pageSize": 20
}
```

---

## Bulk Operations

### Bulk Archive

**POST** `/documents/bulk/archive`

Archives multiple documents in a single request.

#### Request Body
```json
{
  "tenant": "default",
  "archive": "A10",
  "documents": [
    {
      "documentType": "INVOICE",
      "metadata": {
        "invoiceNumber": "INV-2025-001",
        "customerName": "Acme Corp"
      },
      "fileBase64": "base64_encoded_file_content"
    },
    {
      "documentType": "ORDER",
      "metadata": {
        "orderNumber": "ORD-2025-001",
        "customerName": "Tech Solutions"
      },
      "fileBase64": "base64_encoded_file_content"
    }
  ]
}
```

#### Response
```json
{
  "processed": 2,
  "successful": 2,
  "failed": 0,
  "results": [
    {
      "index": 0,
      "status": "success",
      "documentId": "62a83a7a65cb030b2903e75d"
    },
    {
      "index": 1,
      "status": "success",
      "documentId": "62a83a7a65cb030b2903e75e"
    }
  ]
}
```

---

### Bulk Delete

**POST** `/documents/bulk/delete`

Deletes multiple documents.

#### Request Body
```json
{
  "tenant": "default",
  "documentIds": [
    "62a83a7a65cb030b2903e75d",
    "62a83a7a65cb030b2903e75e",
    "62a83a7a65cb030b2903e75f"
  ],
  "reason": "Retention policy expired"
}
```

#### Response
```json
{
  "processed": 3,
  "successful": 2,
  "failed": 1,
  "results": [
    {"documentId": "62a83a7a65cb030b2903e75d", "status": "deleted"},
    {"documentId": "62a83a7a65cb030b2903e75e", "status": "deleted"},
    {"documentId": "62a83a7a65cb030b2903e75f", "status": "error", "error": "Document not found"}
  ]
}
```

---

## Export Endpoints

### Export Documents

**GET** `/documents/export`

Exports documents in various formats.

#### Parameters

| Name | Type | Location | Required | Description |
|------|------|----------|----------|-------------|
| tenant | string | query | Yes | Tenant identifier |
| archive | string | query | No | Archive filter |
| format | string | query | Yes | Export format (csv, json, xml) |
| documentType | string | query | No | Document type filter |
| fromDate | string | query | No | Start date (ISO 8601) |
| toDate | string | query | No | End date (ISO 8601) |
| fields | array | query | No | Fields to include |

#### Request Example
```bash
curl -X GET "{base_url}/api/documents/export" \
  -H "Authorization: Bearer {token}" \
  -G \
  --data-urlencode "tenant=default" \
  --data-urlencode "format=csv" \
  --data-urlencode "documentType=INVOICE" \
  --data-urlencode "fromDate=2025-01-01" \
  --data-urlencode "fields=documentId,invoiceNumber,customerName,amount"
```

#### Response
- **Content-Type**: Based on format (text/csv, application/json, application/xml)
- **Content-Disposition**: `attachment; filename="export_2025-09-21.csv"`

---

## Administrative Endpoints

### Document Types

**GET** `/admin/document-types`

Lists all document types.

#### Response
```json
{
  "documentTypes": [
    {
      "code": "INVOICE",
      "name": "Invoice",
      "description": "Customer invoices",
      "fields": [
        {
          "code": "invoiceNumber",
          "name": "Invoice Number",
          "type": "STRING",
          "required": true,
          "validation": "^INV-\\d{6}$"
        }
      ],
      "retentionDays": 2555,
      "active": true
    }
  ]
}
```

---

### Organizations

**GET** `/admin/organizations`

Lists all organizations (admin only).

#### Response
```json
{
  "organizations": [
    {
      "id": "org-001",
      "code": "ACME",
      "name": "Acme Corporation",
      "active": true,
      "userCount": 25,
      "documentCount": 15000
    }
  ]
}
```

---

## Webhook Endpoints

### Register Webhook

**POST** `/webhooks`

Registers a new webhook for events.

#### Request Body
```json
{
  "url": "https://your-system.com/webhook",
  "events": ["document.archived", "document.deleted"],
  "secret": "webhook_secret_key",
  "active": true
}
```

#### Response
```json
{
  "webhookId": "webhook-123",
  "url": "https://your-system.com/webhook",
  "events": ["document.archived", "document.deleted"],
  "created": "2025-09-21T12:00:00Z"
}
```

---

## Health & Monitoring

### Health Check

**GET** `/health`

Returns system health status (no authentication required).

#### Response
```json
{
  "status": "UP",
  "components": {
    "database": {"status": "UP"},
    "mongodb": {"status": "UP"},
    "s3": {"status": "UP"},
    "keycloak": {"status": "UP"}
  },
  "timestamp": "2025-09-21T12:00:00Z"
}
```

---

### Metrics

**GET** `/metrics`

Returns system metrics (admin only).

#### Response
```json
{
  "requests": {
    "total": 150000,
    "success": 149500,
    "errors": 500
  },
  "documents": {
    "total": 500000,
    "archived_today": 1500,
    "deleted_today": 50
  },
  "performance": {
    "avg_response_time_ms": 125,
    "p95_response_time_ms": 450,
    "p99_response_time_ms": 850
  }
}
```

---

## Error Response Format

All error responses follow this format:

```json
{
  "error": {
    "code": "DOC_NOT_FOUND",
    "message": "Document not found",
    "details": "Document with ID 62a83a7a65cb030b2903e75d does not exist",
    "timestamp": "2025-09-21T12:00:00Z",
    "path": "/api/documents/default/A10/62a83a7a65cb030b2903e75d"
  }
}
```

## Rate Limiting Headers

Responses include rate limiting information:

```
X-RateLimit-Limit: 1000
X-RateLimit-Remaining: 999
X-RateLimit-Reset: 1695297600
```

## Next Steps

- Learn about [Authentication](./authentication.md)
- Try [API Examples](./examples.md)
- Review [Error Codes](./error-codes.md)